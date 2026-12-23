package com.example.ilacasistani.data.remote

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ProspectusPage(val url: String, val status: Int, val html: String)

fun interface PageClient {
    fun fetch(address: String): ProspectusPage
}

object ProspectusClient : PageClient {
    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

    // Barkod veya adı site arama adresine çevirir.
    fun searchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://www.ilacprospektusu.com/ara?q=$encoded"
    }

    // HTTPS üzerinden sayfayı indirir, bitince bağlantıyı kapatır.
    override fun fetch(address: String): ProspectusPage {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9,en;q=0.8")
        }
        return try {
            val status = connection.responseCode
            val html = if (status in 200..299) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else ""
            ProspectusPage(connection.url.toString(), status, html)
        } finally {
            connection.disconnect()
        }
    }
}
