package com.example.ilacasistani.data.remote

import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.Lookup
import com.example.ilacasistani.domain.model.RelatedDrug
import com.example.ilacasistani.domain.model.Price
import com.example.ilacasistani.domain.model.pricedAlternatives
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.util.Locale

object ProspectusParser {
    private const val ORIGIN = "https://www.ilacprospektusu.com"
    private val drugPath = Regex("^/ilac/\\d+/")

    // Cloudflare doğrulama sayfasını ilaç içeriğinden ayırır.
    fun isBlocked(html: String): Boolean = isBlocked(html, Jsoup.parse(html, ORIGIN))

    // İlaç gelmişse Cloudflare betiğine aldanmayız.
    private fun isBlocked(html: String, doc: Document): Boolean {
        val lower = html.lowercase()
        val hasChallenge = "cf-browser-verification" in lower ||
            "challenge-platform" in lower ||
            "just a moment" in lower ||
            "attention required" in lower
        if (!hasChallenge) return false
        // Doğrulama betiği bazen normal sayfada da var. İlaç geldiyse boşuna beklemeyelim.
        return !doc.hasDrugContent() && doc.select("a.t-ad").none { row(it) != null }
    }

    // HTML'i ilaç kartı, sonuç listesi veya bulunamadı haline çevirir.
    fun parse(html: String, pageUrl: String, requestedBarcode: String): Lookup {
        if (html.isBlank()) return Lookup.NotFound
        val doc = Jsoup.parse(html, pageUrl.ifBlank { ORIGIN })
        if (isBlocked(html, doc)) return Lookup.Blocked(pageUrl, requestedBarcode)
        val drugAddress = Regex("/ilac/\\d+/").containsMatchIn(pageUrl)
        if (doc.hasDrugContent() || (drugAddress && doc.selectFirst("h1") != null)) {
            return Lookup.Found(readDrug(doc, pageUrl, requestedBarcode))
        }
        val choices = doc.select("a.t-ad").mapNotNull { row(it) }.distinctBy { it.url }
        if (choices.isNotEmpty()) return Lookup.Choices(choices)
        return Lookup.NotFound
    }

    // Başlık, künye, kullanım ve muadil listesini ilaç kartına doldurur.
    private fun readDrug(doc: Document, pageUrl: String, requestedBarcode: String): Drug {
        val facts = linkedFacts(doc)
        val barcode = barcodeOf(doc, requestedBarcode)
        val kub = lines(doc, "uyarilar-onlemler")
        val leaflet = lines(doc, "formul")
        // Bazı sayfalarda ayrı başlık yok, aynı bilgi KÜB metninin içinde kalıyor.
        val purpose = lines(doc, "endikasyonlar").article().ifBlank { kub.section("endikasyon").article() }
        val usage = lines(doc, "kullanim-dozu").untilHeading("ozel populasyon").article()
            .ifBlank { kub.section("uygulama sekli").ifEmpty { kub.section("pozoloji") }.article() }
        val avoid = lines(doc, "kontrendikasyonlar").article()
            .ifBlank { leaflet.section("kullanmayiniz").ifEmpty { kub.section("kontrendikasyon") }.article() }
        val longLeaflet = kub.any { line ->
            val text = line.lowercase()
            "4.1" in text || "endikasyon" in text || "farmasötik" in text
        }
        val warnings = if (longLeaflet) {
            leaflet.section("dikkatli").ifEmpty { kub.section("ozel kullanim") }.article()
        } else {
            kub.article()
        }
        val sideEffects = lines(doc, "yan-etkiler").article()
            .ifBlank { kub.section("istenmeyen", "4.8").article() }
        return Drug(
            name = doc.selectFirst("h1")?.text()?.trim().orEmpty().ifBlank { "İlaç" },
            barcode = barcode,
            activeIngredient = facts["Etken madde"].orEmpty(),
            producer = facts["Üretici"].orEmpty(),
            price = doc.selectFirst("p.fiyat")?.text()?.trim().orEmpty(),
            prescription = facts["Reçete"].orEmpty(),
            reimbursement = facts["SGK"].orEmpty().ifBlank { facts["SGK durumu"].orEmpty() },
            form = sentenceCase(facts["Form"].orEmpty()),
            atcCode = facts["ATC kodu"].orEmpty(),
            purpose = purpose,
            usage = usage,
            avoid = avoid,
            warnings = warnings,
            sideEffects = sideEffects,
            equivalents = rows(doc, "muadiller"),
            otherForms = rows(doc, "formlar"),
            sourceUrl = pageUrl,
            savedAt = System.currentTimeMillis()
        )
    }

