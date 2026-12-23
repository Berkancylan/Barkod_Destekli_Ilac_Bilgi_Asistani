package com.example.ilacasistani

import com.example.ilacasistani.domain.model.Price
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceTest {
    @Test
    fun ignoresMissingAmountsAndOtherNumbers() {
        listOf("", "Fiyatı bulunamadı", "250 mg", "8699525092472", "0,00 TL", "-5 TL", "— ₺", "9,999 TL").forEach {
            assertNull(it, Price.findIn(it))
        }
    }

    @Test
    fun comparesPricesInKurus() {
        val current = Price.findIn("1.000,01 TL")
        assertEquals("999.99 TL (0,02 TL daha ucuz)", Price.findIn("999.99 TL")?.comparedTo(current))
        assertEquals("1.000,01 TL", Price.findIn("1.000,01 TL")?.comparedTo(current))
        assertEquals("12,50 ₺", Price.findIn("12,50 ₺")?.comparedTo(null))
        assertEquals("₺55", Price.findIn("Üretici · ₺55")?.label)
        assertEquals("25 tl", Price.findIn("25 tl")?.label)
    }
}
