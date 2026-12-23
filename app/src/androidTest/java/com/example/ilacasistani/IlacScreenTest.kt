package com.example.ilacasistani

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ilacasistani.data.remote.ProspectusParser
import com.example.ilacasistani.domain.model.Lookup
import com.example.ilacasistani.domain.repository.ThemeMode
import com.example.ilacasistani.ui.screen.DetailScreen
import com.example.ilacasistani.ui.screen.HomeScreen
import com.example.ilacasistani.ui.theme.IlacAsistaniTheme
import org.junit.Rule
import org.junit.Test

class IlacScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun themeMenuSwitchesBetweenAllModes() {
        compose.setContent {
            var theme by remember { mutableStateOf(ThemeMode.SYSTEM) }
            IlacAsistaniTheme(theme) {
                HomeScreen(emptyList(), theme, { theme = it }, {}, {}, {}, {})
            }
        }
        for ((from, to) in listOf("Sistem ayarı" to "Koyu", "Koyu" to "Açık", "Açık" to "Sistem ayarı")) {
            compose.onNodeWithContentDescription("Tema seç, $from").performClick()
            compose.onNodeWithText(to).performClick()
            compose.onNodeWithContentDescription("Tema seç, $to").assertIsDisplayed()
        }
    }

    @Test
    fun alternativesOnlyDisplayPricedProducts() {
        val html = """
            <h1>Deneme</h1><p class="fiyat">100 TL</p>
            <section id="muadiller"><ul>
              <li><a class="t-ad" href="/ilac/1/a">Fiyatsız</a></li>
              <li><a class="t-ad" href="/ilac/2/b">Fiyatlı</a><span class="tutar">80 TL</span></li>
            </ul></section>
        """
        val drug = (ProspectusParser.parse(html, "https://www.ilacprospektusu.com/ilac/3/c", "") as Lookup.Found).drug
        compose.setContent {
            var tab by remember { mutableStateOf(0) }
            IlacAsistaniTheme(ThemeMode.DARK) {
                DetailScreen(drug, false, tab, { tab = it }, {}, {}, {})
            }
        }
        compose.onNodeWithText("Muadiller").performClick()
        compose.onNodeWithText("Fiyatsız").assertDoesNotExist()
        compose.onNodeWithText("Fiyatlı").assertIsDisplayed()
        compose.onNodeWithText("80 TL (20,00 TL daha ucuz)").assertIsDisplayed()
    }
}
