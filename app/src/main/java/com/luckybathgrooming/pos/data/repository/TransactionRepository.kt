package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.CustomerCatDao
import com.luckybathgrooming.pos.data.local.ServiceCatalogDao
import com.luckybathgrooming.pos.data.local.ServiceCatalogEntity
import com.luckybathgrooming.pos.data.local.ServiceCatalogCategory
import com.luckybathgrooming.pos.data.local.PosTransactionEntity
import com.luckybathgrooming.pos.data.local.TransactionDao
import com.luckybathgrooming.pos.data.local.TransactionLineEntity
import com.luckybathgrooming.pos.data.local.TransactionPaymentEntity
import com.luckybathgrooming.pos.data.local.paymentStatus
import androidx.room.withTransaction
import com.luckybathgrooming.pos.data.local.PosDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.UUID
import com.luckybathgrooming.pos.security.AuthenticatedUser

data class CatalogTransactionLine(val itemId: Long, val quantity: Int, val catId: Long? = null)

data class NewTransactionLine(
    val category: String,
    val itemName: String,
    val quantity: Int,
    val unitPrice: Long,
    val catId: Long? = null,
    val catalogItemId: Long? = null,
    val hppEligibleSnapshot: Boolean = false,
    val hppRateSnapshot: Int = 0,
    val hppBasisSnapshot: Long = 0L,
    val hppAmountNumeratorSnapshot: Long = 0L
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
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }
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
        actorUserId: Long? = null
    ): Long {
        requireCurrentSession(actor)
        val catalog = serviceCatalogDao
        require(catalogItems.isNotEmpty()) { "Bill minimal harus memiliki satu item." }
        // Keep catalog reads, customer/cat validation, price snapshots and bill persistence
        // under one Room transaction. A concurrent catalog edit/deactivation cannot slip
        // between resolving the master item and committing the bill.
        val transactionId = database.withTransaction {
            val hppRate = database.hppSettingsDao().getCurrent()?.ratePercent ?: 0
            val resolvedLines = catalogItems.map { requested ->
                require(requested.quantity > 0) { "Kuantitas harus lebih dari nol." }
                val item = catalog.findById(requested.itemId)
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
                    hppEligibleSnapshot = hppEligible,
                    hppRateSnapshot = if (hppEligible) hppRate else 0,
                    hppBasisSnapshot = if (hppEligible) Math.multiplyExact(requested.quantity.toLong(), item.priceRupiah) else 0L,
                    hppAmountNumeratorSnapshot = if (hppEligible) Math.multiplyExact(Math.multiplyExact(requested.quantity.toLong(), item.priceRupiah), hppRate.toLong()) else 0L
                )
            }
            createBill(customerId, resolvedLines, paymentAmount, paymentMethod, nowEpochMillis, paymentReference, actor, actorUserId, triggerBackup = false)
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
        require(transactionId > 0L) { "ID transaksi tidak valid." }
        require(nowEpochMillis >= 0L) { "Waktu transaksi tidak valid." }
        require(lines.isNotEmpty()) { "Minimal satu item harus ditambahkan ke bill." }
        val transaction = transactionDao.getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        val normalized = lines.map { line ->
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
            TransactionLineEntity(
                transactionId = transactionId,
                category = category,
                itemNameSnapshot = line.itemName.trim(),
                quantity = line.quantity,
                unitPriceSnapshot = line.unitPrice,
                lineTotalSnapshot = line.lineTotal,
                catId = line.catId,
                catNameSnapshot = cat?.name,
                catalogItemId = line.catalogItemId,
                hppEligibleSnapshot = line.hppEligibleSnapshot,
                hppRateSnapshot = line.hppRateSnapshot,
                hppBasisSnapshot = line.hppBasisSnapshot,
                hppAmountNumeratorSnapshot = line.hppAmountNumeratorSnapshot
            )
        }
        val updatedTransactionId = transactionDao.appendLinesToBill(
            transactionId = transactionId,
            lines = normalized,
            actorUserId = actor.userId,
            actorRole = actor.role.name,
            audit = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = transactionId,
                eventType = "POS_BILL_LINES_APPENDED",
                details = "addedLines=${normalized.size}; addedTotal=${normalized.fold(0L) { total, line -> Math.addExact(total, line.lineTotalSnapshot) }}",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        runCatching { onLocalMutation("BILL_UPDATED", updatedTransactionId) }
        return updatedTransactionId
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
        val subtotal = normalizedLines.fold(0L) { total, line -> Math.addExact(total, line.lineTotal) }
        require(paymentAmount == 0L || paymentMethod.isNotBlank()) { "Metode pembayaran wajib dipilih." }
        require(paymentAmount in 0L..subtotal) {
            "Pembayaran awal tidak boleh melebihi total bill."
        }
        val status = paymentStatus(subtotal, paymentAmount)
        val code = "POS-" + UUID.randomUUID().toString().uppercase()
        val header = PosTransactionEntity(
            transactionCode = code,
            customerId = customerId,
            customerNameSnapshot = customer.name,
            customerPhoneSnapshot = customer.phone,
            createdAtEpochMillis = nowEpochMillis,
            subtotal = subtotal,
            totalAmount = subtotal,
            status = status
        )
        val lineEntities = normalizedLines.map { line ->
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
                hppAmountNumeratorSnapshot = line.hppAmountNumeratorSnapshot
            )
        }
        val payment = if (paymentAmount > 0L) {
            TransactionPaymentEntity(
                transactionId = 0L,
                amount = paymentAmount,
                method = paymentMethod,
                receivedAtEpochMillis = nowEpochMillis,
                reference = paymentReference.trim(),
                recordedByUserId = actor?.userId ?: actorUserId
            )
        } else null
        val effectiveActorId = actor?.userId ?: actorUserId
        val transactionId = transactionDao.insertCompleteBill(
            transaction = header,
            lines = lineEntities,
            payment = payment,
            audit = AuditEventEntity(actorUserId = effectiveActorId, subjectUserId = null, eventType = "POS_BILL_CREATED", details = "customerId=$customerId; total=$subtotal; initialPayment=$paymentAmount", occurredAtEpochMillis = nowEpochMillis),
            actorUserId = effectiveActorId,
            actorRole = actor?.role?.name
        )
        if (triggerBackup) runCatching { onLocalMutation("BILL_CREATED", transactionId) }
        return transactionId
    }
}
