package com.luckybathgrooming.pos.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PaymentStatusTest {
    @Test
    fun zeroReceivedPaymentIsUnpaid() {
        assertEquals("UNPAID", paymentStatus(100_000L, 0L))
    }

    @Test
    fun paymentBelowTotalIsPartial() {
        assertEquals("PARTIAL", paymentStatus(100_000L, 25_000L))
    }

    @Test
    fun exactTotalPaymentIsPaid() {
        assertEquals("PAID", paymentStatus(100_000L, 100_000L))
    }

    @Test
    fun zeroTotalAndZeroPaymentIsUnpaid() {
        assertEquals("UNPAID", paymentStatus(0L, 0L))
    }

    @Test
    fun negativeTotalIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            paymentStatus(-1L, 0L)
        }
    }

    @Test
    fun paymentAboveTotalIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            paymentStatus(100L, 101L)
        }
    }

    @Test
    fun negativePaymentIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            paymentStatus(100L, -1L)
        }
    }
}
