package app.pixelpigeon.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object Protocol {
    const val VERSION = 1
    const val MANIFEST_EVERY = 8
    const val DEFAULT_CHUNK_SIZE = 500
    const val MIN_CHUNK_SIZE = 50
    const val MAX_CHUNK_SIZE = 1200

    /** Largest file a receiver will accept; protects low-end phones from hostile manifests. */
    const val MAX_FILE_BYTES = 8 * 1024 * 1024
    const val MAX_CHUNKS = 65_536
    const val MAX_NAME_LENGTH = 80

    /** Repair codes are only solved for up to this many missing pieces, to stay light on old phones. */
    const val MAX_SOLVABLE = 2048
    const val COMP_GZIP = "gzip"
    const val COMP_NONE = "none"
    const val ENC_AES = "aes-gcm"
    const val ENC_NONE = "none"
}

@Serializable
data class Manifest(
    val v: Int,
    val name: String,
    val mime: String,
    val size: Int,
    val csize: Int,
    val chunks: Int,
    val chunkSize: Int,
    val sha256: String,
    val comp: String,
    val enc: String,
    val salt: String? = null,
    val iv: String? = null,
)

sealed interface Frame {
    val sid: String

    data class Meta(override val sid: String, val manifest: Manifest) : Frame
    class Data(override val sid: String, val index: Int, val bytes: ByteArray) : Frame
    class Repair(override val sid: String, val seed: Int, val bytes: ByteArray) : Frame
}

fun chunkCount(length: Int, chunkSize: Int): Int = (length + chunkSize - 1) / chunkSize

/** Frames shown in one full loop: every data frame plus the interleaved manifests. */
fun loopLengthFor(length: Int, chunkSize: Int): Int {
    val chunks = chunkCount(length, chunkSize)
    return chunks + maxOf(1, chunkCount(chunks, Protocol.MANIFEST_EVERY))
}

object Frames {
    private const val MANIFEST_PREFIX = "R1M"
    private const val DATA_PREFIX = "R1D"
    private const val REPAIR_PREFIX = "R1F"
    private val SID = Regex("[A-Za-z0-9]{4,6}")
    private val HEX64 = Regex("[0-9a-f]{64}")
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeManifest(sid: String, manifest: Manifest): String =
        "$MANIFEST_PREFIX.$sid.${Base64Url.encode(json.encodeToString(Manifest.serializer(), manifest).toByteArray())}"

    fun encodeData(sid: String, index: Int, bytes: ByteArray): String =
        "$DATA_PREFIX.$sid.$index.${Base64Url.encode(bytes)}"

    fun encodeRepair(sid: String, seed: Int, bytes: ByteArray): String =
        "$REPAIR_PREFIX.$sid.$seed.${Base64Url.encode(bytes)}"

    /** Returns null for anything that is not a well-formed, plausible frame. */
    fun decode(text: String): Frame? {
        val parts = text.split('.')
        if (parts.size < 3 || !SID.matches(parts[1])) return null
        val sid = parts[1]
        return when {
            parts[0] == MANIFEST_PREFIX && parts.size == 3 -> decodeManifest(parts[2])?.let { Frame.Meta(sid, it) }
            parts[0] == DATA_PREFIX && parts.size == 4 -> {
                val index = parts[2].toIntOrNull()?.takeIf { it in 0 until Protocol.MAX_CHUNKS } ?: return null
                val bytes = Base64Url.decode(parts[3]) ?: return null
                if (bytes.isEmpty() || bytes.size > Protocol.MAX_CHUNK_SIZE) null else Frame.Data(sid, index, bytes)
            }
            parts[0] == REPAIR_PREFIX && parts.size == 4 -> {
                val seed = parts[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
                val bytes = Base64Url.decode(parts[3]) ?: return null
                if (bytes.size !in Protocol.MIN_CHUNK_SIZE..Protocol.MAX_CHUNK_SIZE) null else Frame.Repair(sid, seed, bytes)
            }
            else -> null
        }
    }

    private fun decodeManifest(encoded: String): Manifest? {
        val bytes = Base64Url.decode(encoded) ?: return null
        val manifest = try {
            json.decodeFromString(Manifest.serializer(), bytes.decodeToString())
        } catch (_: SerializationException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        return manifest.takeIf(::isPlausible)
    }

    private fun isPlausible(m: Manifest): Boolean {
        val maxCompressed = Protocol.MAX_FILE_BYTES + 64
        val encrypted = m.enc == Protocol.ENC_AES
        return m.v == Protocol.VERSION &&
            m.size in 0..Protocol.MAX_FILE_BYTES &&
            m.csize in 0..maxCompressed &&
            m.chunkSize in Protocol.MIN_CHUNK_SIZE..Protocol.MAX_CHUNK_SIZE &&
            m.chunks == chunkCount(m.csize, m.chunkSize) &&
            m.chunks <= Protocol.MAX_CHUNKS &&
            HEX64.matches(m.sha256) &&
            (m.comp == Protocol.COMP_GZIP || m.comp == Protocol.COMP_NONE) &&
            (encrypted || m.enc == Protocol.ENC_NONE) &&
            (!encrypted || (m.salt != null && m.iv != null))
    }
}

/** Strips folders and control characters so a received name is safe to suggest to the file picker. */
fun safeFileName(name: String): String =
    name.substringAfterLast('/').substringAfterLast('\\')
        .filterNot { it.isISOControl() || it in "<>:\"|?*" }
        .trim().trim('.')
        .let { if (it.length > Protocol.MAX_NAME_LENGTH) it.takeLast(Protocol.MAX_NAME_LENGTH) else it }
        .ifEmpty { "file" }
