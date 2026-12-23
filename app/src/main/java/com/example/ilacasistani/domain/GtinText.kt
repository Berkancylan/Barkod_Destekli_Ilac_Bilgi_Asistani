package com.example.ilacasistani.domain

object GtinText {
    // Örneğin kutuda (01)08699522095650 yazıyorsa aratacağımız barkod 8699522095650.
    fun productCode(raw: String): String? {
        val text = normalize(raw)
        val marker = Regex("""\(?\s*[0O]\s*1\s*\)?""")
        return marker.findAll(text).firstNotNullOfOrNull { match ->
            if (!isApplicationId(text, match)) return@firstNotNullOfOrNull null
            codeAfter(text, match.range.last + 1)
        }
    }

    // (01) gerçekten uygulama kodu mu, yoksa rastgele 01 mi bakar.
    private fun isApplicationId(text: String, match: MatchResult): Boolean {
        val token = match.value
        if ('(' in token || ')' in token) return true
        val previous = text.getOrNull(match.range.first - 1)
        return previous == null || !previous.isDigit()
    }

    // 14 haneden baştaki sıfırı atıp 869 ile başlayan barkodu alır.
    private fun codeAfter(text: String, start: Int): String? {
        val gtin = digitsAfter(text, start)
        if (gtin.length != 14 || !gtin.startsWith("0")) return null
        val code = gtin.drop(1)
        return code.takeIf { it.startsWith("869") }
    }

    // (01)'den sonraki rakamları toplar; O ve l harfini düzeltir.
    private fun digitsAfter(text: String, start: Int): String {
        val digits = StringBuilder()
        var index = start
        while (index < text.length && digits.length < 14) {
            when (val char = text[index]) {
                in '0'..'9' -> digits.append(char)
                // Kamera bazen sıfırı O, biri de küçük L diye okuyor.
                'O', 'o' -> digits.append('0')
                'I', 'l', '|' -> digits.append('1')
                ' ', '\n', '\r', '\t', '.', '-', ':' -> Unit
                else -> break
            }
            index++
        }
        return digits.toString()
    }

    // Tam geniş parantez ve rakamları normal hale getirir.
    private fun normalize(raw: String): String = buildString(raw.length) {
        for (char in raw) {
            when (char) {
                '（', '【' -> append('(')
                '）', '】' -> append(')')
                in '０'..'９' -> append('0' + (char - '０'))
                else -> append(char)
            }
        }
    }
}
