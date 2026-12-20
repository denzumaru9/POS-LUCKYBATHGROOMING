package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.FinanceEntryDao
import com.luckybathgrooming.pos.data.local.FinanceEntryEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow

/** First offline finance ledger foundation. POS receipts are deliberately not duplicated here. */
class FinanceEntryRepository(
    private val dao: FinanceEntryDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean,
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }
) {
    fun observeEntries(actor: AuthenticatedUser): Flow<List<FinanceEntryEntity>> {
        require(isCurrentSession(actor)) { "Sesi petugas tidak valid." }
        require(actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR, StaffRole.KASIR)) { "Role tidak diizinkan." }
        return if (actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) dao.observeAll()
        else dao.observeByCreator(actor.userId)
    }

    suspend fun recordExpense(
        actor: AuthenticatedUser,
        category: String,
        amountRupiah: Long,
        paymentMethod: String,
        description: String,
        sourceReference: String = "",
        nowEpochMillis: Long
    ): Long = record(actor, "EXPENSE", category, amountRupiah, paymentMethod, description, sourceReference, nowEpochMillis)

    suspend fun recordCapital(
        actor: AuthenticatedUser,
        entryType: String,
        category: String,
        amountRupiah: Long,
        paymentMethod: String,
        description: String,
        sourceReference: String = "",
        nowEpochMillis: Long
    ): Long {
        require(entryType in setOf("CAPITAL_IN", "CAPITAL_OUT")) { "Jenis modal tidak valid." }
        require(actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) { "Hanya Admin/Creator yang dapat mencatat modal." }
        return record(actor, entryType, category, amountRupiah, paymentMethod, description, sourceReference, nowEpochMillis)
    }

    suspend fun approveExpense(actor: AuthenticatedUser, entryId: Long, nowEpochMillis: Long) {
        requireManager(actor)
        require(entryId > 0L && nowEpochMillis >= 0L) { "ID atau waktu tidak valid." }
        val approved = dao.approveExpense(
            entryId, actor.userId, actor.role.name, nowEpochMillis,
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = entryId,
                eventType = "FINANCE_EXPENSE_APPROVED", details = "expense approved",
                occurredAtEpochMillis = nowEpochMillis)
        )
        require(approved) { "Pengajuan pengeluaran tidak berhasil disetujui." }
        runCatching { onLocalMutation("FINANCE_APPROVED", entryId) }
    }

    suspend fun rejectExpense(actor: AuthenticatedUser, entryId: Long, reason: String, nowEpochMillis: Long) {
        requireManager(actor)
        require(entryId > 0L && nowEpochMillis >= 0L) { "ID atau waktu tidak valid." }
        require(reason.isNotBlank() && reason.trim().length <= 300) { "Alasan penolakan wajib diisi (maksimal 300 karakter)." }
        val rejected = dao.rejectExpense(
            entryId, actor.userId, actor.role.name, nowEpochMillis, reason.trim(),
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = entryId,
                eventType = "FINANCE_EXPENSE_REJECTED", details = "expense rejected",
                occurredAtEpochMillis = nowEpochMillis)
        )
        require(rejected) { "Pengajuan pengeluaran tidak berhasil ditolak." }
        runCatching { onLocalMutation("FINANCE_REJECTED", entryId) }
    }

    private suspend fun record(
        actor: AuthenticatedUser, type: String, category: String, amount: Long,
        method: String, description: String, source: String, now: Long
    ): Long {
        require(isCurrentSession(actor)) { "Sesi petugas tidak valid." }
        require(actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR, StaffRole.KASIR)) { "Role tidak diizinkan." }
        require(category.isNotBlank() && category.trim().length <= 80) { "Kategori wajib diisi (maksimal 80 karakter)." }
        require(amount > 0L && now >= 0L) { "Nominal atau waktu tidak valid." }
        require(method in setOf("TUNAI", "TRANSFER", "QRIS")) { "Metode harus Tunai, Transfer, atau QRIS." }
        require(description.length <= 500 && source.length <= 120) { "Keterangan terlalu panjang." }
        val status = if (actor.role == StaffRole.KASIR) "PENDING" else "POSTED"
        val entryId = dao.insertAuthorized(
            FinanceEntryEntity(entryType = type, category = category.trim(), amountRupiah = amount,
                paymentMethod = method, description = description.trim(), sourceReference = source.trim(),
                status = status, createdByUserId = actor.userId, createdAtEpochMillis = now),
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = null,
                eventType = if (status == "PENDING") "FINANCE_EXPENSE_REQUESTED" else "FINANCE_ENTRY_RECORDED",
                details = "type=$type; amount=$amount; method=$method; status=$status",
                occurredAtEpochMillis = now),
            actor.role.name
        )
        runCatching { onLocalMutation("FINANCE_ENTRY", entryId) }
        return entryId
    }

    private fun requireManager(actor: AuthenticatedUser) {
        require(isCurrentSession(actor) && actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            "Hanya sesi Admin/Creator aktif yang dapat menyetujui pengeluaran."
        }
    }
}