    // Başlık ve fiyat veya yan etki varsa bu bir ilaç sayfasıdır.
    private fun Document.hasDrugContent(): Boolean = selectFirst("h1") != null &&
        (selectFirst("section#yan-etkiler") != null || selectFirst("p.fiyat") != null)

    // Verilen bölümün metin satırlarını alır.
    private fun lines(doc: Document, id: String): List<String> {
        return doc.selectFirst("section#$id .metin")?.guideLines().orEmpty()
    }

    // Muadil veya form listesini fiyatı olanlarla sınırlar.
    private fun rows(doc: Document, id: String): List<RelatedDrug> {
        // Önce fiyatı kontrol ediyoruz ki ilk 12 satır boşsa alttaki ilaçlar kaybolmasın.
        return doc.select("section#$id a.t-ad").asSequence()
            .mapNotNull { row(it, requirePrice = true) }
            .pricedAlternatives()
    }

    // Tek muadil satırını başlık, adres ve not olarak okur.
    private fun row(anchor: Element, requirePrice: Boolean = false): RelatedDrug? {
        val href = anchor.attr("href").substringBefore("?")
        val path = if (href.startsWith("http")) href.substringAfter("ilacprospektusu.com") else href
        if (!drugPath.containsMatchIn(path)) return null
        val title = anchor.text().trim()
        if (title.isEmpty()) return null
        val card = anchor.closest("li, tr") ?: anchor.parent()
        val amount = card?.selectFirst(".tutar")?.text()?.trim()
        if (requirePrice && amount != null && Price.findIn(amount) == null) return null
        val note = listOf(
            card?.selectFirst(".t-alt")?.text()?.trim().orEmpty(),
            card?.selectFirst(".iyi")?.text()?.trim().orEmpty(),
            amount.orEmpty()
        ).filter { it.isNotEmpty() }.joinToString(" · ")
        val absolute = if (href.startsWith("http")) href else ORIGIN + if (href.startsWith("/")) href else "/$href"
        return RelatedDrug(title, absolute.substringBefore("?"), note)
    }

    // Künyeden etken madde, üretici, form gibi alanları toplar.
    private fun linkedFacts(doc: org.jsoup.nodes.Document): Map<String, String> {
        val facts = linkedMapOf<String, String>()
        doc.select(".kunye > span").forEach { span ->
            val label = span.ownText().trim()
            val value = span.select("a").joinToString(" + ") { it.text().trim() }
            if (label in listOf("Etken madde", "Üretici") && value.isNotBlank()) facts[label] = value
        }
        doc.select("dt").forEach { dt ->
            val label = dt.text().trim()
            val value = dt.nextElementSibling()?.takeIf { it.tagName() == "dd" }?.text()?.trim().orEmpty()
            if (label.isNotEmpty() && value.isNotEmpty()) facts[label] = value
        }
        return facts
    }

    // Sayfadaki 13 haneyi alır, yoksa kullanıcının yazdığına bakılır.
    private fun barcodeOf(doc: Document, requested: String): String {
        val pageBarcode = doc.selectFirst("[data-ilac-sayfa][data-barkod]")?.attr("data-barkod").orEmpty()
        if (pageBarcode.matches(Regex("\\d{13}"))) return pageBarcode
        val fromArt = Regex("Barkod\\s*(\\d{13})")
            .find(doc.selectFirst(".barkod[aria-label], .barkod [aria-label]")?.attr("aria-label").orEmpty())
            ?.groupValues
            ?.get(1)
        if (!fromArt.isNullOrBlank()) return fromArt
        val digits = requested.filter { it.isDigit() }
        return if (digits.length == 13) digits else ""
    }

    // "tablet" gibi değerleri "Tablet" yapar.
    private fun sentenceCase(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return trimmed
        val first = trimmed.substring(0, 1).uppercase(Locale.forLanguageTag("tr"))
        return first + trimmed.substring(1)
    }
}
