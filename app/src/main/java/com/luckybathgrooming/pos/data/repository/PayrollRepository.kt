package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.EmployeeAdvanceEntity
import com.luckybathgrooming.pos.data.local.EmployeeAdvanceRepaymentEntity
import com.luckybathgrooming.pos.data.local.EmployeeEntity
import com.luckybathgrooming.pos.data.local.PayrollDao
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow

/** Admin-only employee and advance ledger. All writes and audit events are atomic in Room. */
class PayrollRepository(
    private val dao: PayrollDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean
) {
    fun observeEmployees(): Flow<List<EmployeeEntity>> = dao.observeEmployees()
    fun observeWageLedger(employeeId: Long) = dao.observeWageLedger(employeeId)
    fun observePayouts(employeeId: Long) = dao.observePayouts(employeeId)
    fun observeAdvances(employeeId: Long) = dao.observeAdvances(employeeId)
    fun observeAdvanceRepayments(employeeId: Long) = dao.observeAdvanceRepayments(employeeId)

    suspend fun outstandingAdvanceBalance(employeeId: Long): Long {
        require(employeeId > 0L) { "ID karyawan tidak valid." }
        return (dao.totalAdvances(employeeId) - dao.totalAdvanceRepayments(employeeId)).coerceAtLeast(0L)
    }

    suspend fun outstandingForAdvance(employeeId: Long, advanceId: Long): Long {
        require(employeeId > 0L && advanceId > 0L) { "ID karyawan/kasbon tidak valid." }
        val advance = dao.getAdvance(advanceId, employeeId) ?: return 0L
        return (advance.amountRupiah - dao.repaymentsForAdvance(advanceId)).coerceAtLeast(0L)
    }

    suspend fun createEmployee(actor: AuthenticatedUser, code: String, name: String, dailyWageRupiah: Long, now: Long): Long {
        requireAdmin(actor)
        require(code.trim().matches(Regex("[A-Za-z0-9_-]{2,24}"))) { "Kode karyawan 2-24 karakter dan hanya boleh berisi huruf, angka, - atau _." }
        require(name.isNotBlank() && name.trim().length <= 80) { "Nama karyawan wajib diisi (maksimal 80 karakter)." }
        require(dailyWageRupiah >= 0L && now >= 0L) { "Upah harian atau waktu tidak valid." }
        val id = dao.createEmployeeAuthorized(actor.userId,
            EmployeeEntity(employeeCode = code.trim().uppercase(), displayName = name.trim(),
                active = true, createdAtEpochMillis = now, updatedAtEpochMillis = now,
                dailyWageRupiah = dailyWageRupiah),
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = null, eventType = "PAYROLL_EMPLOYEE_CREATED",
                details = "employeeCode=${code.trim().uppercase()}; dailyWageRupiah=$dailyWageRupiah",
                occurredAtEpochMillis = now))
        require(id > 0L) { "Pembuatan data karyawan ditolak." }
        return id
    }

    suspend fun updateDailyWage(actor: AuthenticatedUser, employeeId: Long, amountRupiah: Long, now: Long) {
        requireAdmin(actor)
        require(employeeId > 0L && amountRupiah >= 0L && now >= 0L) { "Data upah tidak valid." }
        val saved = dao.setDailyWageAuthorized(actor.userId, employeeId, amountRupiah, now,
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = employeeId,
                eventType = "PAYROLL_DAILY_WAGE_CHANGED",
                details = "employeeId=$employeeId; dailyWageRupiah=$amountRupiah",
                occurredAtEpochMillis = now))
        require(saved) { "Perubahan upah ditolak atau karyawan tidak aktif." }
    }

    /** No configured maximum: the advance is limited only by valid positive Long storage. */
    suspend fun recordAdvance(actor: AuthenticatedUser, employeeId: Long, amountRupiah: Long, description: String, now: Long): Long {
        requireAdmin(actor)
        require(employeeId > 0L && amountRupiah > 0L && now >= 0L) { "Karyawan, nominal, atau waktu kasbon tidak valid." }
        require(description.length <= 300) { "Keterangan kasbon maksimal 300 karakter." }
        val id = dao.recordAdvanceAuthorized(actor.userId,
            EmployeeAdvanceEntity(employeeId = employeeId, amountRupiah = amountRupiah,
                description = description.trim(), createdAtEpochMillis = now,
                createdByUserId = actor.userId, approvedByUserId = actor.userId),
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = employeeId,
                eventType = "EMPLOYEE_ADVANCE_RECORDED",
                details = "employeeId=$employeeId; amountRupiah=$amountRupiah",
                occurredAtEpochMillis = now))
        require(id > 0L) { "Kasbon ditolak: pastikan akun Admin aktif dan karyawan aktif." }
        return id
    }

    /** Partial repayments are supported; payroll deductions are recorded as POTONGAN_UPAH. */
    suspend fun recordAdvanceRepayment(
        actor: AuthenticatedUser, advanceId: Long, employeeId: Long, amountRupiah: Long,
        paymentMethod: String, reference: String = "", availableWageRupiah: Long? = null, now: Long
    ) {
        requireAdmin(actor)
        require(advanceId > 0L && employeeId > 0L && amountRupiah > 0L && now >= 0L) { "Data cicilan kasbon tidak valid." }
        require(paymentMethod in setOf("TUNAI", "TRANSFER", "POTONGAN_UPAH")) { "Metode cicilan tidak valid." }
        require(reference.length <= 120) { "Referensi maksimal 120 karakter." }
        if (paymentMethod == "POTONGAN_UPAH") {
            require(availableWageRupiah != null && availableWageRupiah >= 0L && amountRupiah <= availableWageRupiah) {
                "Potongan kasbon tidak boleh melebihi upah kotor yang tersedia."
            }
        }
        val saved = dao.recordAdvanceRepaymentAuthorized(actor.userId,
            EmployeeAdvanceRepaymentEntity(advanceId = advanceId, employeeId = employeeId,
                amountRupiah = amountRupiah, paymentMethod = paymentMethod, reference = reference.trim(),
                paidAtEpochMillis = now, recordedByUserId = actor.userId),
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = advanceId,
                eventType = "EMPLOYEE_ADVANCE_REPAID",
                details = "employeeId=$employeeId; advanceId=$advanceId; amountRupiah=$amountRupiah; method=$paymentMethod",
                occurredAtEpochMillis = now))
        require(saved) { "Cicilan ditolak: nominal melebihi saldo kasbon, kasbon tidak ditemukan, atau akun/karyawan tidak aktif." }
    }

    private fun requireAdmin(actor: AuthenticatedUser) {
        require(isCurrentSession(actor) && actor.role == StaffRole.ADMIN) {
            "Hanya sesi Admin aktif yang dapat mengelola pengupahan dan kasbon."
        }
    }
}
