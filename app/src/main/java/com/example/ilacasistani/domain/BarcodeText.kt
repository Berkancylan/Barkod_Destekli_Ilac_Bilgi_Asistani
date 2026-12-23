package com.example.ilacasistani.domain

// Arama kutusuna ilaç adı da yazılabildiği için kod bulamazsak metni olduğu gibi bırakıyoruz.
fun preferredCode(raw: String): String {
    val compact = raw.replace("\u001d", "")
    Regex("01(\\d{14})").find(compact)?.groupValues?.get(1)?.let { gtin ->
        return if (gtin.startsWith("0")) gtin.drop(1) else gtin
    }
    Regex("869\\d{10}").find(compact)?.value?.let { return it }
    val digits = compact.filter { it.isDigit() }
    if (digits.length == 14 && digits.startsWith("0")) return digits.drop(1)
    return if (digits.length == 13) digits else raw.trim()
}
