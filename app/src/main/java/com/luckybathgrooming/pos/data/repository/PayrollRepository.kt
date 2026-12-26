package com.luckybathgrooming.pos.data.repository
import com.luckybathgrooming.pos.data.local.*
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
/** Admin-only employee, wage, payout, and advance ledger; writes and audit events are atomic in Room. */
class PayrollRepository(private val dao: PayrollDao, private val isCurrentSession: (AuthenticatedUser) -> Boolean, private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }) {
 fun observeEmployees(): Flow<List<EmployeeEntity>> = dao.observeEmployees()
 fun observePeriodSummary(employeeId: Long, startInclusive: Long, endExclusive: Long): Flow<PayrollPeriodSummary> =
  dao.observePeriodSummary(employeeId, startInclusive, endExclusive)
 fun observeWageLedger(employeeId: Long) = dao.observeWageLedger(employeeId)
 fun observePayouts(employeeId: Long) = dao.observePayouts(employeeId)
 fun observeAdvances(employeeId: Long) = dao.observeAdvances(employeeId)
 fun observeAdvanceRepayments(employeeId: Long) = dao.observeAdvanceRepayments(employeeId)
 suspend fun wageBalance(employeeId: Long): Long { require(employeeId > 0L); return (dao.totalEarned(employeeId)-dao.totalPaid(employeeId)).coerceAtLeast(0L) }
 suspend fun outstandingAdvanceBalance(employeeId: Long): Long { require(employeeId > 0L); return (dao.totalAdvances(employeeId)-dao.totalAdvanceRepayments(employeeId)).coerceAtLeast(0L) }
 suspend fun outstandingForAdvance(employeeId: Long, advanceId: Long): Long {
  require(employeeId > 0L && advanceId > 0L); val a=dao.getAdvance(advanceId,employeeId) ?: return 0L
  return (a.amountRupiah-dao.repaymentsForAdvance(advanceId)).coerceAtLeast(0L)
 }
 suspend fun createEmployee(actor: AuthenticatedUser, code: String, name: String, dailyWageRupiah: Long, now: Long): Long {
  requireAdmin(actor); require(code.trim().matches(Regex("[A-Za-z0-9_-]{2,24}"))); require(name.isNotBlank() && name.trim().length<=80)
  require(dailyWageRupiah>=0L && now>=0L); val normalized=code.trim().uppercase()
  val id=dao.createEmployeeAuthorized(actor.userId,EmployeeEntity(employeeCode=normalized,displayName=name.trim(),active=true,
   createdAtEpochMillis=now,updatedAtEpochMillis=now,dailyWageRupiah=dailyWageRupiah),
   audit(actor,null,"PAYROLL_EMPLOYEE_CREATED","employeeCode=$normalized; dailyWageRupiah=$dailyWageRupiah",now))
  require(id>0L) { "Pembuatan data karyawan ditolak." }; runCatching { onLocalMutation("EMPLOYEE_CREATED", id) }; return id
 }
 suspend fun setEmployeeActive(actor: AuthenticatedUser, employeeId: Long, active: Boolean, now: Long) {
  requireAdmin(actor); require(employeeId>0L && now>=0L)
  require(dao.setEmployeeActiveAuthorized(actor.userId,employeeId,active,now,audit(actor,employeeId,
   if(active) "PAYROLL_EMPLOYEE_REACTIVATED" else "PAYROLL_EMPLOYEE_DEACTIVATED","employeeId=$employeeId; active=$active",now))) {
   "Perubahan status karyawan ditolak."
  }
  runCatching { onLocalMutation("EMPLOYEE_STATUS", employeeId) }
 }
 suspend fun updateDailyWage(actor: AuthenticatedUser, employeeId: Long, amountRupiah: Long, now: Long) {
  requireAdmin(actor); require(employeeId>0L && amountRupiah>=0L && now>=0L)
  require(dao.setDailyWageAuthorized(actor.userId,employeeId,amountRupiah,now,
   audit(actor,employeeId,"PAYROLL_DAILY_WAGE_CHANGED","employeeId=$employeeId; dailyWageRupiah=$amountRupiah",now))) {
   "Perubahan upah ditolak atau karyawan tidak aktif."
  }
  runCatching { onLocalMutation("DAILY_WAGE_CHANGED", employeeId) }
 }
 /** Records the configured fixed daily wage once per employee per local calendar day. */
 suspend fun recordDailyWage(actor: AuthenticatedUser, employeeId: Long, now: Long) {
  requireAdmin(actor); require(employeeId > 0L && now >= 0L)
  val employee = dao.getEmployee(employeeId) ?: throw IllegalArgumentException("Karyawan tidak ditemukan.")
  require(employee.active && employee.dailyWageRupiah > 0L) { "Karyawan tidak aktif atau upah harian belum diatur." }
  val calendar = Calendar.getInstance().apply { timeInMillis = now; set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0); set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0) }
  val start = calendar.timeInMillis
  calendar.add(Calendar.DAY_OF_MONTH,1)
  val end = calendar.timeInMillis
  val saved = dao.recordDailyWageAuthorized(actor.userId,
   WageLedgerEntity(employeeId=employeeId,sourceTransactionId=null,componentType="UPAH_HARIAN",
    amountRupiah=employee.dailyWageRupiah,description="Upah harian tetap • ${calendarLabel(start)}",
    occurredAtEpochMillis=now,recordedByUserId=actor.userId),start,end,
   audit(actor,employeeId,"PAYROLL_DAILY_WAGE_ACCRUED","employeeId=$employeeId; amountRupiah=${employee.dailyWageRupiah}; day=$start",now))
  require(saved) { "Upah harian hari ini sudah tercatat atau karyawan tidak aktif." }
  runCatching { onLocalMutation("DAILY_WAGE_ACCRUED", employeeId) }
 }
 private fun calendarLabel(epochMillis: Long): String =
  java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date(epochMillis))
 /** Explicit Admin allocation only: no worker or transaction split is invented. */
 suspend fun recordWageComponent(actor: AuthenticatedUser, employeeId: Long, sourceTransactionId: Long?,
  componentType: String, amountRupiah: Long, description: String, now: Long): Long {
  requireAdmin(actor); require(employeeId>0L && (sourceTransactionId==null || sourceTransactionId>0L) && amountRupiah>0L && now>=0L)
  require(componentType in setOf("HPP_GROOMING","HPP_PENITIPAN","ONGKOS_ANTAR_JEMPUT","PENYESUAIAN"))
  require(componentType == "PENYESUAIAN" || sourceTransactionId != null) {
   "Komponen HPP dan ongkos wajib ditautkan ke transaksi sumber."
  }
  require(description.length<=300)
  val id=dao.recordWageAuthorized(actor.userId,WageLedgerEntity(employeeId=employeeId,sourceTransactionId=sourceTransactionId,
   componentType=componentType,amountRupiah=amountRupiah,description=description.trim(),occurredAtEpochMillis=now,recordedByUserId=actor.userId),
   audit(actor,employeeId,"PAYROLL_WAGE_COMPONENT_RECORDED","employeeId=$employeeId; sourceTransactionId=$sourceTransactionId; component=$componentType; amount=$amountRupiah",now))
  require(id>0L) { "Pencatatan komponen upah ditolak." }; runCatching { onLocalMutation("WAGE_COMPONENT", id) }; return id
 }
 /** Partial withdrawals are supported; payout cannot exceed the available wage balance. */
 suspend fun recordPayout(actor: AuthenticatedUser, employeeId: Long, amountRupiah: Long, paymentMethod: String, reference: String="", now: Long) {
  requireAdmin(actor); require(employeeId>0L && amountRupiah>0L && now>=0L)
  require(paymentMethod in setOf("TUNAI","TRANSFER","QRIS")); require(reference.length<=120)
  require(dao.recordPayoutAuthorized(actor.userId,WagePayoutEntity(employeeId=employeeId,amountRupiah=amountRupiah,
   paymentMethod=paymentMethod,reference=reference.trim(),paidAtEpochMillis=now,recordedByUserId=actor.userId),
   audit(actor,employeeId,"PAYROLL_PAYOUT_RECORDED","employeeId=$employeeId; amountRupiah=$amountRupiah; method=$paymentMethod",now))) {
   "Pembayaran ditolak: nominal melebihi saldo upah tersedia atau akun/karyawan tidak aktif."
  }
  runCatching { onLocalMutation("WAGE_PAYOUT", employeeId) }
 }
 /** No configured maximum: advances are limited only by positive Long storage. */
 suspend fun recordAdvance(actor: AuthenticatedUser, employeeId: Long, amountRupiah: Long, description: String, now: Long): Long {
  requireAdmin(actor); require(employeeId>0L && amountRupiah>0L && now>=0L); require(description.length<=300)
  val id=dao.recordAdvanceAuthorized(actor.userId,EmployeeAdvanceEntity(employeeId=employeeId,amountRupiah=amountRupiah,
   description=description.trim(),createdAtEpochMillis=now,createdByUserId=actor.userId,approvedByUserId=actor.userId),
   audit(actor,employeeId,"EMPLOYEE_ADVANCE_RECORDED","employeeId=$employeeId; amountRupiah=$amountRupiah",now))
  require(id>0L) { "Kasbon ditolak: pastikan akun Admin aktif dan karyawan aktif." }; runCatching { onLocalMutation("EMPLOYEE_ADVANCE", id) }; return id
 }
 suspend fun recordAdvanceRepayment(actor: AuthenticatedUser, advanceId: Long, employeeId: Long, amountRupiah: Long,
  paymentMethod: String, reference: String="", availableWageRupiah: Long?=null, now: Long) {
  requireAdmin(actor); require(advanceId>0L && employeeId>0L && amountRupiah>0L && now>=0L)
  require(paymentMethod in setOf("TUNAI","TRANSFER","POTONGAN_UPAH")); require(reference.length<=120)
  if(paymentMethod=="POTONGAN_UPAH") require(availableWageRupiah!=null && availableWageRupiah>=0L && amountRupiah<=availableWageRupiah) {
   "Potongan kasbon tidak boleh melebihi upah kotor yang tersedia."
  }
  require(dao.recordAdvanceRepaymentAuthorized(actor.userId,EmployeeAdvanceRepaymentEntity(advanceId=advanceId,employeeId=employeeId,
   amountRupiah=amountRupiah,paymentMethod=paymentMethod,reference=reference.trim(),paidAtEpochMillis=now,recordedByUserId=actor.userId),
   audit(actor,advanceId,"EMPLOYEE_ADVANCE_REPAID","employeeId=$employeeId; advanceId=$advanceId; amountRupiah=$amountRupiah; method=$paymentMethod",now))) {
   "Cicilan ditolak: nominal melebihi saldo kasbon, kasbon tidak ditemukan, atau akun/karyawan tidak aktif."
  }
  runCatching { onLocalMutation("ADVANCE_REPAYMENT", advanceId) }
 }
 private fun requireAdmin(actor: AuthenticatedUser) {
  require(isCurrentSession(actor) && actor.role in setOf(StaffRole.ADMIN,StaffRole.CREATOR)) {
   "Hanya sesi Admin/Creator aktif yang dapat mengelola pengupahan dan kasbon."
  }
 }
 private fun audit(actor: AuthenticatedUser, subjectId: Long?, type: String, details: String, now: Long) =
  AuditEventEntity(actorUserId=actor.userId,subjectUserId=subjectId,eventType=type,details=details.take(240),occurredAtEpochMillis=now)
}