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

    /** The frame at [position] in the endless stream: a manifest, then eight data frames, repeated. */
    fun frameAt(position: Int): String {
        val inLoop = Math.floorMod(position, loopLength)
        val group = Protocol.MANIFEST_EVERY + 1
        return if (inLoop % group == 0) manifestFrame else dataFrame(inLoop - inLoop / group - 1)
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
        val sealed = passphrase?.takeIf { it.isNotEmpty() }?.let { Crypto.encrypt(payload, it) }
        if (sealed != null) payload = sealed.data
        val manifest = Manifest(
            v = Protocol.VERSION,
            name = safeFileName(name),
            mime = mime.take(100),
            size = bytes.size,
            csize = payload.size,
            chunks = chunkCount(payload.size, chunkSize),
            chunkSize = chunkSize,
            sha256 = Hashing.sha256Hex(bytes),
            comp = if (compressed) Protocol.COMP_GZIP else Protocol.COMP_NONE,
            enc = if (sealed != null) Protocol.ENC_AES else Protocol.ENC_NONE,
            salt = sealed?.let { Base64Url.encode(it.salt) },
            iv = sealed?.let { Base64Url.encode(it.iv) },
        )
        return Transfer(sid, manifest, payload)
    }
}
