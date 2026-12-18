package com.luckybathgrooming.pos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BoardingDurationCalculatorTest {
    private val start = 1_000_000L

    @Test
    fun exactlyTwentyFourHoursCountsOneDay() {
        assertEquals(1L, BoardingDurationCalculator.billableDays(start, start + BoardingDurationCalculator.DAY_MILLIS))
    }

    @Test
    fun twentyFourHoursAndFiveHoursFiftyNineMinutesCountsOneDay() {
        val elapsed = BoardingDurationCalculator.DAY_MILLIS + 5L * 60L * 60L * 1000L + 59L * 60L * 1000L
        assertEquals(1L, BoardingDurationCalculator.billableDays(start, start + elapsed))
    }

    @Test
    fun twentyFourHoursAndSixHoursCountsTwoDays() {
        val elapsed = BoardingDurationCalculator.DAY_MILLIS + BoardingDurationCalculator.EXTRA_DAY_THRESHOLD_MILLIS
        assertEquals(2L, BoardingDurationCalculator.billableDays(start, start + elapsed))
    }

    @Test
    fun sixHoursRemainderCountsOneDay() {
        assertEquals(1L, BoardingDurationCalculator.billableDays(start, start + BoardingDurationCalculator.EXTRA_DAY_THRESHOLD_MILLIS))
    }

    @Test
    fun checkoutMustBeAfterCheckin() {
        assertThrows(IllegalArgumentException::class.java) {
            BoardingDurationCalculator.billableDays(start, start)
        }
    }

    @Test
    fun negativeTimestampIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            BoardingDurationCalculator.billableDays(-1L, start)
        }
    }
}
