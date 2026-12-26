package com.luckybathgrooming.pos.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
data class PayrollPeriodSummary(
 val dailyWage: Long,
 val groomingHpp: Long,
 val boardingHpp: Long,
 val transport: Long,
 val adjustments: Long,
 val paid: Long
) {
 val grossEarned: Long get() = dailyWage + groomingHpp + boardingHpp + transport + adjustments
 val remaining: Long get() = (grossEarned - paid).coerceAtLeast(0L)
}

@Dao
interface PayrollDao {
 @Query("SELECT * FROM employees ORDER BY active DESC, displayName") fun observeEmployees(): Flow<List<EmployeeEntity>>
 @Query("SELECT * FROM employees WHERE employeeId = :employeeId LIMIT 1") suspend fun getEmployee(employeeId: Long): EmployeeEntity?
 @Query("SELECT * FROM wage_ledger WHERE employeeId = :employeeId ORDER BY occurredAtEpochMillis DESC, wageEntryId DESC") fun observeWageLedger(employeeId: Long): Flow<List<WageLedgerEntity>>
 @Query("SELECT * FROM wage_payouts WHERE employeeId = :employeeId ORDER BY paidAtEpochMillis DESC, payoutId DESC") fun observePayouts(employeeId: Long): Flow<List<WagePayoutEntity>>
 @Query("SELECT * FROM employee_advances WHERE employeeId = :employeeId ORDER BY createdAtEpochMillis DESC, advanceId DESC") fun observeAdvances(employeeId: Long): Flow<List<EmployeeAdvanceEntity>>
 @Query("SELECT * FROM employee_advance_repayments WHERE employeeId = :employeeId ORDER BY paidAtEpochMillis DESC, repaymentId DESC") fun observeAdvanceRepayments(employeeId: Long): Flow<List<EmployeeAdvanceRepaymentEntity>>
 @Query("""
  SELECT
   COALESCE((SELECT SUM(amountRupiah) FROM wage_ledger WHERE employeeId = :employeeId AND componentType = 'UPAH_HARIAN' AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive), 0) AS dailyWage,
   COALESCE((SELECT SUM(amountRupiah) FROM wage_ledger WHERE employeeId = :employeeId AND componentType = 'HPP_GROOMING' AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive), 0) AS groomingHpp,
   COALESCE((SELECT SUM(amountRupiah) FROM wage_ledger WHERE employeeId = :employeeId AND componentType = 'HPP_PENITIPAN' AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive), 0) AS boardingHpp,
   COALESCE((SELECT SUM(amountRupiah) FROM wage_ledger WHERE employeeId = :employeeId AND componentType = 'ONGKOS_ANTAR_JEMPUT' AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive), 0) AS transport,
   COALESCE((SELECT SUM(amountRupiah) FROM wage_ledger WHERE employeeId = :employeeId AND componentType = 'PENYESUAIAN' AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive), 0) AS adjustments,
   COALESCE((SELECT SUM(amountRupiah) FROM wage_payouts WHERE employeeId = :employeeId AND paidAtEpochMillis >= :startInclusive AND paidAtEpochMillis < :endExclusive), 0) AS paid
 """)
 fun observePeriodSummary(employeeId: Long, startInclusive: Long, endExclusive: Long): Flow<PayrollPeriodSummary>

 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertEmployee(employee: EmployeeEntity): Long
 @Query("UPDATE employees SET dailyWageRupiah = :amount, updatedAtEpochMillis = :now WHERE employeeId = :employeeId AND active = 1") suspend fun updateDailyWage(employeeId: Long, amount: Long, now: Long): Int
 @Query("UPDATE employees SET active = :active, updatedAtEpochMillis = :now WHERE employeeId = :employeeId") suspend fun updateEmployeeActive(employeeId: Long, active: Boolean, now: Long): Int
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAdvance(advance: EmployeeAdvanceEntity): Long
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertRepayment(repayment: EmployeeAdvanceRepaymentEntity): Long
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertWage(entry: WageLedgerEntity): Long
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertPayout(payout: WagePayoutEntity): Long
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAudit(event: AuditEventEntity): Long
 @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :actorId AND active = 1 AND role IN ('ADMIN', 'CREATOR')") suspend fun activeAdminCount(actorId: Long): Int
 @Query("SELECT COUNT(*) FROM employees WHERE employeeId = :employeeId AND active = 1") suspend fun activeEmployeeCount(employeeId: Long): Int
 @Query("SELECT COUNT(*) FROM pos_transactions WHERE transactionId = :transactionId AND status != 'CANCELLED'") suspend fun activeSourceTransactionCount(transactionId: Long): Int
 @Query("""SELECT COALESCE(SUM(CASE WHEN hppEligibleSnapshot = 1 THEN (hppAmountNumeratorSnapshot + 99) / 100 ELSE 0 END), 0)
  FROM transaction_lines WHERE transactionId = :transactionId AND category = 'Grooming'""")
 suspend fun sourceGroomingHpp(transactionId: Long): Long
 @Query("""SELECT COALESCE(SUM(CASE WHEN hppEligibleSnapshot = 1 THEN (hppAmountNumeratorSnapshot + 99) / 100 ELSE 0 END), 0)
  FROM transaction_lines WHERE transactionId = :transactionId AND category = 'Penitipan'""")
 suspend fun sourceBoardingHpp(transactionId: Long): Long
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM wage_ledger WHERE sourceTransactionId = :transactionId AND componentType = :componentType")
 suspend fun allocatedSourceComponent(transactionId: Long, componentType: String): Long
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM employee_advances WHERE employeeId = :employeeId") suspend fun totalAdvances(employeeId: Long): Long
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM employee_advance_repayments WHERE employeeId = :employeeId") suspend fun totalAdvanceRepayments(employeeId: Long): Long
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM employee_advance_repayments WHERE advanceId = :advanceId") suspend fun repaymentsForAdvance(advanceId: Long): Long
 @Query("SELECT * FROM employee_advances WHERE advanceId = :advanceId AND employeeId = :employeeId LIMIT 1") suspend fun getAdvance(advanceId: Long, employeeId: Long): EmployeeAdvanceEntity?
 @Query("SELECT COUNT(*) FROM wage_ledger WHERE employeeId = :employeeId AND componentType = 'UPAH_HARIAN' AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive") suspend fun dailyWageEntryCount(employeeId: Long, startInclusive: Long, endExclusive: Long): Int
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM wage_ledger WHERE employeeId = :employeeId") suspend fun totalEarned(employeeId: Long): Long
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM wage_payouts WHERE employeeId = :employeeId") suspend fun totalPaid(employeeId: Long): Long

