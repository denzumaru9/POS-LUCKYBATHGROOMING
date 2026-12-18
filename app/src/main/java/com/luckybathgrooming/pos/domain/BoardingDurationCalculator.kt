package com.luckybathgrooming.pos.domain

/**
 * Computes boarding billable days from check-in/check-out timestamps.
 *
 * Business rule: every completed 24-hour block counts as one day; a remaining
 * block of at least 6 hours adds one day. A remainder below 6 hours adds none.
 * This helper intentionally does not apply a minimum-day charge or pricing;
 * those rules must be confirmed separately if the business needs them.
 */
object BoardingDurationCalculator {
    const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L
    const val EXTRA_DAY_THRESHOLD_MILLIS: Long = 6L * 60L * 60L * 1000L

    fun billableDays(checkInEpochMillis: Long, checkOutEpochMillis: Long): Long {
        require(checkInEpochMillis >= 0L) { "Check-in timestamp must be non-negative" }
        require(checkOutEpochMillis >= 0L) { "Checkout timestamp must be non-negative" }
        require(checkOutEpochMillis > checkInEpochMillis) { "Checkout must be after check-in" }

        val elapsedMillis = Math.subtractExact(checkOutEpochMillis, checkInEpochMillis)
        val fullDays = elapsedMillis / DAY_MILLIS
        val remainder = elapsedMillis % DAY_MILLIS
        return Math.addExact(fullDays, if (remainder >= EXTRA_DAY_THRESHOLD_MILLIS) 1L else 0L)
    }
}
