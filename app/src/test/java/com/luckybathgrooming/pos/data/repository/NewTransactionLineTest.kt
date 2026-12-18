package com.luckybathgrooming.pos.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NewTransactionLineTest {
    @Test
    fun lineTotalMultipliesQuantityByUnitPrice() {
        val line = NewTransactionLine(
            category = "Produk",
            itemName = "Makanan kucing",
            quantity = 3,
            unitPrice = 12500L
        )

        assertEquals(37500L, line.lineTotal)
    }

    @Test
    fun zeroPriceProducesZeroLineTotal() {
        val line = NewTransactionLine(
            category = "Lainnya",
            itemName = "Item gratis",
            quantity = 2,
            unitPrice = 0L
        )

        assertEquals(0L, line.lineTotal)
    }

    @Test
    fun lineTotalRejectsLongOverflow() {
        val line = NewTransactionLine(
            category = "Produk",
            itemName = "Nominal besar",
            quantity = Int.MAX_VALUE,
            unitPrice = Long.MAX_VALUE
        )

        assertThrows(ArithmeticException::class.java) {
            line.lineTotal
        }
    }
}