 @Transaction suspend fun createEmployeeAuthorized(actorId: Long, employee: EmployeeEntity, audit: AuditEventEntity): Long {
  if (activeAdminCount(actorId) != 1 || employee.employeeCode.isBlank() || employee.displayName.isBlank() || employee.dailyWageRupiah < 0L) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "PAYROLL_EMPLOYEE_CREATE_DENIED")); return -1L
  }
  val id = insertEmployee(employee); insertAudit(audit.copy(actorUserId = actorId, subjectUserId = id)); return id
 }
 @Transaction suspend fun setEmployeeActiveAuthorized(actorId: Long, employeeId: Long, active: Boolean, now: Long, audit: AuditEventEntity): Boolean {
  if (activeAdminCount(actorId) != 1 || employeeId <= 0L || updateEmployeeActive(employeeId, active, now) != 1) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "PAYROLL_EMPLOYEE_STATUS_CHANGE_DENIED")); return false
  }
  insertAudit(audit.copy(actorUserId = actorId, subjectUserId = employeeId)); return true
 }
 @Transaction suspend fun setDailyWageAuthorized(actorId: Long, employeeId: Long, amount: Long, now: Long, audit: AuditEventEntity): Boolean {
  if (activeAdminCount(actorId) != 1 || amount < 0L || updateDailyWage(employeeId, amount, now) != 1) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "PAYROLL_WAGE_RATE_CHANGE_DENIED")); return false
  }
  insertAudit(audit.copy(actorUserId = actorId, subjectUserId = employeeId)); return true
 }
 @Transaction suspend fun recordDailyWageAuthorized(actorId: Long, entry: WageLedgerEntity, startInclusive: Long, endExclusive: Long, audit: AuditEventEntity): Boolean {
  if (activeAdminCount(actorId) != 1 || activeEmployeeCount(entry.employeeId) != 1 ||
   entry.componentType != "UPAH_HARIAN" || entry.amountRupiah <= 0L || entry.recordedByUserId != actorId ||
   dailyWageEntryCount(entry.employeeId, startInclusive, endExclusive) != 0) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "PAYROLL_DAILY_WAGE_ENTRY_DENIED")); return false
  }
  insertWage(entry); insertAudit(audit.copy(actorUserId = actorId, subjectUserId = entry.employeeId)); return true
 }
 @Transaction suspend fun recordWageAuthorized(actorId: Long, entry: WageLedgerEntity, audit: AuditEventEntity): Long {
  val allowedComponents = setOf("HPP_GROOMING","HPP_PENITIPAN","ONGKOS_ANTAR_JEMPUT","PENYESUAIAN")
  val sourceRequired = entry.componentType in setOf("HPP_GROOMING","HPP_PENITIPAN","ONGKOS_ANTAR_JEMPUT")
  val sourceId = entry.sourceTransactionId
  val sourceExists = when {
   sourceRequired && sourceId == null -> false
   sourceId == null -> true
   else -> activeSourceTransactionCount(sourceId) == 1
  }
  val sourceAllocationValid = when (entry.componentType) {
   "HPP_GROOMING" -> sourceId != null && run {
    val sourceAmount = sourceGroomingHpp(sourceId)
    Math.addExact(allocatedSourceComponent(sourceId, entry.componentType), entry.amountRupiah) <= sourceAmount
   }
   "HPP_PENITIPAN" -> sourceId != null && run {
    val sourceAmount = sourceBoardingHpp(sourceId)
    Math.addExact(allocatedSourceComponent(sourceId, entry.componentType), entry.amountRupiah) <= sourceAmount
   }
   else -> true
  }
  if (activeAdminCount(actorId) != 1 || activeEmployeeCount(entry.employeeId) != 1 || entry.amountRupiah <= 0L ||
   entry.recordedByUserId != actorId || entry.componentType !in allowedComponents || !sourceExists || !sourceAllocationValid) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "PAYROLL_WAGE_ENTRY_DENIED",
    details = "employeeId=${entry.employeeId}; sourceTransactionId=${entry.sourceTransactionId}; component=${entry.componentType}".take(240)))
   return -1L
  }
  val id = insertWage(entry); insertAudit(audit.copy(actorUserId = actorId, subjectUserId = id)); return id
 }
 @Transaction suspend fun recordPayoutAuthorized(actorId: Long, payout: WagePayoutEntity, audit: AuditEventEntity): Boolean {
  val available = (totalEarned(payout.employeeId) - totalPaid(payout.employeeId)).coerceAtLeast(0L)
  if (activeAdminCount(actorId) != 1 || activeEmployeeCount(payout.employeeId) != 1 || payout.amountRupiah <= 0L ||
   payout.amountRupiah > available || payout.recordedByUserId != actorId || payout.paymentMethod !in setOf("TUNAI","TRANSFER","QRIS")) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "PAYROLL_PAYOUT_DENIED")); return false
  }
  insertPayout(payout); insertAudit(audit.copy(actorUserId = actorId, subjectUserId = payout.employeeId)); return true
 }
 @Transaction suspend fun recordAdvanceAuthorized(actorId: Long, advance: EmployeeAdvanceEntity, audit: AuditEventEntity): Long {
  if (activeAdminCount(actorId) != 1 || activeEmployeeCount(advance.employeeId) != 1 || advance.amountRupiah <= 0L ||
   advance.approvedByUserId != actorId || advance.createdByUserId != actorId) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "EMPLOYEE_ADVANCE_DENIED")); return -1L
  }
  val id = insertAdvance(advance); insertAudit(audit.copy(actorUserId = actorId, subjectUserId = id)); return id
 }
 @Transaction suspend fun recordAdvanceRepaymentAuthorized(actorId: Long, repayment: EmployeeAdvanceRepaymentEntity, audit: AuditEventEntity): Boolean {
  val advance = getAdvance(repayment.advanceId, repayment.employeeId)
  val outstanding = if (advance == null) 0L else advance.amountRupiah - repaymentsForAdvance(repayment.advanceId)
  val wageAvailable = (totalEarned(repayment.employeeId) - totalPaid(repayment.employeeId)).coerceAtLeast(0L)
  if (activeAdminCount(actorId) != 1 || activeEmployeeCount(repayment.employeeId) != 1 || advance == null ||
   repayment.amountRupiah <= 0L || repayment.amountRupiah > outstanding || repayment.recordedByUserId != actorId ||
   repayment.paymentMethod !in setOf("TUNAI","TRANSFER","POTONGAN_UPAH") ||
   (repayment.paymentMethod == "POTONGAN_UPAH" && repayment.amountRupiah > wageAvailable)) {
   insertAudit(audit.copy(actorUserId = actorId, eventType = "EMPLOYEE_ADVANCE_REPAYMENT_DENIED")); return false
  }
  insertRepayment(repayment)
  if (repayment.paymentMethod == "POTONGAN_UPAH") {
   insertPayout(WagePayoutEntity(employeeId=repayment.employeeId,amountRupiah=repayment.amountRupiah,
    paymentMethod="POTONGAN_KASBON",reference="Pelunasan kasbon #${repayment.advanceId}",
    paidAtEpochMillis=repayment.paidAtEpochMillis,recordedByUserId=actorId))
  }
  insertAudit(audit.copy(actorUserId = actorId, subjectUserId = repayment.advanceId)); return true
 }
}