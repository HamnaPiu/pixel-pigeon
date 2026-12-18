package app.pixelpigeon.core

/** What happened to one scanned string. */
enum class Offer {
    /** A new piece or the manifest. */
    ACCEPTED,
    DUPLICATE,

    /** A valid frame from a different sending session. */
    FOREIGN,

    /** Not a Pixel Pigeon frame, or one that contradicts the manifest. */
    IGNORED,
}

sealed interface Outcome {
    class Verified(val name: String, val mime: String, val bytes: ByteArray) : Outcome
    data object NeedsPassphrase : Outcome
    data object WrongPassphrase : Outcome
    data object Incomplete : Outcome

    /** All pieces arrived but the file does not match its hash. The pieces have been discarded. */
    data object Corrupt : Outcome
}

/** Collects frames in any order and rebuilds the file. Not thread-safe. */
class Assembler {
    var sid: String? = null
        private set
    var manifest: Manifest? = null
        private set
    private val pieces = HashMap<Int, ByteArray>()

    /** Partly solved repair codes, keyed by the lowest piece each one still depends on. */
    private val equations = HashMap<Int, Equation>()

    private class Equation(val mask: LongArray, val data: ByteArray)

    /** Pieces caught, counting those that are pinned down but not yet solved. */
    val received: Int get() = pieces.size + equations.size

    val isComplete: Boolean get() = manifest?.let { pieces.size == it.chunks } ?: false

    fun has(index: Int): Boolean = pieces.containsKey(index) || equations.containsKey(index)

    fun reset() {
        sid = null
        manifest = null
        pieces.clear()
        equations.clear()
    }

    fun offer(text: String): Offer {
        val frame = Frames.decode(text) ?: return Offer.IGNORED
        if (sid != null && frame.sid != sid) return Offer.FOREIGN
        val result = when (frame) {
            is Frame.Meta -> offerManifest(frame.manifest)
            is Frame.Data -> offerData(frame.index, frame.bytes)
            is Frame.Repair -> offerRepair(frame.seed, frame.bytes)
        }
        if (result == Offer.ACCEPTED) sid = frame.sid
        return result
    }

    private fun offerManifest(incoming: Manifest): Offer {
        if (manifest != null) return Offer.DUPLICATE
        manifest = incoming
        // Pieces buffered before the manifest arrived are only now checkable.
        pieces.entries.removeAll { !fits(incoming, it.key, it.value.size) }
        return Offer.ACCEPTED
    }

    private fun offerData(index: Int, bytes: ByteArray): Offer {
        val m = manifest
        if (m != null && !fits(m, index, bytes.size)) return Offer.IGNORED
        if (pieces.containsKey(index)) return Offer.DUPLICATE
        if (m == null && pieces.size >= MAX_BUFFERED) return Offer.IGNORED
        val before = received
        pieces[index] = bytes
        // An equation that was standing in for this piece still says something about later ones.
        equations.remove(index)?.let { reduce(it.mask, it.data) }
        if (m != null) solve(m)
        // A piece already pinned down by repair codes adds nothing to the count.
        return if (received > before || pieces.containsKey(index)) Offer.ACCEPTED else Offer.DUPLICATE
    }

    private fun offerRepair(seed: Int, bytes: ByteArray): Offer {
        val m = manifest ?: return Offer.IGNORED
        if (bytes.size != m.chunkSize) return Offer.IGNORED
        if (m.chunks - pieces.size > Protocol.MAX_SOLVABLE) return Offer.IGNORED
        val before = received
        reduce(Fountain.mask(seed, m.chunks), bytes.copyOf())
        solve(m)
        return if (received > before || isComplete) Offer.ACCEPTED else Offer.DUPLICATE
    }

    /** One step of Gaussian elimination over XOR: keep the equation only if it adds something new. */
    private fun reduce(mask: LongArray, data: ByteArray) {
        while (true) {
            val lowest = Fountain.lowestBit(mask)
            if (lowest < 0) return
            val known = pieces[lowest]
            if (known != null) {
                Fountain.xorInto(data, known)
                mask[lowest / 64] = mask[lowest / 64] and (1L shl (lowest % 64)).inv()
                continue
            }
            val other = equations[lowest]
            if (other == null) {
                equations[lowest] = Equation(mask, data)
                return
            }
            for (w in mask.indices) mask[w] = mask[w] xor other.mask[w]
            Fountain.xorInto(data, other.data)
        }
    }

    /** Once there is one equation per missing piece, substitute from the last piece backwards. */
    private fun solve(m: Manifest) {
        if (equations.isEmpty() || pieces.size + equations.size < m.chunks) return
        for (index in equations.keys.sortedDescending()) {
            val equation = equations.getValue(index)
            for (w in equation.mask.indices) {
                var bits = equation.mask[w]
                while (bits != 0L) {
                    val other = w * 64 + java.lang.Long.numberOfTrailingZeros(bits)
                    bits = bits and (bits - 1)
                    if (other != index) pieces[other]?.let { Fountain.xorInto(equation.data, it) }
                }
            }
            val length = if (index == m.chunks - 1) m.csize - index * m.chunkSize else m.chunkSize
            pieces[index] = equation.data.copyOf(length)
        }
        equations.clear()
    }

    private fun fits(m: Manifest, index: Int, length: Int): Boolean =
        index < m.chunks && length == if (index == m.chunks - 1) m.csize - index * m.chunkSize else m.chunkSize

    /** Joins, decrypts, decompresses and verifies. Slow when encrypted; call off the main thread. */
    fun finish(passphrase: CharArray?): Outcome {
        val m = manifest ?: return Outcome.Incomplete
        if (!isComplete) return Outcome.Incomplete
        var data = ByteArray(m.csize)
        for (i in 0 until m.chunks) {
            val piece = pieces[i] ?: return Outcome.Incomplete
            piece.copyInto(data, i * m.chunkSize)
        }
        var details = Details(m.name, m.mime, m.size, m.sha256, m.comp)
        if (m.enc == Protocol.ENC_AES) {
            if (passphrase == null) return Outcome.NeedsPassphrase
            val salt = m.salt?.let(Base64Url::decode)
            val iv = m.iv?.let(Base64Url::decode)
            if (salt == null || iv == null || iv.isEmpty() || salt.isEmpty()) return corrupt()
            val plain = Crypto.decrypt(Crypto.Sealed(salt, iv, data), passphrase) ?: return Outcome.WrongPassphrase
            val (hidden, body) = Envelope.open(plain) ?: return corrupt()
            if (hidden.size !in 0..Protocol.MAX_FILE_BYTES) return corrupt()
            details = hidden
            data = body
        }
        if (details.comp == Protocol.COMP_GZIP) {
            data = Compression.gunzip(data, details.size) ?: return corrupt()
        }
        if (data.size != details.size || Hashing.sha256Hex(data) != details.sha256) return corrupt()
        return Outcome.Verified(safeFileName(details.name), details.mime, data)
    }

    private fun corrupt(): Outcome {
        reset()
        return Outcome.Corrupt
    }

    private companion object {
        const val MAX_BUFFERED = 4096
    }
}
