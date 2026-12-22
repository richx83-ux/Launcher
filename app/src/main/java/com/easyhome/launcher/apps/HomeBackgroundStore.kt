package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.easyhome.launcher.policy.HomeBackground
import java.io.File
import java.io.InputStream

/**
 * Optional home picture. The chosen image is copied into app storage so the
 * home screen does not depend on the gallery still granting the original URI.
 * No file means the plain background.
 */
class HomeBackgroundStore(context: Context) {
    private val app = context.applicationContext
    private val file = File(app.filesDir, FILE)

    fun hasImage(): Boolean = file.isFile && file.length() > 0L

    fun clear() {
        file.delete()
    }

    /**
     * Reads the picker [uri] and copies a decoded picture into app storage.
     * False means the file could not be read. The previous background stays.
     */
    fun saveFrom(uri: Uri): Boolean {
        rememberRead(uri)
        val picked = File(app.cacheDir, PICK)
        return try {
            if (!copyUri(uri, picked)) return false
            val decoded = decodePicked(picked, HomeBackground.MAX_SIDE) ?: return false
            try {
                writeJpeg(decoded)
            } finally {
                decoded.recycle()
            }
        } catch (e: Exception) {
            false
        } finally {
            picked.delete()
        }
    }

    fun load(maxSide: Int): Bitmap? {
        if (!hasImage()) return null
        return decodeBitmapFile(file, maxSide)
    }

    private fun rememberRead(uri: Uri) {
        try {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (e: SecurityException) {
            // Photo picker grants are often temporary. The copy below uses that grant.
        } catch (e: Exception) {
            // Some providers do not offer a persistable grant.
        }
    }

    private fun copyUri(uri: Uri, dest: File): Boolean {
        dest.delete()
        val input = openUri(uri) ?: return false
        return try {
            input.use { source ->
                dest.outputStream().use { output -> source.copyTo(output) }
            }
            dest.isFile && dest.length() > 0L
        } catch (e: Exception) {
            dest.delete()
            false
        }
    }

    private fun openUri(uri: Uri): InputStream? {
        try {
            app.contentResolver.openInputStream(uri)?.let { return it }
        } catch (e: Exception) {
            // Fall through to a file descriptor. Some gallery URIs only open that way.
        }
        return try {
            val descriptor = app.contentResolver.openFileDescriptor(uri, "r") ?: return null
            ParcelFileDescriptor.AutoCloseInputStream(descriptor)
        } catch (e: Exception) {
            null
        }
    }

    private fun decodePicked(source: File, maxSide: Int): Bitmap? {
        decodeBitmapFile(source, maxSide)?.let { raw ->
            return orient(raw, exifOrientation(source))
        }
        return decodeWithImageDecoder(source, maxSide)
    }

    private fun decodeBitmapFile(source: File, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Bounds-only decode returns a null bitmap on success. Read outWidth instead.
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = HomeBackground.sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(source.path, opts)
    }

    private fun decodeWithImageDecoder(source: File, maxSide: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < 28) return null
        return try {
            val image = ImageDecoder.createSource(source)
            ImageDecoder.decodeBitmap(image) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                val width = info.size.width
                val height = info.size.height
                val longest = maxOf(width, height)
                if (longest > maxSide && longest > 0) {
                    val scale = maxSide.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun exifOrientation(source: File): Int {
        return try {
            ExifInterface(source.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun writeJpeg(decoded: Bitmap): Boolean {
        val tmp = File(app.filesDir, "$FILE.tmp")
        val backup = File(app.filesDir, "$FILE.bak")
        return try {
            tmp.outputStream().use { out ->
                if (!decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)) return false
            }
            if (backup.exists()) backup.delete()
            if (file.exists() && !file.renameTo(backup)) return false
            if (!tmp.renameTo(file)) {
                if (backup.exists()) backup.renameTo(file)
                return false
            }
            backup.delete()
            true
        } catch (e: Exception) {
            false
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    private fun orient(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = HomeBackground.rotationDegrees(orientation)
        val mirror = HomeBackground.mirrored(orientation)
        if (degrees == 0 && !mirror) return bitmap
        val matrix = Matrix()
        if (mirror) matrix.preScale(-1f, 1f)
        if (degrees != 0) matrix.postRotate(degrees.toFloat())
        val turned = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (turned != bitmap) bitmap.recycle()
        return turned
    }

    private companion object {
        const val FILE = "home_background.jpg"
        const val PICK = "home_background_pick"
    }
}
