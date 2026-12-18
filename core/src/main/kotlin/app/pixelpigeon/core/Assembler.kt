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

    val received: Int get() = pieces.size

    val isComplete: Boolean get() = manifest?.let { pieces.size == it.chunks } ?: false

    fun has(index: Int): Boolean = pieces.containsKey(index)

    fun reset() {
        sid = null
        manifest = null
        pieces.clear()
    }

    fun offer(text: String): Offer {
        val frame = Frames.decode(text) ?: return Offer.IGNORED
        if (sid != null && frame.sid != sid) return Offer.FOREIGN
        val result = when (frame) {
            is Frame.Meta -> offerManifest(frame.manifest)
            is Frame.Data -> offerData(frame.index, frame.bytes)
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
        pieces[index] = bytes
        return Offer.ACCEPTED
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
        if (m.enc == Protocol.ENC_AES) {
            if (passphrase == null) return Outcome.NeedsPassphrase
            val salt = m.salt?.let(Base64Url::decode)
            val iv = m.iv?.let(Base64Url::decode)
            if (salt == null || iv == null || iv.isEmpty() || salt.isEmpty()) return corrupt()
            data = Crypto.decrypt(Crypto.Sealed(salt, iv, data), passphrase) ?: return Outcome.WrongPassphrase
        }
        if (m.comp == Protocol.COMP_GZIP) {
            data = Compression.gunzip(data, m.size) ?: return corrupt()
        }
        if (data.size != m.size || Hashing.sha256Hex(data) != m.sha256) return corrupt()
        return Outcome.Verified(safeFileName(m.name), m.mime, data)
    }

    private fun corrupt(): Outcome {
        reset()
        return Outcome.Corrupt
    }

    private companion object {
        const val MAX_BUFFERED = 4096
    }
}
