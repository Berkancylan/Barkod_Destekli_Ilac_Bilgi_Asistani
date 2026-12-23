package com.example.ilacasistani.domain.repository

fun interface BarcodeScanner {
    // Fotoğraftaki 13 haneli barkodu okur.
    suspend fun scan(uri: String): String?
}
