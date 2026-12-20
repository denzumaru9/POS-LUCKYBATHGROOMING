package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow


data class DashboardDailySummary(
    val omzetRupiah: Long,
    val transactionCount: Int,
    val groomingRupiah: Long,
    val boardingRupiah: Long,
    val refundRupiah: Long = 0L
) {
    val netOmzetRupiah: Long get() = omzetRupiah - refundRupiah
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: PosTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLines(lines: List<TransactionLineEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: TransactionPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRefund(refund: TransactionRefundEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRefundRequest(request: TransactionRefundRequestEntity): Long

    @Query("SELECT * FROM transaction_refund_requests WHERE transactionId = :transactionId ORDER BY requestedAtEpochMillis DESC, requestId DESC")
    suspend fun getRefundRequests(transactionId: Long): List<TransactionRefundRequestEntity>

    @Query("SELECT * FROM transaction_refund_requests WHERE requestId = :requestId LIMIT 1")
    suspend fun getRefundRequest(requestId: Long): TransactionRefundRequestEntity?

    @Query("SELECT COUNT(*) FROM transaction_refund_requests WHERE transactionId = :transactionId AND status = 'PENDING'")
    suspend fun pendingRefundRequestCount(transactionId: Long): Int

    @Query("""
        UPDATE transaction_refund_requests
        SET status = :status, decidedByUserId = :actorId, decidedAtEpochMillis = :now,
            decisionReason = :decisionReason
        WHERE requestId = :requestId AND status = 'PENDING'
    """)
    suspend fun updateRefundRequestDecision(
        requestId: Long,
        status: String,
        actorId: Long,
        now: Long,
        decisionReason: String
    ): Int

    @Query("SELECT * FROM transaction_refunds WHERE transactionId = :transactionId ORDER BY occurredAtEpochMillis, refundId")
    suspend fun getRefunds(transactionId: Long): List<TransactionRefundEntity>

    @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM transaction_refunds WHERE transactionId = :transactionId")
    suspend fun getRefundTotal(transactionId: Long): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditEvent(event: AuditEventEntity): Long

    @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :actorUserId AND active = 1 AND role = :actorRole")
    suspend fun countActiveActor(actorUserId: Long, actorRole: String): Int

    private suspend fun requireActiveActor(actorUserId: Long?, actorRole: String?) {
        if (actorRole != null) {
            require(actorRole in setOf("CREATOR", "ADMIN", "KASIR")) {
                "Role ini tidak diizinkan menjalankan transaksi POS."
            }
            require(actorUserId != null && countActiveActor(actorUserId, actorRole) == 1) {
                "Aktor tidak aktif atau role tidak lagi valid."
            }
        }
    }

    @Transaction
    suspend fun insertCompleteBill(
        transaction: PosTransactionEntity,
        lines: List<TransactionLineEntity>,
        payment: TransactionPaymentEntity?,
        audit: AuditEventEntity? = null,
        actorUserId: Long? = audit?.actorUserId,
        actorRole: String? = null
    ): Long {
        requireActiveActor(actorUserId, actorRole)
        require(audit == null || audit.actorUserId == actorUserId) {
            "Aktor audit tidak sesuai dengan aktor transaksi."
        }
        require(lines.isNotEmpty()) { "Bill minimal harus memiliki satu item." }
        val normalizedLines = lines.map { line ->
            val category = ServiceCatalogCategory.normalize(line.category)
                ?: throw IllegalArgumentException("Kategori item harus Grooming, Penitipan, atau Lainnya.")
            line.copy(category = category)
        }
        require(transaction.subtotal >= 0L && transaction.totalAmount >= 0L) {
            "Total transaksi tidak valid."
        }
        require(transaction.subtotal == transaction.totalAmount) {
            "Subtotal dan total transaksi tidak sesuai."
        }
        val calculatedTotal = normalizedLines.fold(0L) { total, line ->
            require(line.itemNameSnapshot.isNotBlank()) { "Nama item wajib diisi." }
            require(line.quantity > 0) { "Kuantitas harus lebih dari nol." }
            require(line.unitPriceSnapshot >= 0L) { "Harga item tidak valid." }
            if (ServiceCatalogCategory.requiresCat(line.category)) {
                require(line.catId != null) { "Item Grooming/Penitipan harus terhubung ke kucing." }
            }
            if (line.catId != null) {
                require(getCatCustomerId(line.catId) == transaction.customerId) {
                    "Kucing tidak terdaftar pada customer transaksi ini."
                }
            }
            val calculatedLineTotal = Math.multiplyExact(line.quantity.toLong(), line.unitPriceSnapshot)
            require(line.lineTotalSnapshot == calculatedLineTotal) {
                "Subtotal item tidak sesuai dengan kuantitas dan harga."
            }
            Math.addExact(total, calculatedLineTotal)
        }
        require(calculatedTotal == transaction.totalAmount) {
            "Total bill tidak sesuai dengan rincian item."
        }
        if (payment != null) {
            require(payment.amount > 0L) { "Nominal pembayaran harus lebih dari nol." }
            require(payment.method.isNotBlank()) { "Metode pembayaran wajib dipilih." }
            require(payment.amount <= transaction.totalAmount) {
                "Pembayaran awal tidak boleh melebihi total bill."
            }
        }
        val expectedStatus = paymentStatus(
            transaction.totalAmount,
            payment?.amount ?: 0L
        )
        require(transaction.status == expectedStatus) { "Status transaksi tidak sesuai dengan pembayaran awal." }
        val transactionId = insertTransaction(transaction)
        insertLines(normalizedLines.map { it.copy(transactionId = transactionId) })
        if (payment != null) insertPayment(payment.copy(transactionId = transactionId))
        if (audit != null) insertAuditEvent(audit.copy(subjectUserId = transactionId))
        return transactionId
    }

    @Query("SELECT * FROM pos_transactions WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getTransaction(transactionId: Long): PosTransactionEntity?

    @Query("SELECT customerId FROM cats WHERE catId = :catId LIMIT 1")
    suspend fun getCatCustomerId(catId: Long): Long?

    @Query("UPDATE pos_transactions SET status = :status WHERE transactionId = :transactionId")
    suspend fun updateStatus(transactionId: Long, status: String)

    @Query("UPDATE pos_transactions SET status = 'CANCELLED' WHERE transactionId = :transactionId AND status = 'UNPAID'")
    suspend fun markCancelledUnpaid(transactionId: Long): Int

    @Transaction
    suspend fun cancelTransactionWithRefundAuthorized(
        transactionId: Long,
        refundMethod: String,
        refundReference: String,
        reason: String,
        actorUserId: Long,
        actorRole: String,
        nowEpochMillis: Long,
        audit: AuditEventEntity,
        refundRequestId: Long? = null
    ): Long {
        require(actorRole in setOf("ADMIN", "CREATOR")) {
            "Hanya Admin/Creator yang dapat membatalkan bill dengan refund."
        }
        require(countActiveActor(actorUserId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(nowEpochMillis >= 0L && reason.isNotBlank() && reason.trim().length <= 300 && refundReference.length <= 120 && refundMethod.length <= 40) {
            "Waktu, metode, referensi, atau alasan pembatalan tidak valid."
        }
        val transaction = getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        require(transaction.status != "CANCELLED") { "Bill sudah dibatalkan." }
        val pendingRequests = pendingRefundRequestCount(transactionId)
        if (refundRequestId == null) {
            require(pendingRequests == 0) { "Bill memiliki permintaan refund yang menunggu keputusan." }
        } else {
            val request = getRefundRequest(refundRequestId)
                ?: throw IllegalArgumentException("Permintaan refund tidak ditemukan.")
            require(request.transactionId == transactionId && request.status == "PENDING" && pendingRequests == 1) {
                "Permintaan refund tidak lagi valid."
            }
        }
        require(audit.actorUserId == actorUserId) { "Aktor audit tidak sesuai." }
        val received = getPayments(transactionId).fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
        val refunded = getRefundTotal(transactionId)
        val netPaid = Math.subtractExact(received, refunded)
        require(received > 0L || refunded > 0L) { "Bill tanpa riwayat pembayaran gunakan alur pembatalan tanpa pembayaran." }
        require(netPaid >= 0L) { "Total refund melebihi pembayaran yang diterima." }
        if (netPaid > 0L) {
            require(refundMethod.isNotBlank()) { "Metode pengembalian dana wajib dipilih." }
            insertRefund(
                TransactionRefundEntity(
                    transactionId = transactionId,
                    amountRupiah = netPaid,
                    method = refundMethod,
                    reference = refundReference.trim(),
                    reason = reason.trim(),
                    approvedByUserId = actorUserId,
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
        }
        updateStatus(transactionId, "CANCELLED")
        insertAuditEvent(audit.copy(
            subjectUserId = transactionId,
            details = "reason=${reason.trim()}; refunded=$netPaid; method=$refundMethod"
        ))
        netPaid
    }

    @Transaction
    suspend fun cancelUnpaidTransactionAuthorized(
        transactionId: Long,
        actorUserId: Long,
        actorRole: String,
        nowEpochMillis: Long,
        reason: String,
        audit: AuditEventEntity
    ): Boolean {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat membatalkan bill." }
        require(countActiveActor(actorUserId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(nowEpochMillis >= 0L && reason.isNotBlank() && reason.trim().length <= 300) {
            "Waktu atau alasan pembatalan tidak valid."
        }
        val transaction = getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        require(transaction.status == "UNPAID" && getPayments(transactionId).isEmpty()) {
            "Hanya bill tanpa pembayaran yang dapat dibatalkan melalui alur ini. Bill DP/lunas memerlukan proses refund Admin."
        }
        require(audit.actorUserId == actorUserId) { "Aktor audit tidak sesuai." }
        val changed = markCancelledUnpaid(transactionId)
        if (changed != 1) return false
        insertAuditEvent(audit.copy(
            subjectUserId = transactionId,
            details = "reason=${reason.trim()}; total=${transaction.totalAmount}"
        ))
        return true
    }

    @Query("UPDATE pos_transactions SET subtotal = :total, totalAmount = :total, status = :status WHERE transactionId = :transactionId")
    suspend fun updateTotals(transactionId: Long, total: Long, status: String)

    @Transaction
    suspend fun createRefundRequestAuthorized(
        transactionId: Long,
        amountRupiah: Long,
        method: String,
        reference: String,
        reason: String,
        cancelBillAfterApproval: Boolean,
        actorUserId: Long,
        actorRole: String,
        nowEpochMillis: Long,
        audit: AuditEventEntity
    ): Long {
        require(actorRole == "KASIR") {
            "Hanya Kasir yang dapat mengajukan permintaan refund; Admin/Creator menggunakan persetujuan langsung."
        }
        require(countActiveActor(actorUserId, actorRole) == 1) { "Sesi petugas tidak aktif." }
        require(amountRupiah > 0L && method.isNotBlank() && method.length <= 40 && reference.length <= 120) {
            "Nominal, metode, atau referensi refund tidak valid."
        }
        require(nowEpochMillis >= 0L && reason.isNotBlank() && reason.trim().length <= 300) {
            "Waktu atau alasan permintaan refund tidak valid."
        }
        val transaction = getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        require(transaction.status != "CANCELLED") { "Bill sudah dibatalkan." }
        require(pendingRefundRequestCount(transactionId) == 0) {
            "Masih ada permintaan refund yang menunggu keputusan untuk bill ini."
        }
        val received = getPayments(transactionId).fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
        val refunded = getRefundTotal(transactionId)
        val netPaid = Math.subtractExact(received, refunded)
        require(netPaid > 0L && amountRupiah <= netPaid) {
            "Nominal permintaan melebihi pembayaran bersih yang diterima."
        }
        if (cancelBillAfterApproval) {
            require(amountRupiah == netPaid) {
                "Permintaan pembatalan bill harus mengembalikan seluruh pembayaran bersih."
            }
        }
        require(audit.actorUserId == actorUserId) { "Aktor audit tidak sesuai." }
        val requestId = insertRefundRequest(
            TransactionRefundRequestEntity(
                transactionId = transactionId,
                requestedAmountRupiah = amountRupiah,
                method = method.trim(),
                reference = reference.trim(),
                reason = reason.trim(),
                cancelBillAfterApproval = cancelBillAfterApproval,
                requestedByUserId = actorUserId,
                requestedAtEpochMillis = nowEpochMillis
            )
        )
        insertAuditEvent(audit.copy(
            subjectUserId = transactionId,
            eventType = "POS_REFUND_REQUESTED",
            details = "requestId=$requestId; amount=$amountRupiah; cancelBill=$cancelBillAfterApproval; reason=${reason.trim()}"
        ))
        requestId
    }

    @Transaction
    suspend fun decideRefundRequestAuthorized(
        requestId: Long,
        status: String,
        actorUserId: Long,
        actorRole: String,
        nowEpochMillis: Long,
        decisionReason: String,
        audit: AuditEventEntity
    ) {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat memutuskan permintaan refund." }
        require(countActiveActor(actorUserId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(status in setOf("APPROVED", "REJECTED") && nowEpochMillis >= 0L &&
            decisionReason.isNotBlank() && decisionReason.trim().length <= 300) {
            "Keputusan atau alasan Admin tidak valid."
        }
        val request = getRefundRequest(requestId)
            ?: throw IllegalArgumentException("Permintaan refund tidak ditemukan.")
        require(request.status == "PENDING") { "Permintaan refund sudah diproses." }
        require(request.requestedByUserId != actorUserId) {
            "Pemohon tidak boleh menyetujui atau menolak permintaannya sendiri."
        }
        require(audit.actorUserId == actorUserId) { "Aktor audit tidak sesuai." }
        require(updateRefundRequestDecision(requestId, status, actorUserId, nowEpochMillis, decisionReason.trim()) == 1) {
            "Permintaan refund telah diproses oleh petugas lain."
        }
        insertAuditEvent(audit.copy(
            subjectUserId = request.transactionId,
            eventType = "POS_REFUND_REQUEST_$status",
            details = "requestId=$requestId; requestedBy=${request.requestedByUserId}; decisionReason=${decisionReason.trim()}"
        ))
    }

    @Transaction
    suspend fun refundTransactionAuthorized(
        transactionId: Long,
        amountRupiah: Long,
        method: String,
        reference: String,
        reason: String,
        actorUserId: Long,
        actorRole: String,
        nowEpochMillis: Long,
        audit: AuditEventEntity,
        refundRequestId: Long? = null
    ): Long {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat menyetujui refund." }
        require(countActiveActor(actorUserId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(amountRupiah > 0L && method.isNotBlank() && method.length <= 40 && reference.length <= 120) { "Nominal, metode, atau referensi refund tidak valid." }
        require(nowEpochMillis >= 0L && reason.isNotBlank() && reason.trim().length <= 300) {
            "Waktu atau alasan refund tidak valid."
        }
        val transaction = getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        require(transaction.status != "CANCELLED") { "Bill sudah dibatalkan." }
        val pendingRequests = pendingRefundRequestCount(transactionId)
        if (refundRequestId == null) {
            require(pendingRequests == 0) { "Bill memiliki permintaan refund yang menunggu keputusan." }
        } else {
            val request = getRefundRequest(refundRequestId)
                ?: throw IllegalArgumentException("Permintaan refund tidak ditemukan.")
            require(request.transactionId == transactionId && request.status == "PENDING" && pendingRequests == 1) {
                "Permintaan refund tidak lagi valid."
            }
        }
        val received = getPayments(transactionId).fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
        val refunded = getRefundTotal(transactionId)
        val netPaid = Math.subtractExact(received, refunded)
        require(netPaid > 0L && amountRupiah <= netPaid) {
            "Nominal refund melebihi pembayaran bersih yang diterima."
        }
        require(audit.actorUserId == actorUserId) { "Aktor audit tidak sesuai." }
        val refundId = insertRefund(
            TransactionRefundEntity(
                transactionId = transactionId,
                amountRupiah = amountRupiah,
                method = method,
                reference = reference.trim(),
                reason = reason.trim(),
                approvedByUserId = actorUserId,
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        val remainingPaid = Math.subtractExact(netPaid, amountRupiah)
        updateStatus(
            transactionId,
            if (remainingPaid == 0L) "UNPAID" else paymentStatus(transaction.totalAmount, remainingPaid)
        )
        insertAuditEvent(audit.copy(
            subjectUserId = transactionId,
            details = "refundId=$refundId; amount=$amountRupiah; method=$method; reason=${reason.trim()}"
        ))
        refundId
    }

    @Transaction
    suspend fun appendPayment(
        transactionId: Long,
        amount: Long,
        method: String,
        receivedAtEpochMillis: Long,
        reference: String,
        actorUserId: Long? = null,
        audit: AuditEventEntity? = null,
        actorRole: String? = null
    ): Long {
        requireActiveActor(actorUserId, actorRole)
        require(audit == null || audit.actorUserId == actorUserId) {
            "Aktor audit tidak sesuai dengan aktor pembayaran."
        }
        require(amount > 0L && receivedAtEpochMillis >= 0L) { "Nominal pembayaran atau waktu tidak valid." }
        require(method.isNotBlank() && method.length <= 40 && reference.length <= 120) { "Metode atau referensi pembayaran tidak valid." }
        val transaction = getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        require(transaction.status != "CANCELLED") { "Bill sudah dibatalkan; pembayaran tidak dapat ditambahkan." }
        require(pendingRefundRequestCount(transactionId) == 0) { "Bill memiliki permintaan refund yang menunggu keputusan." }
        val received = getPayments(transactionId).fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
        val alreadyPaid = Math.subtractExact(received, getRefundTotal(transactionId))
        val newPaid = Math.addExact(alreadyPaid, amount)
        require(newPaid <= transaction.totalAmount) {
            "Pembayaran melebihi sisa tagihan."
        }
        val paymentId = insertPayment(
            TransactionPaymentEntity(
                transactionId = transactionId,
                amount = amount,
                method = method,
                receivedAtEpochMillis = receivedAtEpochMillis,
                reference = reference,
                recordedByUserId = actorUserId
            )
        )
        updateStatus(transactionId, paymentStatus(transaction.totalAmount, newPaid))
        if (audit != null) insertAuditEvent(audit)
        return paymentId
    }

    @Transaction
    suspend fun appendLinesToBill(
        transactionId: Long,
        lines: List<TransactionLineEntity>,
        actorUserId: Long,
        actorRole: String,
        audit: AuditEventEntity
    ): Long {
        requireActiveActor(actorUserId, actorRole)
        require(audit.actorUserId == actorUserId) {
            "Aktor audit tidak sesuai dengan aktor transaksi."
        }
        require(lines.isNotEmpty()) { "Minimal satu item harus ditambahkan ke bill." }
        val transaction = getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        require(transaction.status != "CANCELLED") { "Bill sudah dibatalkan; item tidak dapat ditambahkan." }
        require(pendingRefundRequestCount(transactionId) == 0) { "Bill memiliki permintaan refund yang menunggu keputusan." }
        require(transaction.status != "PAID") {
            "Item tidak dapat ditambahkan ke bill yang sudah lunas."
        }
        val normalized = lines.map { line ->
            val category = ServiceCatalogCategory.normalize(line.category)
                ?: throw IllegalArgumentException("Kategori item harus Grooming, Penitipan, atau Lainnya.")
            line.copy(category = category)
        }
        val addedTotal = normalized.fold(0L) { total, line ->
            require(line.itemNameSnapshot.isNotBlank()) { "Nama item wajib diisi." }
            require(line.quantity > 0 && line.unitPriceSnapshot >= 0L) { "Kuantitas atau harga item tidak valid." }
            if (ServiceCatalogCategory.requiresCat(line.category)) {
                require(line.catId != null) { "Item Grooming/Penitipan harus terhubung ke kucing." }
            }
            if (line.catId != null) {
                require(getCatCustomerId(line.catId) == transaction.customerId) {
                    "Kucing tidak terdaftar pada customer transaksi ini."
                }
            }
            val lineTotal = Math.multiplyExact(line.quantity.toLong(), line.unitPriceSnapshot)
            require(line.lineTotalSnapshot == lineTotal) { "Subtotal item tidak sesuai." }
            Math.addExact(total, lineTotal)
        }
        val newTotal = Math.addExact(transaction.totalAmount, addedTotal)
        val received = getPayments(transactionId).fold(0L) { total, payment ->
            Math.addExact(total, payment.amount)
        }
        val alreadyPaid = Math.subtractExact(received, getRefundTotal(transactionId))
        val newStatus = paymentStatus(newTotal, alreadyPaid)
        insertLines(normalized.map { it.copy(transactionId = transactionId) })
        updateTotals(transactionId, newTotal, newStatus)
        insertAuditEvent(audit.copy(subjectUserId = transactionId))
        return transactionId
    }


    @Query("""
        SELECT
            COALESCE((SELECT SUM(totalAmount) FROM pos_transactions
                WHERE createdAtEpochMillis >= :startInclusive AND createdAtEpochMillis < :endExclusive AND status != 'CANCELLED'), 0) AS omzetRupiah,
            (SELECT COUNT(*) FROM pos_transactions
                WHERE createdAtEpochMillis >= :startInclusive AND createdAtEpochMillis < :endExclusive AND status != 'CANCELLED') AS transactionCount,
            COALESCE((SELECT SUM(l.lineTotalSnapshot) FROM transaction_lines l
                INNER JOIN pos_transactions t ON t.transactionId = l.transactionId
                WHERE t.createdAtEpochMillis >= :startInclusive AND t.createdAtEpochMillis < :endExclusive
                  AND UPPER(l.category) = 'GROOMING' AND t.status != 'CANCELLED'), 0) AS groomingRupiah,
            COALESCE((SELECT SUM(l.lineTotalSnapshot) FROM transaction_lines l
                INNER JOIN pos_transactions t ON t.transactionId = l.transactionId
                WHERE t.createdAtEpochMillis >= :startInclusive AND t.createdAtEpochMillis < :endExclusive
                  AND UPPER(l.category) = 'PENITIPAN' AND t.status != 'CANCELLED'), 0) AS boardingRupiah,
            COALESCE((SELECT SUM(r.amountRupiah) FROM transaction_refunds r
                INNER JOIN pos_transactions rt ON rt.transactionId = r.transactionId
                WHERE r.occurredAtEpochMillis >= :startInclusive AND r.occurredAtEpochMillis < :endExclusive
                  AND rt.status != 'CANCELLED'), 0) AS refundRupiah
    """)
    fun observeDashboardDailySummary(startInclusive: Long, endExclusive: Long): Flow<DashboardDailySummary>

    @Query("SELECT * FROM pos_transactions ORDER BY createdAtEpochMillis DESC")
    fun observeTransactions(): Flow<List<PosTransactionEntity>>

    @Query("SELECT * FROM transaction_lines WHERE transactionId = :transactionId ORDER BY lineId")
    suspend fun getLines(transactionId: Long): List<TransactionLineEntity>

    @Query("SELECT * FROM transaction_payments WHERE transactionId = :transactionId ORDER BY receivedAtEpochMillis")
    suspend fun getPayments(transactionId: Long): List<TransactionPaymentEntity>
}
