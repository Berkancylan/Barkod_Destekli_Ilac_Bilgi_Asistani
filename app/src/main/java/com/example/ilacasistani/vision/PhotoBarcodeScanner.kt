package com.example.ilacasistani.vision

import android.content.Context
import android.net.Uri
import com.example.ilacasistani.AppDispatchers
import com.example.ilacasistani.domain.repository.BarcodeScanner
import kotlinx.coroutines.withContext

class PhotoBarcodeScanner(
    private val context: Context,
    private val dispatchers: AppDispatchers
) : BarcodeScanner {
    // Kutu fotoğrafını okur, bitince bitmap'i bellekten atar.
    override suspend fun scan(uri: String): String? = withContext(dispatchers.io) {
        val bitmap = ImageProcessor.load(context, Uri.parse(uri))
        try {
            withContext(dispatchers.computation) { BarcodeDecoder.find(bitmap, dispatchers.io) }
        } finally {
            // Kullanıcı geri dönse bile büyük fotoğraf bellekte kalmasın.
            bitmap.recycle()
        }
    }
}
