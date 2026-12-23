package com.example.ilacasistani.data.repository

import com.example.ilacasistani.AppDispatchers
import com.example.ilacasistani.data.local.DrugDao
import com.example.ilacasistani.data.local.NetworkStatus
import com.example.ilacasistani.data.local.toDrug
import com.example.ilacasistani.data.local.toEntity
import com.example.ilacasistani.data.remote.PageClient
import com.example.ilacasistani.data.remote.ProspectusClient
import com.example.ilacasistani.data.remote.ProspectusParser
import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.Lookup
import com.example.ilacasistani.domain.model.RelatedDrug
import com.example.ilacasistani.domain.preferredCode
import com.example.ilacasistani.domain.repository.DrugRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONTokener

class DrugRepositoryImpl(
    private val client: PageClient,
    private val dao: DrugDao,
    private val dispatchers: AppDispatchers,
    private val network: NetworkStatus = NetworkStatus { true }
) : DrugRepository {
    override val history: Flow<List<Drug>> =
        dao.observe().map { rows -> rows.map { it.toDrug() } }.flowOn(dispatchers.io)

    // Ağ yoksa siteye gitmiyoruz; ViewModel kayıtlı karta bakıyor.
    override suspend fun search(query: String): Lookup {
        if (!network.online()) {
            return Lookup.Failed("Sayfa okunamadı. İnternet bağlantınızı kontrol edip tekrar deneyin.")
        }
        return lookup(ProspectusClient.searchUrl(query), query)
    }

    // Listeden seçilen ilacın sayfasını açar.
    override suspend fun open(item: RelatedDrug) = lookup(item.url, item.title)

    // Sayfayı indirir, duruma göre kart, liste veya hata döner.
    private suspend fun lookup(address: String, query: String): Lookup {
        val page = withContext(dispatchers.io) { client.fetch(address) }
        return when (page.status) {
            403, 503 -> Lookup.Blocked(address, query)
            404 -> Lookup.NotFound
            // Sayfayı beklerken işlemciyi kullanmıyoruz. Metni ayırma işi indirme bitince başlıyor.
            in 200..299 -> withContext(dispatchers.computation) {
                ProspectusParser.parse(page.html, page.url, query)
            }
            else -> Lookup.Failed("İlaç bilgileri alınamadı. Biraz sonra tekrar deneyin.")
        }
    }

    // WebView'in verdiği HTML metnini ilaç kartına çevirir.
    override suspend fun interpretWebResult(raw: String, pageUrl: String, query: String): Lookup =
        withContext(dispatchers.computation) {
            // WebView metni tırnaklarla ve kaçış karakterleriyle gönderiyor.
            val html = JSONTokener(raw).nextValue() as? String ?: return@withContext Lookup.NotFound
            when (val result = ProspectusParser.parse(html, pageUrl, query)) {
                is Lookup.Blocked -> Lookup.Failed("Site doğrulamayı tamamlayamadı. Biraz sonra tekrar deneyin.")
                else -> result
            }
        }

    // Aynı ilacı tekrar bakınca eski satırı silip en üste yazıyoruz.
    override suspend fun remember(drug: Drug) {
        withContext(dispatchers.io) {
            dao.deleteSame(drug.sourceUrl, drug.barcode)
            dao.upsert(drug.toEntity())
            dao.trim()
        }
    }

    // Tek kaydı tablodan siler.
    override suspend fun forget(drug: Drug) {
        withContext(dispatchers.io) { dao.deleteSame(drug.sourceUrl, drug.barcode) }
    }

    // Tablodaki bütün ilaçları siler.
    override suspend fun clearHistory() {
        withContext(dispatchers.io) { dao.clear() }
    }

    // İnternet yoksa aynı barkod veya isimle daha önce bakılan ilacı döner.
    override suspend fun cached(query: String): Drug? = withContext(dispatchers.io) {
        val text = query.trim()
        if (text.isEmpty()) return@withContext null
        val code = preferredCode(text)
        val items = dao.all().map { it.toDrug() }
        items.firstOrNull { it.barcode.isNotBlank() && it.barcode == code }
            ?: items.firstOrNull { it.name.equals(text, ignoreCase = true) }
            ?: items.firstOrNull { it.name.contains(text, ignoreCase = true) }
    }
}
