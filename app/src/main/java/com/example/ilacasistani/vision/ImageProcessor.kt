package com.example.ilacasistani.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri

object ImageProcessor {
    // Fotoğrafı telefonun tuttuğu yönde açar, çok büyükse küçültür.
    fun load(context: Context, uri: Uri): Bitmap {
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        // Çok küçültünce kutudaki (01) satırını okumak zorlaşıyor.
        val sample = sampleSize(bounds.outWidth, bounds.outHeight, 2200)
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Fotoğraf okunamadı")

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90  -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return decoded
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        decoded.recycle()
        return rotated
    }

    // Kenar 2200'ü geçmesin diye küçültme katsayısı.
    private fun sampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var size = 1
        while (width / size > maxEdge || height / size > maxEdge) size *= 2
        return size
    }
}
