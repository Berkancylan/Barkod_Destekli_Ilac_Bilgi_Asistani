package com.example.ilacasistani.vision

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.InvertedLuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer

internal object ZxingReader {
    // ZXing ile hem normal hem ters renkli barkodu okumayı dener.
    fun read(bitmap: Bitmap, formats: List<BarcodeFormat>): String? {
        if (bitmap.isRecycled || bitmap.width < 40 || bitmap.height < 40) return null
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to formats
        )
        val reader = MultiFormatReader()
        // Koyu zemindeki açık renkli barkodlar için renkleri ters çevirip bir daha deniyoruz.
        for (candidate in listOf(source, InvertedLuminanceSource(source))) {
            for (binarizer in listOf(HybridBinarizer(candidate), GlobalHistogramBinarizer(candidate))) {
                try {
                    val text = reader.decode(BinaryBitmap(binarizer), hints).text?.trim()
                    if (!text.isNullOrEmpty()) return text
                } catch (_: Exception) {
                    reader.reset()
                }
            }
        }
        return null
    }
}
