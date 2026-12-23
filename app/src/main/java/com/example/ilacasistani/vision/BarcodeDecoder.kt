package com.example.ilacasistani.vision

import android.graphics.Bitmap
import android.graphics.Matrix
import com.example.ilacasistani.domain.preferredCode
import com.google.zxing.BarcodeFormat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object BarcodeDecoder {
    private val formats = listOf(BarcodeFormat.EAN_13, BarcodeFormat.CODE_128)

    // Önce çizgili barkodu, olmazsa kutudaki (01) yazısını dener.
    suspend fun find(bitmap: Bitmap, io: CoroutineDispatcher): String? {
        if (bitmap.width < 40 || bitmap.height < 40) return null
        var fallback: String? = null
        for (angle in listOf(0f, 90f, 180f)) {
            currentCoroutineContext().ensureActive()
            val turned = if (angle == 0f) bitmap else rotate(bitmap, angle)
            try {
                for (piece in regions(turned)) {
                    try {
                        currentCoroutineContext().ensureActive()
                        val raw = ZxingReader.read(piece, formats) ?: continue
                        val code = preferredCode(raw)
                        if (code.length != 13 || !code.all { it.isDigit() }) continue
                        if (code.startsWith("869")) return code
                        if (fallback == null) fallback = code
                    } finally {
                        if (piece !== turned) piece.recycle()
                    }
                }
            } finally {
                if (turned !== bitmap) turned.recycle()
            }
        }
        // Çizgiler net değilse karekodun yanındaki (01) satırını da deniyoruz.
        currentCoroutineContext().ensureActive()
        return Gs1TextReader.read(bitmap, io) ?: fallback
    }

    // Şeritleri tek tek kesiyoruz. Barkodu bulunca kalanları hiç oluşturmuyoruz.
    private fun regions(bitmap: Bitmap): Sequence<Bitmap> = sequence {
        val width = bitmap.width
        val height = bitmap.height
        yield(bitmap)
        yield(Bitmap.createBitmap(bitmap, 0, height - height / 3, width, height / 3))
        yield(Bitmap.createScaledBitmap(bitmap, width / 2, height / 2, true))
        for (index in 0 until 4) {
            val top = height * index / 4
            yield(Bitmap.createBitmap(bitmap, 0, top, width, height * (index + 1) / 4 - top))
        }
        for (index in 0 until 4) {
            val left = width * index / 4
            yield(Bitmap.createBitmap(bitmap, left, 0, width * (index + 1) / 4 - left, height))
        }
    }

    // Kutuyu çevirip barkodu bir kez daha deneriz.
    private fun rotate(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
