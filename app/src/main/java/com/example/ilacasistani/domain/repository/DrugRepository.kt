package com.example.ilacasistani.domain.repository

import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.Lookup
import com.example.ilacasistani.domain.model.RelatedDrug
import kotlinx.coroutines.flow.Flow

interface DrugRepository {
    val history: Flow<List<Drug>>

    // Barkod veya ad ile siteden ilaç arar.
    suspend fun search(query: String): Lookup

    // Listeden seçilen muadilin sayfasını açar.
    suspend fun open(item: RelatedDrug): Lookup

    // Cloudflare sonrası gelen HTML'i ilaç kartına çevirir.
    suspend fun interpretWebResult(raw: String, pageUrl: String, query: String): Lookup

    // Bakılan ilacı telefona kaydeder.
    suspend fun remember(drug: Drug)

    // Tek bir kaydı siler.
    suspend fun forget(drug: Drug)

    // Bütün geçmişi siler.
    suspend fun clearHistory()

    // İnternet yokken aynı barkod veya isimle kayıtlı ilacı verir.
    suspend fun cached(query: String): Drug?
}
