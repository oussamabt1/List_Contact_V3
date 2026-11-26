package com.example.contacts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.widget.ImageView
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object PhotoUtils {

    private const val MAX_SIZE = 1024

    /**
     * Copie l'image (galerie ou caméra) dans le stockage interne, réduite à ~1024 px et
     * orientée correctement. Évite de dépendre d'un URI externe qui pourrait disparaître.
     */
    fun saveScaled(context: Context, source: Uri): File? {
        return try {
            val cr = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIZE) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp = cr.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null

            val rotation = cr.openInputStream(source)?.use { exifRotation(it) } ?: 0
            if (rotation != 0) {
                val m = Matrix().apply { postRotate(rotation.toFloat()) }
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }

            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val out = File(dir, "photo_${System.currentTimeMillis()}.jpg")
            FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            out
        } catch (e: Exception) {
            null
        }
    }

    private fun exifRotation(stream: java.io.InputStream): Int =
        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    fun deleteQuietly(path: String?) {
        if (path != null) runCatching { File(path).delete() }
    }
}

/** Affiche la photo du contact, ou l'icône par défaut si absente/illisible. */
fun ImageView.showContactPhoto(path: String?) {
    val f = path?.let { File(it) }
    if (f != null && f.exists()) {
        setImageURI(Uri.fromFile(f))
    } else {
        setImageResource(R.drawable.ic_person)
    }
}
