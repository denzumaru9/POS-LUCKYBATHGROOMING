package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Query

data class DailyReceiptSummary(val method: String, val receivedAmount: Long, val paymentCount: Int)
data class DailyExpenseSummary(val entryType: String, val status: String, val amount: Long, val entryCount: Int)

@Dao
interface FinanceReportDao {
 @Query("""
  SELECT method, SUM(amount) AS receivedAmount, COUNT(*) AS paymentCount
  FROM transaction_payments
  WHERE receivedAtEpochMillis >= :startInclusive AND receivedAtEpochMillis < :endExclusive
  GROUP BY method ORDER BY method
 """)
 suspend fun paymentsReceived(startInclusive: Long, endExclusive: Long): List<DailyReceiptSummary>

 @Query("""
  SELECT entryType, status, SUM(amountRupiah) AS amount, COUNT(*) AS entryCount
  FROM finance_entries
  WHERE createdAtEpochMillis >= :startInclusive AND createdAtEpochMillis < :endExclusive
  GROUP BY entryType, status ORDER BY entryType, status
 """)
 suspend fun financeEntries(startInclusive: Long, endExclusive: Long): List<DailyExpenseSummary>
}
