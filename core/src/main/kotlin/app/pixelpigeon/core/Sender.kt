package app.pixelpigeon.core

import java.security.SecureRandom

/** A prepared file: the manifest plus the bytes that will actually be shown on screen. */
class Transfer internal constructor(
    val sid: String,
    val manifest: Manifest,
    private val payload: ByteArray,
) {
    val manifestFrame: String = Frames.encodeManifest(sid, manifest)

    /** Number of frames in one loop. */
    val loopLength: Int = loopLengthFor(manifest.csize, manifest.chunkSize)

    fun dataFrame(index: Int): String {
        val from = index * manifest.chunkSize
        val to = minOf(from + manifest.chunkSize, payload.size)
        return Frames.encodeData(sid, index, payload.copyOfRange(from, to))
    }

    /** XOR of the pieces selected by [seed]; the short last piece counts as padded with zeros. */
    private fun repairFrame(seed: Int): String {
        val mask = Fountain.mask(seed, manifest.chunks)
        val out = ByteArray(manifest.chunkSize)
        for (i in 0 until manifest.chunks) {
            if (mask[i / 64] and (1L shl (i % 64)) == 0L) continue
            val from = i * manifest.chunkSize
            for (j in 0 until minOf(manifest.chunkSize, payload.size - from)) {
                out[j] = (out[j].toInt() xor payload[from + j].toInt()).toByte()
            }
        }
        return Frames.encodeRepair(sid, seed, out)
    }

    /**
     * The frame at [position] in the endless stream. A manifest leads every eight codes. The first
     * pass shows each piece once; after that come repair codes, never repeating. Files too large to
     * solve alternate between a pass of pieces and a pass of repair codes.
     */
    fun frameAt(position: Int): String {
        val group = Protocol.MANIFEST_EVERY + 1
        val chunks = manifest.chunks
        if (position % group == 0 || chunks == 0) return manifestFrame
        val slot = position - position / group - 1
        val piecesAgain = chunks > Protocol.MAX_SOLVABLE && (slot / chunks) % 2 == 0
        return if (slot < chunks || piecesAgain) dataFrame(slot % chunks) else repairFrame(slot - chunks)
    }
}

object Sender {
    private const val SID_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
    private const val SID_LENGTH = 5

    fun newSid(): String {
        val random = SecureRandom()
        return String(CharArray(SID_LENGTH) { SID_ALPHABET[random.nextInt(SID_ALPHABET.length)] })
    }

    fun prepare(
        name: String,
        mime: String,
        bytes: ByteArray,
        chunkSize: Int = Protocol.DEFAULT_CHUNK_SIZE,
        passphrase: CharArray? = null,
        sid: String = newSid(),
    ): Transfer {
        require(bytes.size <= Protocol.MAX_FILE_BYTES) { "File too large" }
        require(chunkSize in Protocol.MIN_CHUNK_SIZE..Protocol.MAX_CHUNK_SIZE) { "Bad chunk size" }
        val packed = Compression.gzip(bytes)
        val compressed = packed.size < bytes.size
        var payload = if (compressed) packed else bytes
        val details = Details(
            name = safeFileName(name),
            mime = mime.take(100),
            size = bytes.size,
            sha256 = Hashing.sha256Hex(bytes),
            comp = if (compressed) Protocol.COMP_GZIP else Protocol.COMP_NONE,
        )
        val sealed = passphrase?.takeIf { it.isNotEmpty() }?.let { Crypto.encrypt(Envelope.wrap(details, payload), it) }
        if (sealed != null) payload = sealed.data
        val open = details.takeIf { sealed == null }
        val manifest = Manifest(
            v = if (sealed == null) Protocol.VERSION else Protocol.LOCKED_VERSION,
            name = open?.name.orEmpty(),
            mime = open?.mime.orEmpty(),
            size = open?.size ?: 0,
            csize = payload.size,
            chunks = chunkCount(payload.size, chunkSize),
            chunkSize = chunkSize,
            sha256 = open?.sha256.orEmpty(),
            comp = open?.comp ?: Protocol.COMP_NONE,
            enc = if (sealed != null) Protocol.ENC_AES else Protocol.ENC_NONE,
            salt = sealed?.let { Base64Url.encode(it.salt) },
            iv = sealed?.let { Base64Url.encode(it.iv) },
        )
        return Transfer(sid, manifest, payload)
    }
}
