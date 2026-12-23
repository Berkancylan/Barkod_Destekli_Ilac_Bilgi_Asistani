package com.example.ilacasistani

import com.example.ilacasistani.domain.GtinText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GtinTextTest {
    @Test
    fun dropsFirstDigitAfterApplicationId() {
        assertEquals("8699522095650", GtinText.productCode("(01)08699522095650"))
    }

    @Test
    fun stopsBeforeTheNextField() {
        val line = "(01)08699522095650(17)260101(10)AB12"
        assertEquals("8699522095650", GtinText.productCode(line))
    }

    @Test
    fun allowsSpacesAndAMissingParenthesis() {
        assertEquals("8699522095650", GtinText.productCode("01) 0 869 9522 095650"))
    }

    @Test
    fun readsTheNumberOnTheNextLine() {
        val printed = "(01)\n08699522095650"
        assertEquals("8699522095650", GtinText.productCode(printed))
    }

    @Test
    fun ignoresExpiryThatContainsZeroOne() {
        assertNull(GtinText.productCode("(17)260101(10)LOT"))
    }
}
