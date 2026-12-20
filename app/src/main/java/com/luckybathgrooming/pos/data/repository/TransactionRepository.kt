package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.InventoryDao
import com.luckybathgrooming.pos.data.local.CustomerCatDao
import com.luckybathgrooming.pos.data.local.ServiceCatalogDao
import com.luckybathgrooming.pos.data.local.ServiceCatalogEntity
import com.luckybathgrooming.pos.data.local.ServiceCatalogCategory
import com.luckybathgrooming.pos.data.local.PosTransactionEntity
import com.luckybathgrooming.pos.data.local.TransactionDao
import com.luckybathgrooming.pos.data.local.TransactionLineEntity
import com.luckybathgrooming.pos.data.local.TransactionPaymentEntity
import com.luckybathgrooming.pos.data.local.TransactionRefundEntity
import com.luckybathgrooming.pos.data.local.TransactionRefundRequestEntity
import com.luckybathgrooming.pos.data.local.paymentStatus
import androidx.room.withTransaction
import com.luckybathgrooming.pos.data.local.PosDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.UUID
import com.luckybathgrooming.pos.security.AuthenticatedUser

data class CatalogTransactionLine(val itemId: Long, val quantity: Int, val catId: Long? = null)
data class InventoryTransactionLine(val productId: Long, val quantity: Int)

data class NewTransactionLine(
    val category: String,
    val itemName: String,
    val quantity: Int,
    val unitPrice: Long,
    val catId: Long? = null,
    val catalogItemId: Long? = null,
    val itemCodeSnapshot: String = "",
    val unitSnapshot: String = "",
    val hppEligibleSnapshot: Boolean = false,
    val hppRateSnapshot: Int = 0,
    val hppBasisSnapshot: Long = 0L,
    val hppAmountNumeratorSnapshot: Long = 0L,
    val inventoryProductId: Long? = null,
    val inventoryUnitCostSnapshotRupiah: Long = 0L
) {
    val lineTotal: Long get() = Math.multiplyExact(quantity.toLong(), unitPrice)
}

