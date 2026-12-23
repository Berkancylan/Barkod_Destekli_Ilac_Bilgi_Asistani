package com.example.ilacasistani.domain.model

import java.math.BigDecimal

class Price private constructor(val label: String, private val amount: BigDecimal) {
    // Bu fiyat daha ucuzsa farkı parantez içinde yazar.
    fun comparedTo(current: Price?): String {
        if (current == null || amount >= current.amount) return label
        val difference = (current.amount - amount).setScale(2).toPlainString().replace('.', ',')
        return "$label ($difference TL daha ucuz)"
    }

    companion object {
        // Notta barkod ve doz da var. Sadece para biriminin yanındaki sayıyı alıyoruz.
        private const val NUMBER = """(?:\d{1,3}(?:\.\d{3})+(?:,\d{1,2})?|\d{1,9}(?:[.,]\d{1,2})?)"""
        private val pattern = Regex(
            """(?<![\p{L}\d.,\-−])(?:($NUMBER)\s*(?:TL|TRY|₺)|₺\s*($NUMBER))(?![\p{L}\d])""",
            RegexOption.IGNORE_CASE
        )

        // Metindeki TL tutarını yakalar.
        fun findIn(text: String): Price? {
            val match = pattern.findAll(text).lastOrNull() ?: return null
            val number = match.groupValues[1].ifEmpty { match.groupValues[2] }
            // 1.250,50 ile 1250.50 aynı tutar. Kuruş farkını hesaplarken yuvarlama olmasın.
            val normalized = when {
                ',' in number -> number.replace(".", "").replace(',', '.')
                number.substringAfterLast('.', "").length == 3 -> number.replace(".", "")
                else -> number
            }
            val amount = normalized.toBigDecimalOrNull() ?: return null
            return if (amount.signum() > 0) Price(match.value, amount) else null
        }
    }
}

// Fiyatı olmayan muadilleri listeden çıkarır.
fun Sequence<RelatedDrug>.pricedAlternatives(): List<RelatedDrug> =
    filter { it.price != null }.distinctBy { it.url }.take(12).toList()
