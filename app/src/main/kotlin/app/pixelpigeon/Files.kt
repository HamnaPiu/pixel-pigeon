package app.pixelpigeon

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import app.pixelpigeon.core.Protocol
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FileTooLargeException : IOException()

class Loaded(val name: String, val mime: String, val bytes: ByteArray)

private fun ContentResolver.displayName(uri: Uri): String =
    query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    } ?: uri.lastPathSegment ?: "file"

/** Reads at most [limit] bytes, so a huge pick cannot exhaust memory on a small phone. */
private fun ContentResolver.read(uri: Uri, limit: Int): ByteArray {
    val input = openInputStream(uri) ?: throw IOException("Cannot open")
    return input.use {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var n = it.read(buffer)
        while (n >= 0) {
            if (out.size() + n > limit) throw FileTooLargeException()
            out.write(buffer, 0, n)
            n = it.read(buffer)
        }
        out.toByteArray()
    }
}

/** One file is sent as it is; several are bundled into a ZIP. */
fun ContentResolver.load(uris: List<Uri>): Loaded {
    val limit = Protocol.MAX_FILE_BYTES
    if (uris.size == 1) {
        val uri = uris.single()
        return Loaded(displayName(uri), getType(uri) ?: "application/octet-stream", read(uri, limit))
    }
    val out = ByteArrayOutputStream()
    val used = HashSet<String>()
    var total = 0
    ZipOutputStream(out).use { zip ->
        for (uri in uris) {
            val bytes = read(uri, limit - total)
            total += bytes.size
            val original = displayName(uri).replace('/', '_').replace('\\', '_')
            var name = original
            var n = 2
            while (!used.add(name)) name = "${n++}-$original"
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
            zip.closeEntry()
        }
    }
    if (out.size() > limit) throw FileTooLargeException()
    return Loaded("pigeon-bundle.zip", "application/zip", out.toByteArray())
}
