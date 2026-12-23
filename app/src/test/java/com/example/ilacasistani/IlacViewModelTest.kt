package com.example.ilacasistani

import com.example.ilacasistani.data.local.toEntity
import com.example.ilacasistani.data.remote.PageClient
import com.example.ilacasistani.data.remote.ProspectusPage
import com.example.ilacasistani.data.repository.DrugRepositoryImpl
import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.repository.BarcodeScanner
import com.example.ilacasistani.domain.repository.ThemeMode
import com.example.ilacasistani.domain.repository.ThemePreferences
import com.example.ilacasistani.ui.IlacViewModel
import com.example.ilacasistani.ui.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IlacViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val themes = object : ThemePreferences {
        var selected = ThemeMode.SYSTEM
        override suspend fun load() = selected
        override suspend fun save(mode: ThemeMode) { selected = mode }
    }
    private val page = """<h1>Deneme</h1><p class="fiyat">42,00 TL</p>"""

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun sample() = Drug(
        name = "Deneme",
        barcode = "8699522095650",
        activeIngredient = "",
        producer = "",
        price = "42,00 TL",
        prescription = "",
        reimbursement = "",
        form = "",
        atcCode = "",
        warnings = "",
        sideEffects = "",
        equivalents = emptyList(),
        otherForms = emptyList(),
        sourceUrl = "https://www.ilacprospektusu.com/ilac/1/deneme",
        savedAt = 10L
    )

    private fun model(
        status: Int = 200,
        barcode: String? = null,
        dao: MemoryDrugDao = MemoryDrugDao(),
        online: Boolean = true
    ): IlacViewModel {
        val repository = DrugRepositoryImpl(
            PageClient { url -> ProspectusPage(url, status, page) },
            dao,
            AppDispatchers(dispatcher, dispatcher),
            network = { online }
        )
        return IlacViewModel(repository, BarcodeScanner { barcode }, themes)
    }

    @Test
    fun remembersThemeAndHistoryWhenReopened() = runTest {
        val dao = MemoryDrugDao()
        val first = model(barcode = "8699522095650", dao = dao)
        first.setTheme(ThemeMode.DARK)
        first.onImage("test")
        advanceUntilIdle()
        assertEquals("8699522095650", (first.state.value.screen as Screen.Detail).drug.barcode)

        val next = model(dao = dao)
        advanceUntilIdle()
        assertEquals(ThemeMode.DARK, next.state.value.theme)
        next.openSaved(next.state.value.history.single())
        next.selectDetailTab(2)
        next.openHistory()
        next.back()
        assertEquals(2, (next.state.value.screen as Screen.Detail).tab)
        next.setTheme(ThemeMode.SYSTEM)
        advanceUntilIdle()
        assertEquals(ThemeMode.SYSTEM, themes.selected)
    }

    @Test
    fun backCancelsPendingSearchAndIgnoresLateWebResults() = runTest {
        val model = model(status = 403)
        model.lookup("Deneme")
        assertEquals(Screen.Busy, model.state.value.screen)
        model.back()
        advanceUntilIdle()
        assertEquals(Screen.Home, model.state.value.screen)

        model.lookup("Deneme")
        advanceUntilIdle()
        val web = model.state.value.screen as Screen.Web
        model.back()
        model.onWebResult(web, JSONObject.quote(page), web.url)
        model.webGaveUp(web)
        advanceUntilIdle()
        assertEquals(Screen.Home, model.state.value.screen)
        assertTrue(model.state.value.history.isEmpty())
    }

    @Test
    fun missingBarcodeAllowsManualSearchAndWebResponse() = runTest {
        val model = model(status = 403)
        model.onImage("test")
        advanceUntilIdle()
        assertEquals(Screen.NeedsCode, model.state.value.screen)
        model.lookup("8699522095650")
        advanceUntilIdle()
        val web = model.state.value.screen as Screen.Web
        model.onWebResult(web, JSONObject.quote(page), web.url)
        advanceUntilIdle()
        assertEquals("Deneme", (model.state.value.screen as Screen.Detail).drug.name)
        model.back()
        assertEquals(Screen.NeedsCode, model.state.value.screen)
    }

    @Test
    fun opensCachedDrugWhenOffline() = runTest {
        val dao = MemoryDrugDao()
        dao.upsert(sample().toEntity())
        val model = model(dao = dao, online = false)
        model.lookup("8699522095650")
        advanceUntilIdle()
        val detail = model.state.value.screen as Screen.Detail
        assertEquals("Deneme", detail.drug.name)
        assertTrue(detail.fromHistory)
    }
}
