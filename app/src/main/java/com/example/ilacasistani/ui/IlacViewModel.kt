package com.example.ilacasistani.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.Lookup
import com.example.ilacasistani.domain.model.RelatedDrug
import com.example.ilacasistani.domain.preferredCode
import com.example.ilacasistani.domain.repository.DrugRepository
import com.example.ilacasistani.domain.repository.BarcodeScanner
import com.example.ilacasistani.domain.repository.ThemeMode
import com.example.ilacasistani.domain.repository.ThemePreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IlacViewModel(
    private val repository: DrugRepository,
    private val scanner: BarcodeScanner,
    private val themes: ThemePreferences
) : ViewModel() {
    private val _state = MutableStateFlow(IlacUiState())
    val state: StateFlow<IlacUiState> = _state.asStateFlow()
    private var activeJob: Job? = null
    private var themeJob: Job? = null

    init {
        themeJob = viewModelScope.launch {
            val saved = themes.load()
            _state.update { it.copy(theme = saved) }
        }
        viewModelScope.launch {
            repository.history.collect { loaded ->
                _state.update { it.copy(history = loaded) }
            }
        }
    }

    // Açık / koyu tercihi hemen değişir, disk kaydı arkada gider.
    fun setTheme(mode: ThemeMode) {
        // Rengi hemen değiştirip ayarı arka planda kaydediyoruz.
        themeJob?.cancel()
        _state.update { it.copy(theme = mode) }
        themeJob = viewModelScope.launch { themes.save(mode) }
    }

    // Bütün bakılan ilaçları ayrı ekranda gösterir.
    fun openHistory() = navigate(Screen.History)

    // Yarım kalan aramayı kesip ana sayfaya döner.
    fun home() {
        activeJob?.cancel()
        _state.update { it.copy(stack = listOf(Screen.Home)) }
    }

    // Bir önceki ekrana döner, yükleme ekranını atlar.
    fun back() {
        activeJob?.cancel()
        _state.update { current ->
            val next = current.stack.toMutableList()
            if (next.size > 1) next.removeAt(next.lastIndex)
            while (next.size > 1 && next.last().isTransient()) next.removeAt(next.lastIndex)
            current.copy(stack = if (next.isEmpty()) listOf(Screen.Home) else next)
        }
    }

    // Fotoğraftan barkodu okuyup site aramasına gönderir.
    fun onImage(uri: String) {
        activeJob?.cancel()
        showBusy()
        activeJob = viewModelScope.launch {
            val code = try {
                scanner.scan(uri)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                navigate(Screen.Problem(error.message ?: "Fotoğraf işlenemedi"))
                return@launch
            }
            if (code.isNullOrBlank()) navigate(Screen.NeedsCode) else lookup(code)
        }
    }

    // Barkod veya ilaç adıyla siteye bakar; olmazsa kayıtlı karta düşer.
    fun lookup(query: String) {
        val text = preferredCode(query)
        if (text.isBlank()) {
            navigate(Screen.Problem("Barkod ya da ilaç adı boş"))
            return
        }
        startLookup(text) { repository.search(text) }
    }

    // Muadil veya diğer form satırına basınca o ilacın sayfasını açar.
    fun openLink(item: RelatedDrug) {
        startLookup(item.title, openDirectly = true) { repository.open(item) }
    }

    // WebView HTML'i verdiyse kartı buradan çıkarırız.
    fun onWebResult(page: Screen.Web, raw: String, pageUrl: String) {
        // Geri tuşundan sonra eski sayfanın cevabı gelebiliyor.
        if (_state.value.screen != page) return
        startLookup(page.query) { repository.interpretWebResult(raw, pageUrl, page.query) }
    }

    // Site doğrulaması bitmezse kayıtlı karta, o da yoksa hata ekranına düşer.
    fun webGaveUp(page: Screen.Web) {
        if (_state.value.screen != page) return
        activeJob?.cancel()
        activeJob = viewModelScope.launch { showCachedOrProblem(page.query, siteFailed = true) }
    }

    // Geçmişteki ilacı internete tekrar gitmeden açar.
    fun openSaved(drug: Drug) = navigate(Screen.Detail(drug, fromHistory = true))

    // Muadili açıp geri gelince yine aynı sekmeyi gösterelim.
    fun selectDetailTab(tab: Int) {
        _state.update { current ->
            val last = current.stack.lastOrNull() as? Screen.Detail ?: return@update current
            if (last.tab == tab) return@update current
            val stack = current.stack.toMutableList()
            stack[stack.lastIndex] = last.copy(tab = tab)
            current.copy(stack = stack)
        }
    }

    // Kaydı siler; o ilacın detayı açıksa ekranı da kapatır.
    fun remove(drug: Drug) {
        viewModelScope.launch {
            repository.forget(drug)
            _state.update { current ->
                val stack = current.stack.toMutableList()
                val top = stack.lastOrNull()
                if (top is Screen.Detail && top.drug.sameAs(drug)) {
                    stack.removeAt(stack.lastIndex)
                    while (stack.size > 1 && stack.last().isTransient()) stack.removeAt(stack.lastIndex)
                }
                current.copy(stack = if (stack.isEmpty()) listOf(Screen.Home) else stack)
            }
        }
    }

    // Telefondaki bütün ilaç kayıtlarını siler.
    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    // Bekleme ekranını açıp aramayı başlatır; kullanıcı geri dönünce işi iptal ederiz.
    private fun startLookup(query: String, openDirectly: Boolean = false, load: suspend () -> Lookup) {
        activeJob?.cancel()
        showBusy()
        activeJob = viewModelScope.launch {
            val lookup = try {
                load()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Lookup.Failed("Sayfa okunamadı. İnternet bağlantınızı kontrol edip tekrar deneyin.")
            }
            applyLookup(lookup, query, openDirectly = openDirectly)
        }
    }

    // Site cevabına göre detay, liste, kayıtlı kart veya hata ekranını seçer.
    private suspend fun applyLookup(
        lookup: Lookup,
        query: String,
        depth: Int = 0,
        openDirectly: Boolean = false
    ) {
        // Tek sonuç varsa bir de seçim ekranı göstermeyelim. Site aynı listeyi dönerse burada duruyoruz.
        val resolved = if (lookup is Lookup.Choices && lookup.items.size == 1 && depth < 2) {
            try {
                repository.open(lookup.items.first())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                lookup
            }
        } else {
            lookup
        }
        if (resolved is Lookup.Choices && resolved.items.size == 1 && depth < 2) {
            applyLookup(resolved, query, depth + 1, openDirectly)
            return
        }
        if (openDirectly && resolved is Lookup.Choices && depth < 3) {
            val pick = resolved.items.firstOrNull { it.title.equals(query, ignoreCase = true) }
                ?: resolved.items.firstOrNull {
                    it.title.startsWith(query, ignoreCase = true) || query.startsWith(it.title, ignoreCase = true)
                }
            if (pick != null) {
                val opened = try {
                    repository.open(pick)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                if (opened != null) {
                    applyLookup(opened, pick.title, depth + 1, openDirectly = false)
                    return
                }
            }
        }
        when (resolved) {
            is Lookup.Found -> {
                val saved = resolved.drug.copy(savedAt = System.currentTimeMillis())
                repository.remember(saved)
                navigate(Screen.Detail(saved, fromHistory = false))
            }
            is Lookup.Choices -> navigate(Screen.Choices(resolved.items))
            Lookup.NotFound -> showCachedOrProblem(query, missingOnSite = true)
            is Lookup.Blocked -> navigate(Screen.Web(resolved.url, resolved.query.ifBlank { query }))
            is Lookup.Failed -> showCachedOrProblem(query)
        }
    }

    // Ağ veya site cevap vermezse telefonda duran aynı ilacı açar.
    private suspend fun showCachedOrProblem(
        query: String,
        missingOnSite: Boolean = false,
        siteFailed: Boolean = false
    ) {
        val saved = repository.cached(query)
        if (saved != null) {
            navigate(Screen.Detail(saved, fromHistory = true))
            return
        }
        val message = when {
            missingOnSite -> "Bu arama İlaç Prospektüsü'nde bulunamadı."
            siteFailed -> "İlaç Prospektüsü sayfası açılmadı. Barkodu elle yazıp tekrar deneyin."
            else -> "Sayfa okunamadı. İnternet bağlantınızı kontrol edip tekrar deneyin."
        }
        navigate(Screen.Problem(message))
    }

    // Dönen çemberi gösterir.
    private fun showBusy() = navigate(Screen.Busy)

    // Yeni ekranı yığına koyar.
    private fun navigate(screen: Screen) {
        _state.update { it.copy(stack = push(it.stack, screen)) }
    }

    // Geri giderken bir daha yükleme ekranına uğramayalım.
    private fun push(stack: List<Screen>, screen: Screen): List<Screen> {
        val next = stack.toMutableList()
        if (next.lastOrNull()?.isTransient() == true) next[next.lastIndex] = screen else next.add(screen)
        return next
    }
}
