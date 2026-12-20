package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Query

data class DailyReceiptSummary(val method: String, val receivedAmount: Long, val paymentCount: Int)
data class DailyExpenseSummary(val entryType: String, val status: String, val amount: Long, val entryCount: Int)
data class DailyBillingSummary(val billedAmount: Long, val transactionCount: Int, val outstandingAmount: Long)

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
  SELECT COALESCE(SUM(t.totalAmount), 0) AS billedAmount,
         COUNT(t.transactionId) AS transactionCount,
         COALESCE(SUM(t.totalAmount - COALESCE(p.paidAmount, 0)), 0) AS outstandingAmount
  FROM pos_transactions t
  LEFT JOIN (
    SELECT transactionId, SUM(amount) AS paidAmount
    FROM transaction_payments GROUP BY transactionId
  ) p ON p.transactionId = t.transactionId
  WHERE t.createdAtEpochMillis >= :startInclusive
    AND t.createdAtEpochMillis < :endExclusive
 """)
 suspend fun billingSummary(startInclusive: Long, endExclusive: Long): DailyBillingSummary

 @Query("""
  SELECT entryType, status, SUM(amountRupiah) AS amount, COUNT(*) AS entryCount
  FROM finance_entries
  WHERE createdAtEpochMillis >= :startInclusive AND createdAtEpochMillis < :endExclusive
  GROUP BY entryType, status ORDER BY entryType, status
 """)
 suspend fun financeEntries(startInclusive: Long, endExclusive: Long): List<DailyExpenseSummary>
}
