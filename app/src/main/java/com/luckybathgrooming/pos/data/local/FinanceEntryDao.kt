package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceEntryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: FinanceEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAudit(event: AuditEventEntity): Long

    @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :userId AND active = 1 AND role = :role")
    suspend fun activeActorCount(userId: Long, role: String): Int

    @Query("SELECT * FROM finance_entries WHERE entryId = :entryId LIMIT 1")
    suspend fun getById(entryId: Long): FinanceEntryEntity?

    @Query("SELECT * FROM finance_entries ORDER BY createdAtEpochMillis DESC, entryId DESC")
    fun observeAll(): Flow<List<FinanceEntryEntity>>

    @Query("SELECT * FROM finance_entries WHERE createdByUserId = :actorId ORDER BY createdAtEpochMillis DESC, entryId DESC")
    fun observeByCreator(actorId: Long): Flow<List<FinanceEntryEntity>>

    @Query("UPDATE finance_entries SET status = 'POSTED', approvedByUserId = :approverId, approvedAtEpochMillis = :approvedAt WHERE entryId = :entryId AND status = 'PENDING'")
    suspend fun markPosted(entryId: Long, approverId: Long, approvedAt: Long): Int

    @Transaction
    suspend fun insertAuthorized(
        entry: FinanceEntryEntity,
        audit: AuditEventEntity,
        actorRole: String
    ): Long {
        require(actorRole in setOf("CREATOR", "ADMIN", "KASIR")) { "Role tidak diizinkan mencatat keuangan." }
        require(activeActorCount(entry.createdByUserId, actorRole) == 1) { "Akun tidak aktif atau role tidak valid." }
        require(audit.actorUserId == entry.createdByUserId) { "Aktor audit tidak sesuai." }
        require(entry.amountRupiah > 0L) { "Nominal harus lebih dari nol." }
        require(entry.entryType in setOf("EXPENSE", "CAPITAL_IN", "CAPITAL_OUT", "STOCK_WRITEOFF")) { "Jenis catatan keuangan tidak valid." }
        require(entry.paymentMethod in setOf("TUNAI", "TRANSFER", "QRIS", "HASIL_TRANSAKSI")) { "Metode pembayaran tidak valid." }
        require(entry.status == if (actorRole == "KASIR") "PENDING" else "POSTED") {
            "Status catatan tidak sesuai dengan kewenangan petugas."
        }
        require(entry.entryType == "EXPENSE" || actorRole in setOf("ADMIN", "CREATOR")) {
            "Kasir hanya dapat mengajukan pengeluaran."
        }
        val id = insert(entry)
        insertAudit(audit.copy(subjectUserId = id))
        return id
    }

    @Query("UPDATE finance_entries SET status = 'REJECTED', approvedByUserId = :approverId, approvedAtEpochMillis = :rejectedAt WHERE entryId = :entryId AND status = 'PENDING'")
    suspend fun markRejected(entryId: Long, approverId: Long, rejectedAt: Long): Int

    @Transaction
    suspend fun rejectExpense(
        entryId: Long,
        approverId: Long,
        approverRole: String,
        rejectedAt: Long,
        reason: String,
        audit: AuditEventEntity
    ): Boolean {
        require(approverRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat menolak pengeluaran." }
        require(activeActorCount(approverId, approverRole) == 1) { "Akun penyetuju tidak aktif atau role tidak valid." }
        require(reason.isNotBlank() && reason.trim().length <= 300) { "Alasan penolakan wajib diisi (maksimal 300 karakter)." }
        val pending = getById(entryId) ?: throw IllegalArgumentException("Pengajuan tidak ditemukan.")
        require(pending.status == "PENDING" && pending.entryType == "EXPENSE") { "Pengajuan bukan pengeluaran yang menunggu persetujuan." }
        require(pending.createdByUserId != approverId) { "Pengaju tidak boleh menolak pengajuannya sendiri." }
        require(audit.actorUserId == approverId) { "Aktor audit tidak sesuai." }
        val changed = markRejected(entryId, approverId, rejectedAt)
        if (changed != 1) return false
        insertAudit(audit.copy(subjectUserId = entryId, details = "reason=${reason.trim()}"))
        return true
    }

    @Transaction
    suspend fun approveExpense(
        entryId: Long,
        approverId: Long,
        approverRole: String,
        approvedAt: Long,
        audit: AuditEventEntity
    ): Boolean {
        require(approverRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat menyetujui pengeluaran." }
        require(activeActorCount(approverId, approverRole) == 1) { "Akun penyetuju tidak aktif atau role tidak valid." }
        val pending = getById(entryId) ?: throw IllegalArgumentException("Pengajuan tidak ditemukan.")
        require(pending.status == "PENDING" && pending.entryType == "EXPENSE") { "Pengajuan bukan pengeluaran yang menunggu persetujuan." }
        require(pending.createdByUserId != approverId) { "Pengaju tidak boleh menyetujui pengajuannya sendiri." }
        require(audit.actorUserId == approverId) { "Aktor audit tidak sesuai." }
        val changed = markPosted(entryId, approverId, approvedAt)
        if (changed != 1) return false
        insertAudit(audit.copy(subjectUserId = entryId))
        return true
    }
}
