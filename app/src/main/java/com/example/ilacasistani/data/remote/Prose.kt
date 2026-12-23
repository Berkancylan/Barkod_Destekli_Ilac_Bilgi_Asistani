package com.example.ilacasistani.data.remote

import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.util.Locale

// HTML bölümünü satır listesine çevirir.
internal fun Element.guideLines(): List<String> = tidyLines(collectText(), maxLines = 180)

// Etiketleri atıp düz metni çıkarır.
private fun Element.collectText(): String {
    // Etiketleri doğrudan silince başlıkla altındaki cümle birbirine yapışıyor.
    val raw = StringBuilder()
    // Ağacı dolaşırken başlıkları ayrı satırda tutarız.
    fun walk(node: Node) {
        when (node) {
            is TextNode -> raw.append(node.wholeText)
            is Element -> when (node.tagName()) {
                "script", "style", "svg" -> Unit
                "br" -> raw.append('\n')
                "a" -> raw.append(node.text())
                "p", "li", "h3", "h4" -> {
                    raw.append('\n')
                    val boldOnly = node.children().size == 1 &&
                        node.child(0).tagName() in setOf("b", "strong") &&
                        node.text().trim() == node.child(0).text().trim()
                    if (boldOnly) {
                        raw.append("# ").append(node.text().trim()).append('\n')
                    } else {
                        node.childNodes().forEach { walk(it) }
                        raw.append('\n')
                    }
                }
                else -> node.childNodes().forEach { walk(it) }
            }
        }
    }
    walk(this)
    return raw.toString()
}

// Boşlukları sadeleştirip gereksiz satırları atar.
private fun tidyLines(raw: String, maxLines: Int): List<String> {
    return raw
        .replace('\u00a0', ' ')
        .replace(Regex("[ \\t]+"), " ")
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { shapeLine(it) }
        .filter { it.isNotEmpty() && !skipLine(it) }
        .take(maxLines)
        .toList()
}

// Sonraki başlığa kadar olan kısmı keser.
internal fun List<String>.untilHeading(vararg keys: String): List<String> {
    val end = indexOfFirst { line ->
        line.startsWith("# ") && keys.any { key -> line.plain().contains(key.plain()) }
    }
    return if (end < 0) this else take(end)
}

// Satırları ekranda okunacak paragrafa birleştirir.
internal fun List<String>.article(limit: Int = 24): String {
    return readable()
        .map { if (it.startsWith("# ")) it.removePrefix("# ").trim() else it }
        .filter { it.isNotEmpty() }
        .take(limit)
        .joinToString("\n")
        .trim()
}

// Başlığa göre tek bir alt bölümü alır.
internal fun List<String>.section(vararg keys: String): List<String> {
    val start = indexOfFirst { line ->
        line.startsWith("# ") && keys.any { key -> line.plain().contains(key.plain()) }
    }
    if (start < 0) return emptyList()
    val rest = drop(start + 1)
    val end = rest.indexOfFirst { it.startsWith("# ") }
    return if (end < 0) rest else rest.take(end)
}

// Bazı sayfalarda her bölümün sonuna aynı e-imza açıklaması eklenmiş.
private fun List<String>.readable(): List<String> = filter { line ->
    val text = line.removePrefix("# ").removePrefix("• ").plain()
    "5070" !in text &&
        "elektronik imza" !in text &&
        "dogrulama kodu" !in text &&
        "ebys" !in text &&
        "siklik dereceleri" !in text &&
        !text.startsWith("cok yaygin") &&
        !text.startsWith("yaygin:") &&
        !text.startsWith("yaygin olmayan") &&
        !text.startsWith("seyrek") &&
        !text.startsWith("cok seyrek") &&
        !text.startsWith("bilinmiyor: eldeki")
}

// Türkçe harfleri sadeleştirip başlık karşılaştırmayı kolaylaştırır.
private fun String.plain(): String = lowercase(Locale.forLanguageTag("tr"))
    .replace('ı', 'i')
    .replace('ş', 's')
    .replace('ğ', 'g')
    .replace('ü', 'u')
    .replace('ö', 'o')
    .replace('ç', 'c')

private fun shapeLine(line: String): String {
    // Prospektüsteki "madde .... miktar" satırlarını küçük ekranda da okunur tutalım.
    val dotted = Regex("""^(.+?)\s*\.{4,}\s*(.+)$""").find(line)
    if (dotted != null) {
        val name = dotted.groupValues[1].replace(Regex("""\s*\(INN\)\s*"""), " ").replace(Regex("\\s+"), " ").trim()
        val amount = dotted.groupValues[2].trim()
        return "• $name — $amount"
    }
    if (line.startsWith("# ")) return line.replace(Regex("\\s+"), " ")
    val bullet = line.startsWith("•") || line.startsWith("·") || line.startsWith("- ") ||
        line.startsWith("—") || line.startsWith("–")
    val plain = line.removePrefix("•").removePrefix("·").removePrefix("-").removePrefix("—").removePrefix("–")
        .trim()
        .replace(Regex("\\s+"), " ")
    if (bullet) return "• $plain"
    if (plain.length < 80 && Regex("""^\d+(\.\d+)+\s+\S""").containsMatchIn(plain)) return "# $plain"
    val letters = plain.filter { it.isLetter() }
    if (letters.length >= 8 && plain.length <= 70 && plain == plain.uppercase(Locale.forLanguageTag("tr"))) {
        return "# $plain"
    }
    return plain
}

// "Eğer," gibi kopuk kalıntıları göstermeyiz.
private fun skipLine(line: String): Boolean {
    val plain = line.removePrefix("# ").removePrefix("• ").trim()
    return plain.equals("Eğer,", ignoreCase = true) ||
        plain.startsWith("Yardımcı maddeler için")
}
