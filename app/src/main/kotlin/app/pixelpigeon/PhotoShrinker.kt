package app.pixelpigeon

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val LONG_SIDE = 1280
private const val QUALITY = 70
private const val WORTH_SHRINKING = 150 * 1024

fun Loaded.isShrinkable(): Boolean =
    bytes.size > WORTH_SHRINKING && mime in listOf("image/jpeg", "image/png", "image/webp")

/**
 * Resizes a photo for sending. Re-encoding also drops the location and camera details stored in the file.
 * Returns null if the picture cannot be read or would not get smaller.
 */
fun Loaded.shrunk(): Loaded? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= LONG_SIDE) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null

    val scale = minOf(1f, LONG_SIDE.toFloat() / max(decoded.width, decoded.height))
    val matrix = Matrix().apply {
        setScale(scale, scale)
        orient(this)
    }
    val turned = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    // JPEG has no transparency, so see-through areas are laid on white.
    val flat = Bitmap.createBitmap(turned.width, turned.height, Bitmap.Config.ARGB_8888)
    Canvas(flat).apply {
        drawColor(Color.WHITE)
        drawBitmap(turned, 0f, 0f, null)
    }
    val out = ByteArrayOutputStream()
    flat.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
    if (out.size() >= bytes.size) return null
    return Loaded(name.substringBeforeLast('.') + "-small.jpg", "image/jpeg", out.toByteArray())
}

/** Cameras often store a photo sideways and note the turn separately; apply it before that note is lost. */
private fun Loaded.orient(matrix: Matrix) {
    val tag = ExifInterface(ByteArrayInputStream(bytes))
        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    when (tag) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
    }
}
