package com.example.ilacasistani.domain.model

data class RelatedDrug(
    val title: String,
    val url: String,
    val note: String = ""
) {
    val price = Price.findIn(note)
    val description = price?.let { note.replace(it.label, "").trim(' ', '·', ',', '•') } ?: note
}

data class Drug(
    val name: String,
    val barcode: String,
    val activeIngredient: String,
    val producer: String,
    val price: String,
    val prescription: String,
    val reimbursement: String,
    val form: String,
    val atcCode: String,
    val purpose: String = "",
    val usage: String = "",
    val avoid: String = "",
    val warnings: String,
    val sideEffects: String,
    val equivalents: List<RelatedDrug>,
    val otherForms: List<RelatedDrug>,
    val sourceUrl: String,
    val savedAt: Long = System.currentTimeMillis()
) {
    val listedPrice = Price.findIn(price)

    // Aynı kutuyu bir kez adıyla, bir kez barkoduyla arayınca geçmişte iki kere çıkmasın.
    fun sameAs(other: Drug): Boolean =
        sourceUrl == other.sourceUrl || (barcode.isNotBlank() && barcode == other.barcode)
}

sealed class Lookup {
    data class Found(val drug: Drug) : Lookup()
    data class Choices(val items: List<RelatedDrug>) : Lookup()
    data object NotFound : Lookup()
    data class Blocked(val url: String, val query: String) : Lookup()
    data class Failed(val message: String) : Lookup()
}
