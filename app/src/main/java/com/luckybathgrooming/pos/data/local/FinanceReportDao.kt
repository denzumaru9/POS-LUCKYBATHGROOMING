package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Query

data class DailyReceiptSummary(val method: String, val receivedAmount: Long, val paymentCount: Int)
data class DailyRefundSummary(val method: String, val refundedAmount: Long, val refundCount: Int)
data class DailyExpenseSummary(val entryType: String, val status: String, val amount: Long, val entryCount: Int)
data class DailyBillingSummary(val billedAmount: Long, val transactionCount: Int, val outstandingAmount: Long)


data class ProfitLossSummary(
 val groomingRevenue: Long,
 val boardingRevenue: Long,
 val otherRevenue: Long,
 val groomingHpp: Long,
 val boardingHpp: Long,
 val inventoryHppSnapshot: Long,
 val refundAmount: Long,
 val postedOperatingExpense: Long,
 val wageAccrual: Long,
 val manualHppPayroll: Long,
 val transactionCount: Int
) {
 val totalRevenue: Long get() = groomingRevenue + boardingRevenue + otherRevenue
 val totalHpp: Long get() = groomingHpp + boardingHpp + inventoryHppSnapshot
 val measuredOperatingResult: Long get() = totalRevenue - refundAmount - totalHpp - postedOperatingExpense - wageAccrual
}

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
  SELECT COALESCE(SUM(amountRupiah), 0)
  FROM wage_payouts
  WHERE paidAtEpochMillis >= :startInclusive AND paidAtEpochMillis < :endExclusive
    AND paymentMethod != 'POTONGAN_KASBON'
 """)
 suspend fun wagePayoutsPaid(startInclusive: Long, endExclusive: Long): Long

 @Query("""
  SELECT COALESCE(SUM(amountRupiah), 0)
  FROM employee_advances
  WHERE createdAtEpochMillis >= :startInclusive AND createdAtEpochMillis < :endExclusive
 """)
 suspend fun advancesIssued(startInclusive: Long, endExclusive: Long): Long

 @Query("""
  SELECT COALESCE(SUM(amountRupiah), 0)
  FROM employee_advance_repayments
  WHERE paidAtEpochMillis >= :startInclusive AND paidAtEpochMillis < :endExclusive
    AND paymentMethod IN ('TUNAI', 'TRANSFER')
 """)
 suspend fun advanceRepaymentsReceived(startInclusive: Long, endExclusive: Long): Long

 @Query("""
  SELECT method, SUM(amountRupiah) AS refundedAmount, COUNT(*) AS refundCount
  FROM transaction_refunds
  WHERE occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive
  GROUP BY method ORDER BY method
 """)
 suspend fun refundsIssued(startInclusive: Long, endExclusive: Long): List<DailyRefundSummary>

 @Query("""
  SELECT COALESCE(SUM(t.totalAmount), 0) AS billedAmount,
         COUNT(t.transactionId) AS transactionCount,
         COALESCE(SUM(t.totalAmount - COALESCE(p.paidAmount, 0) + COALESCE(r.refundAmount, 0)), 0) AS outstandingAmount
  FROM pos_transactions t
  LEFT JOIN (
    SELECT transactionId, SUM(amount) AS paidAmount
    FROM transaction_payments GROUP BY transactionId
  ) p ON p.transactionId = t.transactionId
  LEFT JOIN (
    SELECT transactionId, SUM(amountRupiah) AS refundAmount
    FROM transaction_refunds GROUP BY transactionId
  ) r ON r.transactionId = t.transactionId
  WHERE t.createdAtEpochMillis >= :startInclusive
    AND t.createdAtEpochMillis < :endExclusive
    AND t.status != 'CANCELLED'
 """)
 suspend fun billingSummary(startInclusive: Long, endExclusive: Long): DailyBillingSummary

 @Query("""
  SELECT entryType, status, SUM(amountRupiah) AS amount, COUNT(*) AS entryCount
  FROM finance_entries
  WHERE createdAtEpochMillis >= :startInclusive AND createdAtEpochMillis < :endExclusive
  GROUP BY entryType, status ORDER BY entryType, status
 """)
 suspend fun financeEntries(startInclusive: Long, endExclusive: Long): List<DailyExpenseSummary>
 @Query("""
  SELECT
   COALESCE(SUM(CASE WHEN l.category = 'Grooming' THEN l.lineTotalSnapshot ELSE 0 END), 0) AS groomingRevenue,
   COALESCE(SUM(CASE WHEN l.category = 'Penitipan' THEN l.lineTotalSnapshot ELSE 0 END), 0) AS boardingRevenue,
   COALESCE(SUM(CASE WHEN l.category = 'Lainnya' THEN l.lineTotalSnapshot ELSE 0 END), 0) AS otherRevenue,
   COALESCE(SUM(CASE WHEN l.category = 'Grooming' AND l.hppEligibleSnapshot = 1
      THEN (l.hppAmountNumeratorSnapshot + 99) / 100 ELSE 0 END), 0) AS groomingHpp,
   COALESCE(SUM(CASE WHEN l.category = 'Penitipan' AND l.hppEligibleSnapshot = 1
      THEN (l.hppAmountNumeratorSnapshot + 99) / 100 ELSE 0 END), 0) AS boardingHpp,
   COALESCE(SUM(CASE WHEN l.inventoryProductId IS NOT NULL
      THEN l.quantity * l.inventoryUnitCostSnapshotRupiah ELSE 0 END), 0) AS inventoryHppSnapshot,
   (SELECT COALESCE(SUM(r.amountRupiah), 0) FROM transaction_refunds r
      INNER JOIN pos_transactions rt ON rt.transactionId = r.transactionId
      WHERE rt.status != 'CANCELLED'
        AND r.occurredAtEpochMillis >= :startInclusive AND r.occurredAtEpochMillis < :endExclusive) AS refundAmount,
   COUNT(DISTINCT t.transactionId) AS transactionCount,
   (SELECT COALESCE(SUM(e.amountRupiah), 0) FROM finance_entries e
      WHERE e.entryType IN ('EXPENSE', 'STOCK_WRITEOFF') AND e.status = 'POSTED' AND e.category != 'PEMBELIAN_PERSEDIAAN'
        AND e.createdAtEpochMillis >= :startInclusive AND e.createdAtEpochMillis < :endExclusive) AS postedOperatingExpense,
   (SELECT COALESCE(SUM(w.amountRupiah), 0) FROM wage_ledger w
      WHERE w.componentType IN ('UPAH_HARIAN', 'ONGKOS_ANTAR_JEMPUT', 'PENYESUAIAN')
        AND w.occurredAtEpochMillis >= :startInclusive AND w.occurredAtEpochMillis < :endExclusive) AS wageAccrual,
   (SELECT COALESCE(SUM(w.amountRupiah), 0) FROM wage_ledger w
      WHERE w.componentType IN ('HPP_GROOMING', 'HPP_PENITIPAN')
        AND w.occurredAtEpochMillis >= :startInclusive AND w.occurredAtEpochMillis < :endExclusive) AS manualHppPayroll
  FROM pos_transactions t
  INNER JOIN transaction_lines l ON l.transactionId = t.transactionId
  WHERE t.createdAtEpochMillis >= :startInclusive AND t.createdAtEpochMillis < :endExclusive
    AND t.status != 'CANCELLED'
 """)
 suspend fun revenueAndHpp(startInclusive: Long, endExclusive: Long): ProfitLossSummary

 @Query("""
  SELECT COALESCE(SUM(amountRupiah), 0)
  FROM finance_entries
  WHERE entryType IN ('EXPENSE', 'STOCK_WRITEOFF') AND status = 'POSTED' AND category != 'PEMBELIAN_PERSEDIAAN'
    AND createdAtEpochMillis >= :startInclusive AND createdAtEpochMillis < :endExclusive
 """)
 suspend fun postedOperatingExpense(startInclusive: Long, endExclusive: Long): Long

}
