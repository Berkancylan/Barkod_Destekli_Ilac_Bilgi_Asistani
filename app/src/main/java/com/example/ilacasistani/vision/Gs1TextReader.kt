package com.example.ilacasistani.vision

import android.graphics.Bitmap
import com.example.ilacasistani.domain.GtinText
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.math.min

internal object Gs1TextReader {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    // Barkod çizgisi okunmazsa kutudaki GTIN yazısından kod çıkarır.
    suspend fun read(bitmap: Bitmap, io: CoroutineDispatcher): String? {
        readText(bitmap, io)?.let { return it }
        for (piece in quadrants(bitmap)) {
            val enlarged = enlarge(piece)
            try {
                readText(enlarged, io)?.let { return it }
            } finally {
                if (enlarged !== piece) enlarged.recycle()
                piece.recycle()
            }
        }
        return null
    }

    // ML Kit yazıyı okur, içinden GTIN ayıklanır.
    private suspend fun readText(bitmap: Bitmap, io: CoroutineDispatcher): String? {
        if (bitmap.isRecycled || bitmap.width < 40 || bitmap.height < 40) return null
        currentCoroutineContext().ensureActive()
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            // ML Kit'i beklerken barkodu çözen iş parçacığını meşgul etmeyelim.
            val text = withContext(io) {
                Tasks.await(recognizer.process(image), 20, TimeUnit.SECONDS).text
            }
            GtinText.productCode(text)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    // Yazı tam ortada kalırsa ikiye bölünmesin diye parçaları biraz üst üste bindiriyoruz.
    private fun quadrants(bitmap: Bitmap): Sequence<Bitmap> = sequence {
        val width = (bitmap.width * 0.62f).toInt().coerceAtLeast(1)
        val height = (bitmap.height * 0.62f).toInt().coerceAtLeast(1)
        val lefts = listOf(0, (bitmap.width - width).coerceAtLeast(0))
        val tops = listOf(0, (bitmap.height - height).coerceAtLeast(0))
        for (top in tops) {
            for (left in lefts) yield(Bitmap.createBitmap(bitmap, left, top, width, height))
        }
    }

    // Küçük kırpımı okunacak kadar büyütür.
    private fun enlarge(bitmap: Bitmap): Bitmap {
        val minSide = min(bitmap.width, bitmap.height)
        if (minSide >= 1000) return bitmap
        val factor = min(1000f / minSide, 2200f / maxOf(bitmap.width, bitmap.height))
        if (factor <= 1f) return bitmap
        val width = (bitmap.width * factor).toInt().coerceAtLeast(1)
        val height = (bitmap.height * factor).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
