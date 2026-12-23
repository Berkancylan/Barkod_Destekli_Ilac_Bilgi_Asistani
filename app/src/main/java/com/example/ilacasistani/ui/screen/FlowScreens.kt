package com.example.ilacasistani.ui.screen

import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ilacasistani.data.remote.ProspectusClient
import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.RelatedDrug
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Arama sürerken dönen çember.
@Composable
fun BusyScreen() {
    Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
            Text("Yükleniyor", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        }
    }
}

// Fotoğraftan kod çıkmazsa 13 haneyi elle yazdırır.
@Composable
fun NeedsCodeScreen(onSearch: (String) -> Unit, onBack: () -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    var code by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopBar("Barkod okunamadı", onBack)
        Text("Kutudaki 13 haneli barkodu yaz. Türkiye ilaç barkodları 869 ile başlar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.filter { char -> char.isDigit() }.take(13) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Barkod") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); onSearch(code) }),
            colors = fieldColors()
        )
        ActionButton("Ara") { keyboard?.hide(); onSearch(code) }
    }
}

// Aynı ada birden fazla ilaç düşünce listeden seçtirir.
@Composable
fun ChoiceScreen(items: List<RelatedDrug>, onOpen: (RelatedDrug) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TopBar("Arama sonuçları", onBack)
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("${items.size} sonuç bulundu. İncelemek istediğiniz ilacı seçin.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 10.dp))
            }
            items(items, key = { it.url }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .clickable { onOpen(item) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Medication, null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                        if (item.note.isNotBlank()) Text(item.note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// Telefonda duran ilaç kayıtlarını listeler.
@Composable
fun HistoryScreen(
    history: List<Drug>,
    onOpen: (Drug) -> Unit,
    onRemove: (Drug) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit
) {
    val format = remember { SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr")) }
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TopBar("Son bakılanlar", onBack) {
            if (history.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Geçmişi sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (history.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(80.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                    }
                    Text("İlaç geçmişiniz burada", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    Text("İncelediğiniz ilaçlara buradan yeniden ulaşabilirsiniz.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("${history.size} ilaç kaydı", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 6.dp))
                }
                items(history, key = { "${it.sourceUrl}-${it.savedAt}" }) { drug ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier.weight(1f).clickable { onOpen(drug) }.padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(drug.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium, maxLines = 2)
                            val subtitle = remember(drug) {
                                listOf(drug.price, format.format(Date(drug.savedAt)))
                                    .filter { it.isNotBlank() }.joinToString(" · ")
                            }
                            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onRemove(drug) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "${drug.name} kaydını sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// Bulunamadı veya bağlantı koptu mesajı.
@Composable
fun ProblemScreen(text: String, onHome: () -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(text, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
            ActionButton("Başa dön", onHome)
        }
    }
}

// Site doğrulama isterse sayfayı arkada açıp HTML'i alır.
@Composable
fun WebScreen(
    url: String,
    onResult: (String, String) -> Unit,
    onGiveUp: () -> Unit
) {
    val resultCallback by rememberUpdatedState(onResult)
    val giveUpCallback by rememberUpdatedState(onGiveUp)
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        AndroidView(
            modifier = Modifier.size(1.dp),
            factory = { context ->
                WebView(context).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.loadsImagesAutomatically = false
                    settings.blockNetworkImage = true
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = ProspectusClient.USER_AGENT
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        private var started = false
                        private var attempts = 0

                        override fun onPageFinished(view: WebView, finishedUrl: String?) {
                            if (started) return
                            started = true
                            grab(view)
                        }

                        private fun grab(view: WebView) {
                            if (view.tag != url) return
                            // Sayfa hazır olmadan koca HTML'i her denemede telefona taşımayalım.
                            val script = """
                                document.querySelector('section#yan-etkiler, a.t-ad, p.fiyat, [data-ilac-sayfa]')
                                    ? document.documentElement.outerHTML : null
                            """.trimIndent()
                            view.evaluateJavascript(script) { raw ->
                                if (view.tag != url) return@evaluateJavascript
                                if (!raw.isNullOrBlank() && raw != "null") {
                                    resultCallback(raw, view.url ?: url)
                                } else if (++attempts >= 8) {
                                    giveUpCallback()
                                } else {
                                    view.postDelayed({ grab(view) }, 1200)
                                }
                            }
                        }
                    }
                    tag = url
                    loadUrl(url)
                }
            },
            onRelease = { view ->
                view.tag = null
                view.stopLoading()
                view.destroy()
            }
        )
        BusyScreen()
    }
}

// Yeşil dolu düğme.
@Composable
private fun ActionButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(label, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

// Barkod kutusunun kenar rengini temaya uydurur.
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
)
