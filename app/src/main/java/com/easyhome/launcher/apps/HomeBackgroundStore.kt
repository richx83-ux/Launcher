package com.easyhome.launcher.apps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.easyhome.launcher.policy.HomeBackground
import java.io.File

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

    /** Copies [uri] into app storage. False leaves the previous background in place. */
    fun saveFrom(uri: Uri): Boolean {
        val decoded = decode(uri, HomeBackground.MAX_SIDE) ?: return false
        val tmp = File(app.filesDir, "$FILE.tmp")
        return try {
            tmp.outputStream().use { out ->
                if (!decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)) return false
            }
            val backup = File(app.filesDir, "$FILE.bak")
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
            decoded.recycle()
            if (tmp.exists()) tmp.delete()
        }
    }

    fun load(maxSide: Int): Bitmap? {
        if (!hasImage()) return null
        return decodeFile(file, maxSide)
    }

    private fun decode(uri: Uri, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return null
        val sample = HomeBackground.sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = app.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        } ?: return null
        val orientation = app.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
        return orient(raw, orientation)
    }

    private fun decodeFile(source: File, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        val sample = HomeBackground.sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(source.path, opts)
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
    }
}