class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val customerCatDao: CustomerCatDao,
    private val serviceCatalogDao: ServiceCatalogDao,
    private val database: PosDatabase,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean = { true },
    private val enforceCurrentSession: Boolean = false,
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> },
    private val inventoryDao: InventoryDao? = null
) {
    /** Resolves bill lines from active catalog records so transaction prices are sourced
     * from local master data and copied into immutable transaction snapshots. */
    suspend fun createBillFromCatalog(
        customerId: Long,
        catalogItems: List<CatalogTransactionLine>,
        paymentAmount: Long,
        paymentMethod: String,
        nowEpochMillis: Long,
        paymentReference: String = "",
        actor: AuthenticatedUser? = null,
        actorUserId: Long? = null,
        inventoryItems: List<InventoryTransactionLine> = emptyList()
    ): Long {
        requireCurrentSession(actor)
        require(catalogItems.isNotEmpty() || inventoryItems.isNotEmpty()) { "Bill minimal harus memiliki satu item." }
        val transactionId = database.withTransaction {
            val hppRate = database.hppSettingsDao().getCurrent()?.ratePercent ?: 0
            val resolvedCatalogLines = catalogItems.map { requested ->
                require(requested.quantity > 0) { "Kuantitas harus lebih dari nol." }
                val item = serviceCatalogDao.findById(requested.itemId)
                    ?: throw IllegalArgumentException("Item katalog tidak ditemukan.")
                require(item.active) { "Item katalog sudah nonaktif dan tidak dapat dipakai pada transaksi baru." }
                val normalizedCategory = ServiceCatalogCategory.normalize(item.category)
                    ?: throw IllegalArgumentException("Kategori item katalog tidak valid.")
                val hppEligible = item.hppEligible && normalizedCategory == ServiceCatalogCategory.GROOMING
                NewTransactionLine(
                    category = normalizedCategory,
                    itemName = item.name,
                    quantity = requested.quantity,
                    unitPrice = item.priceRupiah,
                    catId = requested.catId,
                    catalogItemId = item.itemId,
                    itemCodeSnapshot = item.itemCode,
                    unitSnapshot = item.unit,
                    hppEligibleSnapshot = hppEligible,
                    hppRateSnapshot = if (hppEligible) hppRate else 0,
                    hppBasisSnapshot = if (hppEligible) Math.multiplyExact(requested.quantity.toLong(), item.priceRupiah) else 0L,
                    hppAmountNumeratorSnapshot = if (hppEligible) Math.multiplyExact(Math.multiplyExact(requested.quantity.toLong(), item.priceRupiah), hppRate.toLong()) else 0L
                )
            }
            val stockDao = inventoryDao
            val resolvedInventoryLines = inventoryItems.map { requested ->
                require(requested.quantity > 0) { "Kuantitas barang harus lebih dari nol." }
                val product = stockDao?.getProduct(requested.productId)
                    ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
                require(product.active) { "Product lot sudah nonaktif." }
                NewTransactionLine(
                    category = "Lainnya",
                    itemName = product.displayName,
                    quantity = requested.quantity,
                    unitPrice = product.salePriceRupiah,
                    itemCodeSnapshot = "P${product.productId}",
                    unitSnapshot = product.unit,
                    inventoryProductId = product.productId
                )
            }
            createBill(
                customerId,
                resolvedCatalogLines + resolvedInventoryLines,
                paymentAmount,
                paymentMethod,
                nowEpochMillis,
                paymentReference,
                actor,
                actorUserId,
                triggerBackup = false
            )
        }
        runCatching { onLocalMutation("BILL_CREATED", transactionId) }
        return transactionId
    }

    fun observeCatalogActive(): Flow<List<ServiceCatalogEntity>> =
        serviceCatalogDao?.observeActive() ?: flowOf(emptyList())

    fun observeTransactions(): Flow<List<PosTransactionEntity>> =
        transactionDao.observeTransactions()

    suspend fun getTransaction(transactionId: Long): PosTransactionEntity? =
        transactionDao.getTransaction(transactionId)

    suspend fun getLines(transactionId: Long): List<TransactionLineEntity> =
        transactionDao.getLines(transactionId)

    suspend fun getPayments(transactionId: Long): List<TransactionPaymentEntity> =
        transactionDao.getPayments(transactionId)

    suspend fun getRefunds(transactionId: Long): List<TransactionRefundEntity> =
        transactionDao.getRefunds(transactionId)

    suspend fun addPayment(
        transactionId: Long,
        amount: Long,
        method: String,
        receivedAtEpochMillis: Long,
        reference: String = "",
        actor: AuthenticatedUser? = null,
        actorUserId: Long? = null
    ): Long {
        requireCurrentSession(actor)
        require(method.isNotBlank()) { "Metode pembayaran wajib dipilih." }
        val paymentId = transactionDao.appendPayment(
            transactionId = transactionId,
            amount = amount,
            method = method,
            receivedAtEpochMillis = receivedAtEpochMillis,
            reference = reference.trim(),
            actorUserId = actor?.userId ?: actorUserId,
            audit = AuditEventEntity(actorUserId = actor?.userId ?: actorUserId, subjectUserId = transactionId, eventType = "POS_PAYMENT_RECORDED", details = "amount=$amount; method=${method.trim()}", occurredAtEpochMillis = receivedAtEpochMillis),
            actorRole = actor?.role?.name
        )
        runCatching { onLocalMutation("PAYMENT", paymentId) }
        return paymentId
    }

    /** Append additional category lines to an existing unpaid/partial bill without creating a second transaction. */
    suspend fun appendLinesToBill(
        transactionId: Long,
        lines: List<NewTransactionLine>,
        actor: AuthenticatedUser,
        nowEpochMillis: Long
    ): Long {
        requireCurrentSession(actor)
        require(transactionId > 0L && nowEpochMillis >= 0L) { "ID transaksi atau waktu tidak valid." }
        require(lines.isNotEmpty()) { "Minimal satu item harus ditambahkan ke bill." }
        val updatedTransactionId = database.withTransaction {
            val transaction = transactionDao.getTransaction(transactionId)
                ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
            val enriched = lines.map { line ->
                val category = ServiceCatalogCategory.normalize(line.category)
                    ?: throw IllegalArgumentException("Kategori item tidak valid.")
                require(line.itemName.isNotBlank() && line.quantity > 0 && line.unitPrice >= 0L) {
                    "Rincian item tidak valid."
                }
                if (ServiceCatalogCategory.requiresCat(category)) {
                    require(line.catId != null) { "Item Grooming/Penitipan harus terhubung ke kucing." }
                }
                val cat = line.catId?.let { customerCatDao.getCat(it) }
                if (line.catId != null) {
                    require(cat != null && cat.customerId == transaction.customerId) {
                        "Kucing tidak terdaftar pada customer transaksi ini."
                    }
                }
                val product = line.inventoryProductId?.let { productId ->
                    val stockDao = inventoryDao ?: throw IllegalStateException("Modul inventori belum terhubung.")
                    val resolved = stockDao.getProduct(productId)
                        ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
                    require(resolved.active && resolved.salePriceRupiah == line.unitPrice) {
                        "Harga produk berubah atau product lot sudah nonaktif. Muat ulang pilihan barang."
                    }
                    require(resolved.stockQuantity >= line.quantity.toLong()) { "Stok ${resolved.displayName} tidak mencukupi." }
                    resolved
                }
                val catalog = line.catalogItemId?.let { serviceCatalogDao.findById(it) }
                val inventoryCost = product?.unitCostRupiah ?: line.inventoryUnitCostSnapshotRupiah
                val unit = line.unitSnapshot.ifBlank {
                    catalog?.unit ?: product?.unit ?: when (category) {
                        ServiceCatalogCategory.GROOMING -> "ekor"
                        ServiceCatalogCategory.PENITIPAN -> "hari"
                        else -> "unit"
                    }
                }
                val code = line.itemCodeSnapshot.ifBlank {
                    catalog?.itemCode ?: product?.let { "P${it.productId}" }
                        ?: line.catalogItemId?.let { "C$it" } ?: "-"
                }
                line.copy(
                    category = category,
                    itemCodeSnapshot = code,
                    unitSnapshot = unit,
                    inventoryUnitCostSnapshotRupiah = inventoryCost
                )
            }
            val entities = enriched.map { line ->
                TransactionLineEntity(
                    transactionId = transactionId,
                    category = line.category,
                    itemNameSnapshot = line.itemName.trim(),
                    itemCodeSnapshot = line.itemCodeSnapshot,
                    unitSnapshot = line.unitSnapshot,
                    quantity = line.quantity,
                    unitPriceSnapshot = line.unitPrice,
                    lineTotalSnapshot = line.lineTotal,
                    catId = line.catId,
                    catNameSnapshot = line.catId?.let { customerCatDao.getCat(it)?.name },
                    catalogItemId = line.catalogItemId,
                    hppEligibleSnapshot = line.hppEligibleSnapshot,
                    hppRateSnapshot = line.hppRateSnapshot,
                    hppBasisSnapshot = line.hppBasisSnapshot,
                    hppAmountNumeratorSnapshot = line.hppAmountNumeratorSnapshot,
                    inventoryProductId = line.inventoryProductId,
                    inventoryUnitCostSnapshotRupiah = line.inventoryUnitCostSnapshotRupiah
                )
            }
            val updatedId = transactionDao.appendLinesToBill(
                transactionId = transactionId,
                lines = entities,
                actorUserId = actor.userId,
                actorRole = actor.role.name,
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = transactionId,
                    eventType = "POS_BILL_LINES_APPENDED",
                    details = "addedLines=${entities.size}; addedTotal=${entities.fold(0L) { total, line -> Math.addExact(total, line.lineTotalSnapshot) }}",
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
            enriched.filter { it.inventoryProductId != null }.forEach { line ->
                val stockDao = inventoryDao ?: throw IllegalStateException("Modul inventori belum terhubung.")
                stockDao.consumeForSaleAuthorized(
                    actorId = actor.userId,
                    actorRole = actor.role.name,
                    productId = line.inventoryProductId!!,
                    quantity = line.quantity.toLong(),
                    salePriceSnapshot = line.unitPrice,
                    transactionId = transactionId,
                    now = nowEpochMillis,
                    audit = AuditEventEntity(actorUserId = actor.userId, subjectUserId = transactionId,
                        eventType = "INVENTORY_STOCK_SOLD",
                        details = "inventoryProductId=${line.inventoryProductId}; qty=${line.quantity}",
                        occurredAtEpochMillis = nowEpochMillis)
                )
            }
            updatedId
        }
        runCatching { onLocalMutation("BILL_UPDATED", updatedTransactionId) }
        return updatedTransactionId
    }

    suspend fun requestRefund(
        transactionId: Long,
        actor: AuthenticatedUser,
        amountRupiah: Long,
        method: String,
        reference: String,
        reason: String,
        cancelBillAfterApproval: Boolean,
        nowEpochMillis: Long
    ): Long {
        requireCurrentSession(actor)
        require(actor.role == com.luckybathgrooming.pos.security.StaffRole.KASIR) {
            "Hanya Kasir yang dapat mengajukan permintaan refund."
        }
        val requestId = transactionDao.createRefundRequestAuthorized(
            transactionId = transactionId,
            amountRupiah = amountRupiah,
            method = method,
            reference = reference,
            reason = reason,
            cancelBillAfterApproval = cancelBillAfterApproval,
            actorUserId = actor.userId,
            actorRole = actor.role.name,
            nowEpochMillis = nowEpochMillis,
            audit = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = transactionId,
                eventType = "POS_REFUND_REQUESTED",
                details = "amount=$amountRupiah; cancelBill=$cancelBillAfterApproval",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        runCatching { onLocalMutation("REFUND_REQUESTED", requestId) }
        return requestId
    }

    suspend fun approveRefundRequest(
        requestId: Long,
        actor: AuthenticatedUser,
        decisionReason: String,
        nowEpochMillis: Long
    ) {
        requireCurrentSession(actor)
        require(actor.role in setOf(com.luckybathgrooming.pos.security.StaffRole.ADMIN, com.luckybathgrooming.pos.security.StaffRole.CREATOR)) {
            "Hanya Admin/Creator yang dapat menyetujui permintaan refund."
        }
        require(decisionReason.isNotBlank() && nowEpochMillis >= 0L) { "Catatan persetujuan wajib diisi." }
        database.withTransaction {
            val request = transactionDao.getRefundRequest(requestId)
                ?: throw IllegalArgumentException("Permintaan refund tidak ditemukan.")
            require(request.status == "PENDING") { "Permintaan refund sudah diproses." }
            require(request.requestedByUserId != actor.userId) { "Pemohon tidak boleh menyetujui permintaannya sendiri." }
            if (request.cancelBillAfterApproval) {
                val lines = transactionDao.getLines(request.transactionId)
                val refundedAmount = transactionDao.cancelTransactionWithRefundAuthorized(
                    transactionId = request.transactionId,
                    refundMethod = request.method,
                    refundReference = request.reference,
                    reason = request.reason,
                    actorUserId = actor.userId,
                    actorRole = actor.role.name,
                    nowEpochMillis = nowEpochMillis,
                    refundRequestId = requestId,
                    audit = AuditEventEntity(
                        actorUserId = actor.userId,
                        subjectUserId = request.transactionId,
                        eventType = "POS_BILL_CANCELLED_WITH_REFUND",
                        details = "refundRequestId=$requestId; reason=${request.reason}",
                        occurredAtEpochMillis = nowEpochMillis
                    )
                )
                require(refundedAmount == request.requestedAmountRupiah) {
                    "Pembayaran bersih berubah sejak permintaan dibuat. Permintaan harus diajukan ulang."
                }
                val stockLines = lines.filter { it.inventoryProductId != null }.groupBy { it.inventoryProductId!! }
                stockLines.forEach { (productId, productLines) ->
                    val costs = productLines.map { it.inventoryUnitCostSnapshotRupiah }.distinct()
                    require(costs.size == 1 && costs.single() > 0L) {
                        "Snapshot modal product ID #$productId tidak konsisten; persetujuan dibatalkan."
                    }
                    val quantity = productLines.fold(0L) { total, line ->
                        Math.addExact(total, line.quantity.toLong())
                    }
                    val stockDao = inventoryDao ?: throw IllegalStateException("Modul inventori belum terhubung.")
                    stockDao.restoreCancelledSaleAuthorized(
                        actorId = actor.userId,
                        actorRole = actor.role.name,
                        productId = productId,
                        quantity = quantity,
                        unitCostSnapshotRupiah = costs.single(),
                        transactionId = request.transactionId,
                        now = nowEpochMillis,
                        audit = AuditEventEntity(
                            actorUserId = actor.userId,
                            subjectUserId = request.transactionId,
                            eventType = "INVENTORY_STOCK_RESTORED_AFTER_REFUNDED_CANCEL",
                            details = "refundRequestId=$requestId; productId=$productId; qty=$quantity",
                            occurredAtEpochMillis = nowEpochMillis
                        )
                    )
                }
                // The refund record and stock reversal are committed with the request decision.
            } else {
                transactionDao.refundTransactionAuthorized(
                    transactionId = request.transactionId,
                    amountRupiah = request.requestedAmountRupiah,
                    method = request.method,
                    reference = request.reference,
                    reason = request.reason,
                    actorUserId = actor.userId,
                    actorRole = actor.role.name,
                    nowEpochMillis = nowEpochMillis,
                    audit = AuditEventEntity(
                        actorUserId = actor.userId,
                        subjectUserId = request.transactionId,
                        eventType = "POS_REFUND_APPROVED",
                        details = "refundRequestId=$requestId",
                        occurredAtEpochMillis = nowEpochMillis
                    ),
                    refundRequestId = requestId
                )
            }
            transactionDao.decideRefundRequestAuthorized(
                requestId = requestId,
                status = "APPROVED",
                actorUserId = actor.userId,
                actorRole = actor.role.name,
                nowEpochMillis = nowEpochMillis,
                decisionReason = decisionReason,
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = request.transactionId,
                    eventType = "POS_REFUND_REQUEST_APPROVED",
                        details = "refundRequestId=$requestId",
                        occurredAtEpochMillis = nowEpochMillis
                    )
                )
            }
            transactionDao.decideRefundRequestAuthorized(
                requestId = requestId,
                status = "APPROVED",
                actorUserId = actor.userId,
                actorRole = actor.role.name,
                nowEpochMillis = nowEpochMillis,
                decisionReason = decisionReason,
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = request.transactionId,
                    eventType = "POS_REFUND_REQUEST_APPROVED",
                    details = "requestId=$requestId; status=APPROVED",
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
        }
        runCatching { onLocalMutation("REFUND_REQUEST_APPROVED", requestId) }
    }

    suspend fun rejectRefundRequest(
        requestId: Long,
        actor: AuthenticatedUser,
        decisionReason: String,
        nowEpochMillis: Long
    ) {
        requireCurrentSession(actor)
        require(actor.role in setOf(com.luckybathgrooming.pos.security.StaffRole.ADMIN, com.luckybathgrooming.pos.security.StaffRole.CREATOR)) {
            "Hanya Admin/Creator yang dapat menolak permintaan refund."
        }
        transactionDao.decideRefundRequestAuthorized(
            requestId = requestId,
            status = "REJECTED",
            actorUserId = actor.userId,
            actorRole = actor.role.name,
            nowEpochMillis = nowEpochMillis,
            decisionReason = decisionReason,
            audit = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = null,
                eventType = "POS_REFUND_REQUEST_REJECTED",
                details = "requestId=$requestId; reason=${decisionReason.trim()}",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        runCatching { onLocalMutation("REFUND_REQUEST_REJECTED", requestId) }
    }

    suspend fun getRefundRequests(transactionId: Long): List<TransactionRefundRequestEntity> =
        transactionDao.getRefundRequests(transactionId)

    suspend fun refundPayment(
        transactionId: Long,
        actor: AuthenticatedUser,
        amountRupiah: Long,
        method: String,
        reference: String,
        reason: String,
        nowEpochMillis: Long
    ): Long {
        requireCurrentSession(actor)
        require(actor.role in setOf(com.luckybathgrooming.pos.security.StaffRole.ADMIN, com.luckybathgrooming.pos.security.StaffRole.CREATOR)) {
            "Hanya Admin/Creator yang dapat menyetujui refund."
        }
        val refundId = transactionDao.refundTransactionAuthorized(
            transactionId = transactionId,
            amountRupiah = amountRupiah,
            method = method,
            reference = reference,
            reason = reason,
            actorUserId = actor.userId,
            actorRole = actor.role.name,
            nowEpochMillis = nowEpochMillis,
            audit = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = transactionId,
                eventType = "POS_REFUND_APPROVED",
                details = "amount=$amountRupiah; method=$method",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        runCatching { onLocalMutation("BILL_REFUNDED", refundId) }
        return refundId
    }

    suspend fun cancelBillWithFullRefund(
        transactionId: Long,
        actor: AuthenticatedUser,
        refundMethod: String,
        refundReference: String,
        reason: String,
        nowEpochMillis: Long
    ): Long {
        requireCurrentSession(actor)
        require(actor.role in setOf(com.luckybathgrooming.pos.security.StaffRole.ADMIN, com.luckybathgrooming.pos.security.StaffRole.CREATOR)) {
            "Hanya Admin/Creator yang dapat membatalkan bill dan mengembalikan pembayaran."
        }
        require(transactionId > 0L && nowEpochMillis >= 0L && reason.isNotBlank()) {
            "ID transaksi, waktu, dan alasan pembatalan wajib valid."
        }
        val refundedAmount = database.withTransaction {
            val lines = transactionDao.getLines(transactionId)
            val amount = transactionDao.cancelTransactionWithRefundAuthorized(
                transactionId = transactionId,
                refundMethod = refundMethod,
                refundReference = refundReference,
                reason = reason,
                actorUserId = actor.userId,
                actorRole = actor.role.name,
                nowEpochMillis = nowEpochMillis,
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = transactionId,
                    eventType = "POS_BILL_CANCELLED_WITH_REFUND",
                    details = "reason=${reason.trim()}",
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
            val stockLines = lines.filter { it.inventoryProductId != null }.groupBy { it.inventoryProductId!! }
            stockLines.forEach { (productId, productLines) ->
                val costs = productLines.map { it.inventoryUnitCostSnapshotRupiah }.distinct()
                require(costs.size == 1 && costs.single() > 0L) {
                    "Snapshot modal product ID #$productId tidak konsisten; pembatalan stok dibatalkan."
                }
                val quantity = productLines.fold(0L) { total, line ->
                    Math.addExact(total, line.quantity.toLong())
                }
                val stockDao = inventoryDao ?: throw IllegalStateException("Modul inventori belum terhubung.")
                stockDao.restoreCancelledSaleAuthorized(
                    actorId = actor.userId,
                    actorRole = actor.role.name,
                    productId = productId,
                    quantity = quantity,
                    unitCostSnapshotRupiah = costs.single(),
                    transactionId = transactionId,
                    now = nowEpochMillis,
                    audit = AuditEventEntity(
                        actorUserId = actor.userId,
                        subjectUserId = transactionId,
                        eventType = "INVENTORY_STOCK_RESTORED_AFTER_REFUNDED_CANCEL",
                        details = "productId=$productId; qty=$quantity",
                        occurredAtEpochMillis = nowEpochMillis
                    )
                )
            }
            amount
        }
        runCatching { onLocalMutation("BILL_CANCELLED_WITH_REFUND", transactionId) }
        return refundedAmount
    }

    suspend fun getNetPaidAmount(transactionId: Long): Long {
        val received = transactionDao.getPayments(transactionId).fold(0L) { total, payment ->
            Math.addExact(total, payment.amount)
        }
        return Math.subtractExact(received, transactionDao.getRefundTotal(transactionId))
    }

    suspend fun cancelUnpaidBill(
        transactionId: Long,
        actor: AuthenticatedUser,
        reason: String,
        nowEpochMillis: Long
    ): Boolean {
        requireCurrentSession(actor)
        require(actor.role in setOf(com.luckybathgrooming.pos.security.StaffRole.ADMIN, com.luckybathgrooming.pos.security.StaffRole.CREATOR)) {
            "Hanya Admin/Creator yang dapat membatalkan bill."
        }
        require(transactionId > 0L && nowEpochMillis >= 0L && reason.isNotBlank()) {
            "ID transaksi, waktu, dan alasan pembatalan wajib valid."
        }
        val cancelled = database.withTransaction {
            val lines = transactionDao.getLines(transactionId)
            val changed = transactionDao.cancelUnpaidTransactionAuthorized(
                transactionId = transactionId,
                actorUserId = actor.userId,
                actorRole = actor.role.name,
                nowEpochMillis = nowEpochMillis,
                reason = reason.trim(),
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = transactionId,
                    eventType = "POS_UNPAID_BILL_CANCELLED",
                    details = "reason=${reason.trim()}",
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
            require(changed) { "Bill gagal dibatalkan." }
            val stockLines = lines.filter { it.inventoryProductId != null }.groupBy { it.inventoryProductId!! }
            stockLines.forEach { (productId, productLines) ->
                val costs = productLines.map { it.inventoryUnitCostSnapshotRupiah }.distinct()
                require(costs.size == 1 && costs.single() > 0L) {
                    "Snapshot modal product ID #$productId tidak konsisten; pembatalan stok dibatalkan."
                }
                val quantity = productLines.fold(0L) { total, line ->
                    Math.addExact(total, line.quantity.toLong())
                }
                val stockDao = inventoryDao ?: throw IllegalStateException("Modul inventori belum terhubung.")
                stockDao.restoreCancelledSaleAuthorized(
                    actorId = actor.userId,
                    actorRole = actor.role.name,
                    productId = productId,
                    quantity = quantity,
                    unitCostSnapshotRupiah = costs.single(),
                    transactionId = transactionId,
                    now = nowEpochMillis,
                    audit = AuditEventEntity(
                        actorUserId = actor.userId,
                        subjectUserId = transactionId,
                        eventType = "INVENTORY_STOCK_RESTORED_AFTER_CANCEL",
                        details = "productId=$productId; qty=$quantity",
                        occurredAtEpochMillis = nowEpochMillis
                    )
                )
            }
            true
        }
        if (cancelled) runCatching { onLocalMutation("BILL_CANCELLED", transactionId) }
        return cancelled
    }

    private fun requireCurrentSession(actor: AuthenticatedUser?) {
        require(!enforceCurrentSession || (actor != null && isCurrentSession(actor))) {
            "Sesi tidak valid atau sudah berakhir. Silakan login kembali."
        }
    }

    /** Creates a boarding bill with an explicitly validated active actor. */
    suspend fun createBoardingBill(
        actor: AuthenticatedUser,
        customerId: Long,
        lines: List<NewTransactionLine>,
        paymentAmount: Long,
        paymentMethod: String,
        nowEpochMillis: Long
    ): Long = createBill(
        customerId,
        lines,
        paymentAmount,
        paymentMethod,
        nowEpochMillis,
        "",
        actor,
        actor.userId
    )

    suspend fun createBill(
        customerId: Long,
        lines: List<NewTransactionLine>,
        paymentAmount: Long,
        paymentMethod: String,
        nowEpochMillis: Long,
        paymentReference: String = "",
        actor: AuthenticatedUser? = null,
        actorUserId: Long? = null,
        triggerBackup: Boolean = true
    ): Long {
        requireCurrentSession(actor)
        val customer = customerCatDao.getCustomer(customerId)
            ?: throw IllegalArgumentException("Customer tidak ditemukan.")
        require(lines.isNotEmpty()) { "Bill minimal harus memiliki satu item." }
        val normalizedLines = lines.map { line ->
            val category = ServiceCatalogCategory.normalize(line.category)
                ?: throw IllegalArgumentException("Kategori item harus Grooming, Penitipan, atau Lainnya.")
            line.copy(category = category)
        }
        normalizedLines.forEach { line ->
            require(line.itemName.isNotBlank()) { "Nama item wajib diisi." }
            require(line.quantity > 0) { "Kuantitas harus lebih dari nol." }
            require(line.unitPrice >= 0L) { "Harga item tidak valid." }
            if (ServiceCatalogCategory.requiresCat(line.category)) {
                require(line.catId != null) { "Item Grooming/Penitipan harus terhubung ke kucing." }
            }
            if (line.catId != null) {
                val cat = customerCatDao.getCat(line.catId)
                require(cat != null && cat.customerId == customerId) {
                    "Kucing tidak terdaftar pada customer transaksi ini."
                }
            }
        }
        val effectiveActorId = actor?.userId ?: actorUserId
        val transactionId = database.withTransaction {
            val enrichedLines = normalizedLines.map { line ->
                val product = line.inventoryProductId?.let { productId ->
                    val stockDao = inventoryDao ?: throw IllegalStateException("Modul inventori belum terhubung.")
                    val resolved = stockDao.getProduct(productId)
                        ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
                    require(actor != null) { "Penjualan barang stok memerlukan sesi petugas aktif." }
                    require(resolved.active && resolved.salePriceRupiah == line.unitPrice) {
                        "Harga produk berubah atau product lot sudah nonaktif. Muat ulang pilihan barang."
                    }
                    require(resolved.stockQuantity >= line.quantity.toLong()) { "Stok ${resolved.displayName} tidak mencukupi." }
                    resolved
                }
                val catalog = line.catalogItemId?.let { serviceCatalogDao.findById(it) }
                val unit = line.unitSnapshot.ifBlank {
                    catalog?.unit ?: product?.unit ?: when (line.category) {
                        ServiceCatalogCategory.GROOMING -> "ekor"
                        ServiceCatalogCategory.PENITIPAN -> "hari"
                        else -> "unit"
                    }
                }
                val code = line.itemCodeSnapshot.ifBlank {
                    catalog?.itemCode ?: product?.let { "P${it.productId}" }
                        ?: line.catalogItemId?.let { "C$it" } ?: "-"
                }
                line.copy(
                    itemCodeSnapshot = code,
                    unitSnapshot = unit,
                    inventoryUnitCostSnapshotRupiah = product?.unitCostRupiah ?: line.inventoryUnitCostSnapshotRupiah
                )
            }
            val subtotal = enrichedLines.fold(0L) { total, line -> Math.addExact(total, line.lineTotal) }
            require(paymentAmount == 0L || paymentMethod.isNotBlank()) { "Metode pembayaran wajib dipilih." }
            require(paymentAmount in 0L..subtotal) { "Pembayaran awal tidak boleh melebihi total bill." }
            val header = PosTransactionEntity(
                transactionCode = "POS-" + UUID.randomUUID().toString().uppercase(),
                customerId = customerId,
                customerNameSnapshot = customer.name,
                customerPhoneSnapshot = customer.phone,
                createdAtEpochMillis = nowEpochMillis,
                subtotal = subtotal,
                totalAmount = subtotal,
                status = paymentStatus(subtotal, paymentAmount)
            )
            val lineEntities = enrichedLines.map { line ->
                TransactionLineEntity(
                    transactionId = 0L,
                    category = line.category,
                    itemNameSnapshot = line.itemName.trim(),
                    quantity = line.quantity,
                    unitPriceSnapshot = line.unitPrice,
                    lineTotalSnapshot = line.lineTotal,
                    catId = line.catId,
                    catNameSnapshot = line.catId?.let { customerCatDao.getCat(it)?.name },
                    catalogItemId = line.catalogItemId,
                    hppEligibleSnapshot = line.hppEligibleSnapshot,
                    hppRateSnapshot = line.hppRateSnapshot,
                    hppBasisSnapshot = line.hppBasisSnapshot,
                    hppAmountNumeratorSnapshot = line.hppAmountNumeratorSnapshot,
                    inventoryProductId = line.inventoryProductId,
                    inventoryUnitCostSnapshotRupiah = line.inventoryUnitCostSnapshotRupiah
                )
            }
            val payment = if (paymentAmount > 0L) {
                TransactionPaymentEntity(
                    transactionId = 0L,
                    amount = paymentAmount,
                    method = paymentMethod,
                    receivedAtEpochMillis = nowEpochMillis,
                    reference = paymentReference.trim(),
                    recordedByUserId = effectiveActorId
                )
            } else null
            val id = transactionDao.insertCompleteBill(
                transaction = header,
                lines = lineEntities,
                payment = payment,
                audit = AuditEventEntity(actorUserId = effectiveActorId, subjectUserId = null,
                    eventType = "POS_BILL_CREATED",
                    details = "customerId=$customerId; total=$subtotal; initialPayment=$paymentAmount",
                    occurredAtEpochMillis = nowEpochMillis),
                actorUserId = effectiveActorId,
                actorRole = actor?.role?.name
            )
            enrichedLines.filter { it.inventoryProductId != null }.forEach { line ->
                val stockDao = inventoryDao ?: throw IllegalStateException("Modul inventori belum terhubung.")
                val activeActor = actor ?: throw IllegalArgumentException("Sesi petugas wajib untuk penjualan stok.")
                stockDao.consumeForSaleAuthorized(
                    actorId = activeActor.userId,
                    actorRole = activeActor.role.name,
                    productId = line.inventoryProductId!!,
                    quantity = line.quantity.toLong(),
                    salePriceSnapshot = line.unitPrice,
                    transactionId = id,
                    now = nowEpochMillis,
                    audit = AuditEventEntity(actorUserId = activeActor.userId, subjectUserId = id,
                        eventType = "INVENTORY_STOCK_SOLD",
                        details = "inventoryProductId=${line.inventoryProductId}; qty=${line.quantity}",
                        occurredAtEpochMillis = nowEpochMillis)
                )
            }
            id
        }
        if (triggerBackup) runCatching { onLocalMutation("BILL_CREATED", transactionId) }
        return transactionId
    }

}
