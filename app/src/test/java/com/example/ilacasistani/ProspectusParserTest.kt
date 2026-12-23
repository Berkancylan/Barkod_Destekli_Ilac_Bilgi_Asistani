package com.example.ilacasistani

import com.example.ilacasistani.data.local.RelatedDrugConverters
import com.example.ilacasistani.data.remote.ProspectusParser
import com.example.ilacasistani.domain.model.Lookup
import com.example.ilacasistani.domain.preferredCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProspectusParserTest {
    @Test
    fun readsCurrentSourceHeaderAndNestedBarcode() {
        val html = """
            <div class="ilac" data-ilac-sayfa data-barkod="8699717010109">
              <h1>Parol 500 mg 20 Tablet</h1>
              <p class="kunye">
                <span>Etken madde <a href="/ara/ilac/etken-madde/parasetamol">Parasetamol</a></span>
                <span>Üretici <a href="/firma/18/atabay">Atabay İlaç Fabrikası A.Ş.</a></span>
              </p>
              <p class="fiyat">79,10 TL</p>
              <div class="barkod"><svg aria-label="Barkod 8699717010109"></svg></div>
            </div>
        """.trimIndent()
        val page = "https://www.ilacprospektusu.com/ilac/18/parol-500-mg-20-tablet"
        val drug = (ProspectusParser.parse(html, page, "Parol") as Lookup.Found).drug
        assertEquals("Parasetamol", drug.activeIngredient)
        assertEquals("Atabay İlaç Fabrikası A.Ş.", drug.producer)
        assertEquals("8699717010109", drug.barcode)
        val withoutData = html.replace("data-barkod=\"8699717010109\"", "")
        assertEquals("8699717010109", (ProspectusParser.parse(withoutData, page, "Parol") as Lookup.Found).drug.barcode)
    }

    @Test
    fun readsStructuredDrugPage() {
        val html = """
            <html><body>
            <h1>Augmentin Bid 1000 mg 14 Filmtablet</h1>
            <p class="fiyat">183,14 TL</p>
            <dl>
              <div><dt>Etken madde</dt><dd>Amoksisilin + Klavulanik Asit</dd></div>
              <div><dt>Üretici</dt><dd>GlaxoSmithKline</dd></div>
              <div><dt>Form</dt><dd>tablet</dd></div>
              <div><dt>Reçete</dt><dd>Reçete ile satılır</dd></div>
              <div><dt>SGK</dt><dd>Ödüyor</dd></div>
              <div><dt>ATC kodu</dt><dd>J01CR02</dd></div>
            </dl>
            <div class="barkod" aria-label="Barkod 8699522095650"></div>
            <section id="yan-etkiler"><h2>Yan etkileri</h2><div class="metin"><p>İshal görülebilir.</p><p>Döküntü bildirilmiştir.</p></div></section>
            <section id="uyarilar-onlemler"><div class="metin">
              <p><b>4.1 Terapötik endikasyonlar</b></p><p>Sinüzit ve bronşit tedavisinde kullanılır.</p>
              <p><b>Uygulama şekli:</b></p><p>Tablet bir bardak su ile yutulur.</p>
            </div></section>
            <section id="formul"><div class="metin">
              <p><b>KULLANMAYINIZ</b></p><p>• Beta laktam alerjiniz varsa</p>
              <p><b>DİKKATLİ KULLANINIZ</b></p><p>• Karaciğer hastalığınız varsa</p>
            </div></section>
            <section id="muadiller"><ul class="tablo"><li><a class="t-ad" href="/ilac/55/amoklavin">Amoklavin</a><span class="t-alt">DEVA, barkod 8699525092472</span><span class="tutar">152,62 TL</span></li></ul></section>
            </body></html>
        """.trimIndent()
        val lookup = ProspectusParser.parse(html, "https://www.ilacprospektusu.com/ilac/298/augmentin", "8699522095650")
        assertTrue(lookup is Lookup.Found)
        val drug = (lookup as Lookup.Found).drug
        assertEquals("Augmentin Bid 1000 mg 14 Filmtablet", drug.name)
        assertEquals("8699522095650", drug.barcode)
        assertEquals("Amoksisilin + Klavulanik Asit", drug.activeIngredient)
        assertEquals("Tablet", drug.form)
        assertEquals("183,14 TL", drug.price)
        assertTrue(drug.purpose.contains("Sinüzit"))
        assertTrue(drug.usage.contains("yutulur"))
        assertTrue(drug.avoid.contains("Beta laktam"))
        assertTrue(drug.warnings.contains("Karaciğer"))
        assertTrue(drug.sideEffects.contains("İshal"))
        assertTrue(drug.sideEffects.contains("Döküntü"))
        assertEquals(1, drug.equivalents.size)
        assertEquals("DEVA, barkod 8699525092472 · 152,62 TL", drug.equivalents.first().note)
    }

    @Test
    fun readsPatientSectionsInsteadOfEmptyKubHeadings() {
        val html = """
            <html><body>
            <h1>Fullfresh Tek Dozluk Göz Damlası</h1>
            <p class="fiyat">120,00 TL</p>
            <section id="endikasyonlar"><h2>Ne için kullanılır?</h2><div class="metin">
              <p>FULLFRESH, 30 adet tek dozluk flakon içeren ambalajlarda sunulmaktadır.</p>
              <p>Bu amaçla göz kuruluğu gibi durumlarda kullanılır.</p>
              <p>Bu belge 5070 sayılı Elektronik İmza Kanunu uyarınca elektronik olarak imzalanmıştır.</p>
            </div></section>
            <section id="kullanim-dozu"><h2>Nasıl kullanılır?</h2><div class="metin">
              <p>Rahatsız olan göze 1 veya 2 damla uygulanır.</p>
              <p><b>Uygulama şekli:</b></p>
              <p>Kapakçığı çevirerek açınız ve göze damlatınız.</p>
              <p><b>Özel popülasyonlara ilişkin ek bilgiler:</b></p>
              <p>Çocuklara özel bir doz ayarlaması bulunmamaktadır.</p>
            </div></section>
            <section id="kontrendikasyonlar"><div class="metin"><p>Etkin maddeye karşı hassasiyet görülen durumlarda kullanılmamalıdır.</p></div></section>
            <section id="uyarilar-onlemler"><div class="metin"><p>Kontakt lensler her uygulamadan önce çıkarılmalıdır.</p><p>Kullanılmayan kısmı atılmalıdır.</p></div></section>
            <section id="yan-etkiler"><div class="metin">
              <p>Çok yaygın: 10 hastanın en az 1'inde görülebilir.</p>
              <p><b>Bilinmiyor:</b></p>
              <p>— Gözde tahriş</p>
              <p>— Gözde ağrı</p>
            </div></section>
            </body></html>
        """.trimIndent()
        val drug = (ProspectusParser.parse(html, "https://www.ilacprospektusu.com/ilac/437/fullfresh", "8699844611323") as Lookup.Found).drug
        assertTrue(drug.purpose.contains("göz kuruluğu"))
        assertTrue(drug.purpose.contains("5070").not())
        assertTrue(drug.usage.contains("damla"))
        assertTrue(drug.usage.contains("damlatınız"))
        assertTrue(drug.usage.contains("Çocuklara").not())
        assertTrue(drug.avoid.contains("hassasiyet"))
        assertTrue(drug.warnings.contains("Kontakt"))
        assertTrue(drug.sideEffects.contains("tahriş"))
        assertTrue(drug.sideEffects.contains("ağrı"))
        assertTrue(drug.sideEffects.contains("Çok yaygın").not())
    }

    @Test
    fun readsADrugPageThatHasNoPriceBlock() {
        val html = """
            <html><body>
            <h1>Parol 500 mg 20 Tablet</h1>
            <section id="muadiller"><a class="t-ad" href="/ilac/2/diger">Diğer Parol</a></section>
            </body></html>
        """.trimIndent()
        val lookup = ProspectusParser.parse(html, "https://www.ilacprospektusu.com/ilac/18/parol-500", "parol")
        assertTrue(lookup is Lookup.Found)
        assertEquals("Parol 500 mg 20 Tablet", (lookup as Lookup.Found).drug.name)
    }

    @Test
    fun returnsChoicesFromSearchTable() {
        val html = """
            <html><body>
            <ul class="tablo">
              <li><a class="t-ad" href="/ilac/18/parol-500">Parol 500 mg</a><span class="t-alt">Parasetamol</span><span class="tutar">79,10 TL</span></li>
              <li><a class="t-ad" href="/ilac/18/parol-plus">Parol Plus</a></li>
              <li><a class="t-ad" href="/ilac/rehber">İlaçlar</a></li>
            </ul>
            </body></html>
        """.trimIndent()
        val lookup = ProspectusParser.parse(html, "https://www.ilacprospektusu.com/ara/ilac?q=parol", "parol")
        assertTrue(lookup is Lookup.Choices)
        assertEquals(2, (lookup as Lookup.Choices).items.size)
    }

    @Test
    fun prefersTurkishGtin() {
        assertEquals("8699522095650", preferredCode("0108699522095650"))
        assertEquals("8699522095650", preferredCode("8699522095650"))
        assertEquals("Augmentin", preferredCode("Augmentin"))
    }

    @Test
    fun filtersBothListsBeforeLimitingAndKeepsThePricedDuplicate() {
        val withoutPrice = (1..14).joinToString("") {
            """<li><a class="t-ad" href="/ilac/$it/urun">Ürün $it</a><span class="t-alt">500 mg · 8699525092472</span></li>"""
        }
        val rows = """
            $withoutPrice
            <li><a class="t-ad" href="/ilac/15/bos">Boş</a><span class="tutar">— TL</span></li>
            <li><a class="t-ad" href="/ilac/16/sifir">Sıfır</a><span class="tutar">0,00 TL</span></li>
            <li><a class="t-ad" href="/ilac/1/urun">İlk ürün</a><span class="tutar">1.250,25 TL</span></li>
            <li><a class="t-ad" href="/ilac/17/fiyat">Diğeri</a><span class="tutar">₺95,50</span></li>
        """
        val html = """
            <h1>Deneme</h1><p class="fiyat">1.300,00 TL</p>
            <section id="muadiller"><ul>$rows</ul></section>
            <section id="formlar"><ul>$rows</ul></section>
        """
        val drug = (ProspectusParser.parse(html, "https://www.ilacprospektusu.com/ilac/3/a", "") as Lookup.Found).drug
        assertEquals(listOf("İlk ürün", "Diğeri"), drug.equivalents.map { it.title })
        assertEquals(drug.equivalents, drug.otherForms)
        assertEquals("1.250,25 TL (49,75 TL daha ucuz)", drug.equivalents.first().price?.comparedTo(drug.listedPrice))
    }

    @Test
    fun dropsRelatedDrugsWithoutAPrice() {
        val raw = """
            [{"title":"Boş","url":"b","note":"Barkod 8699525092472"},
             {"title":"Dolu","url":"c","note":"Üretici · 42,00 TL"},
             {"title":"Fiyatsız","url":"d","note":"500 mg · —"}]
        """.trimIndent()
        val saved = RelatedDrugConverters().toRelated(raw)
        assertEquals("Dolu", saved.single().title)
        assertEquals("Üretici", saved.single().description)
        assertEquals("42,00 TL", saved.single().price?.label)
    }

    @Test
    fun acceptsCompleteDrugPagesWithCloudflareTelemetry() {
        val html = """
            <h1>Parol</h1><p class="fiyat">79,10 TL</p>
            <script src="/cdn-cgi/challenge-platform/scripts/jsd/main.js"></script>
        """.trimIndent()
        assertFalse(ProspectusParser.isBlocked(html))
        assertTrue(ProspectusParser.parse(html, "https://www.ilacprospektusu.com/ilac/18/parol", "") is Lookup.Found)
        assertTrue(ProspectusParser.isBlocked("<title>Just a moment...</title><script src='/cdn-cgi/challenge-platform/x'></script>"))
    }

}
