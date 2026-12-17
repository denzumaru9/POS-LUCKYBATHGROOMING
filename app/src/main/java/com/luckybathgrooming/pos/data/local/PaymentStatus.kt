package com.luckybathgrooming.pos.data.local

/**
 * Derives the persisted bill status from its total and received payments.
 * Callers must validate payment amounts and transaction existence separately.
 */
fun paymentStatus(totalAmount: Long, paidAmount: Long): String {
    require(totalAmount >= 0L) { "Total transaksi tidak valid." }
    require(paidAmount in 0L..totalAmount) { "Jumlah pembayaran tidak valid." }
    return when {
        paidAmount == 0L -> "UNPAID"
        paidAmount == totalAmount -> "PAID"
        else -> "PARTIAL"
    }
}
