package com.example.ilacasistani

import com.example.ilacasistani.data.remote.PageClient
import com.example.ilacasistani.data.remote.ProspectusPage
import com.example.ilacasistani.data.repository.DrugRepositoryImpl
import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.Lookup
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DrugRepositoryTest {
    private fun dispatchers() = AppDispatchers(UnconfinedTestDispatcher(), UnconfinedTestDispatcher())

    private fun sample(
        name: String = "Parol",
        barcode: String = "8699548012345",
        sourceUrl: String = "https://www.ilacprospektusu.com/ilac/18/parol",
        savedAt: Long = 10L
    ) = Drug(
        name = name,
        barcode = barcode,
        activeIngredient = "Parasetamol",
        producer = "Atabay",
        price = "79,10 TL",
        prescription = "Reçetesiz",
        reimbursement = "Ödüyor",
        form = "tablet",
        atcCode = "N02BE01",
        warnings = "Karaciğer",
        sideEffects = "Nadiren döküntü",
        equivalents = emptyList(),
        otherForms = emptyList(),
        sourceUrl = sourceUrl,
        savedAt = savedAt
    )

    @Test
    fun remembersAndFindsCachedDrug() = runTest {
        val dao = MemoryDrugDao()
        val repository = DrugRepositoryImpl(
            PageClient { url -> ProspectusPage(url, 200, "") },
            dao,
            dispatchers()
        )
        repository.remember(sample())
        assertEquals("Parol", repository.history.first().single().name)
        assertEquals("Parol", repository.cached("8699548012345")?.name)
        repository.remember(sample(savedAt = 99L))
        assertEquals(1, repository.history.first().size)
        repository.forget(sample())
        assertTrue(repository.history.first().isEmpty())
    }

    @Test
    fun skipsNetworkWhenOffline() = runTest {
        var fetched = false
        val repository = DrugRepositoryImpl(
            PageClient { url ->
                fetched = true
                ProspectusPage(url, 200, "<h1>Parol</h1><p class=\"fiyat\">79,10 TL</p>")
            },
            MemoryDrugDao(),
            dispatchers(),
            network = { false }
        )
        assertTrue(repository.search("Parol") is Lookup.Failed)
        assertTrue(!fetched)
    }
}
