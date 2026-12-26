package com.luckybathgrooming.pos.data.repository

import androidx.room.withTransaction
import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.FinanceEntryDao
import com.luckybathgrooming.pos.data.local.FinanceEntryEntity
import com.luckybathgrooming.pos.data.local.InventoryDao
import com.luckybathgrooming.pos.data.local.InventoryProductEntity
import com.luckybathgrooming.pos.data.local.InventoryMovementEntity
import com.luckybathgrooming.pos.data.local.InventoryFundingTransaction
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf

data class InventorySaleOption(val productId: Long, val displayName: String, val unit: String, val salePriceRupiah: Long, val stockQuantity: Long)

class InventoryRepository(
    private val dao: InventoryDao,
    private val financeDao: FinanceEntryDao,
    private val database: PosDatabase,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean,
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }
) {
    fun observeProducts(actor: AuthenticatedUser): Flow<List<InventoryProductEntity>> {
        if (!isCurrentSession(actor) || actor.role !in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) return flowOf(emptyList())
        return dao.observeAllProducts()
    }

    fun observeAvailableProducts(actor: AuthenticatedUser): Flow<List<InventorySaleOption>> {
        if (!isCurrentSession(actor) || actor.role !in setOf(StaffRole.ADMIN, StaffRole.CREATOR, StaffRole.KASIR)) {
            return flowOf(emptyList())
        }
        return dao.observeAvailableProducts().map { rows ->
            rows.map { InventorySaleOption(it.productId, it.displayName, it.unit, it.salePriceRupiah, it.stockQuantity) }
        }
    }

    fun observeRecentMovements(actor: AuthenticatedUser): Flow<List<InventoryMovementEntity>> {
        if (!isCurrentSession(actor) || actor.role !in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) return flowOf(emptyList())
        return dao.observeRecentMovements()
    }

    fun observeFundingTransactions(actor: AuthenticatedUser): Flow<List<InventoryFundingTransaction>> {
        if (!isCurrentSession(actor) || actor.role !in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) return flowOf(emptyList())
        return dao.observeFundingTransactions()
    }

    suspend fun createProductLot(
        actor: AuthenticatedUser,
        displayName: String,
        unit: String,
        unitCostRupiah: Long,
        salePriceRupiah: Long,
        nowEpochMillis: Long
    ): Long {
        requireManager(actor)
        require(unitCostRupiah > 0L && salePriceRupiah > 0L && nowEpochMillis >= 0L) {
            "Harga modal dan harga jual harus lebih dari nol."
        }
        val id = dao.createProductLotAuthorized(
            actor.userId,
            actor.role.name,
            InventoryProductEntity(
                displayName = displayName.trim(),
                unit = unit.trim(),
                unitCostRupiah = unitCostRupiah,
                salePriceRupiah = salePriceRupiah,
                stockQuantity = 0L,
                createdAtEpochMillis = nowEpochMillis,
                updatedAtEpochMillis = nowEpochMillis
            ),
            AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = null,
                eventType = "INVENTORY_PRODUCT_LOT_CREATED",
                details = "displayName=${displayName.trim()}; unitCost=$unitCostRupiah; salePrice=$salePriceRupiah",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        runCatching { onLocalMutation("INVENTORY_PRODUCT_CREATED", id) }
        return id
    }

    suspend fun receiveStock(
        actor: AuthenticatedUser,
        productId: Long,
        quantity: Long,
        sourceType: String,
        paymentMethod: String,
        sourceTransactionId: Long?,
        notes: String,
        nowEpochMillis: Long
    ): Long {
        requireManager(actor)
        require(quantity > 0L && nowEpochMillis >= 0L) { "Kuantitas atau waktu pembelian tidak valid." }
        val product = dao.getProduct(productId) ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
        val totalCost = Math.multiplyExact(product.unitCostRupiah, quantity)
        require(totalCost > 0L) { "Total modal pembelian harus lebih dari nol." }
        val movementId = database.withTransaction {
            val method = if (sourceType == "TRANSACTION_PROCEEDS") "HASIL_TRANSAKSI" else paymentMethod
            val movement = dao.receiveStockAuthorized(
                actor.userId,
                actor.role.name,
                productId,
                quantity,
                sourceType,
                sourceTransactionId,
                method,
                sourceReference = sourceTransactionId?.let { "transaction:$it" }.orEmpty(),
                notes = notes.trim(),
                now = nowEpochMillis,
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = null,
                    eventType = "INVENTORY_STOCK_RECEIVED",
                    details = "productId=$productId; quantity=$quantity; totalCost=$totalCost",
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
            val currentProduct = dao.getProduct(productId)
                ?: throw IllegalStateException("Product lot hilang setelah penerimaan stok.")
            financeDao.insertAuthorized(
                FinanceEntryEntity(
                    entryType = "EXPENSE",
                    category = "PEMBELIAN_PERSEDIAAN",
                    amountRupiah = totalCost,
                    paymentMethod = method,
                    description = "Pembelian stok ${currentProduct.displayName} x$quantity" +
                        if (notes.isBlank()) "" else " • ${notes.trim()}",
                    sourceReference = "inventory_movement:$movement" +
                        (sourceTransactionId?.let { ";source_transaction:$it" } ?: ""),
                    status = "POSTED",
                    createdByUserId = actor.userId,
                    createdAtEpochMillis = nowEpochMillis
                ),
                AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = null,
                    eventType = "INVENTORY_PURCHASE_FINANCE_RECORDED",
                    details = "movementId=$movement; amount=$totalCost; source=$sourceType",
                    occurredAtEpochMillis = nowEpochMillis
                ),
                actor.role.name
            )
            movement
        }
        runCatching { onLocalMutation("INVENTORY_STOCK_RECEIVED", movementId) }
        return movementId
    }

    suspend fun adjustStock(
        actor: AuthenticatedUser,
        productId: Long,
        quantityDelta: Long,
        reason: String,
        nowEpochMillis: Long,
        writeOff: Boolean = false
    ): Long {
        requireManager(actor)
        require(quantityDelta != 0L && quantityDelta != Long.MIN_VALUE && nowEpochMillis >= 0L && reason.isNotBlank()) {
            "Jumlah penyesuaian, waktu, dan alasan wajib valid."
        }
        require(!writeOff || quantityDelta < 0L) { "Write-off harus mengurangi stok." }
        val movementId = database.withTransaction {
            val product = dao.getProduct(productId)
                ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
            require(product.active) { "Product lot sudah nonaktif." }
            val writeOffAmount = if (writeOff) {
                Math.multiplyExact(product.unitCostRupiah, kotlin.math.abs(quantityDelta))
            } else 0L
            val id = dao.adjustStockAuthorized(
                actorId = actor.userId,
                actorRole = actor.role.name,
                productId = productId,
                quantityDelta = quantityDelta,
                reason = reason,
                now = nowEpochMillis,
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = productId,
                    eventType = if (writeOff) "INVENTORY_STOCK_WRITEOFF" else "INVENTORY_STOCK_ADJUSTED",
                    details = "delta=$quantityDelta; reason=${reason.trim()}",
                    occurredAtEpochMillis = nowEpochMillis
                ),
                writeOff = writeOff
            )
            if (writeOff) {
                financeDao.insertAuthorized(
                    entry = FinanceEntryEntity(
                        entryType = "STOCK_WRITEOFF",
                        category = "PENYESUAIAN_STOK",
                        amountRupiah = writeOffAmount,
                        paymentMethod = "HASIL_TRANSAKSI",
                        description = "Write-off stok product #$productId: ${reason.trim()}",
                        sourceReference = "inventory_movement:$id",
                        status = "POSTED",
                        createdByUserId = actor.userId,
                        createdAtEpochMillis = nowEpochMillis
                    ),
                    audit = AuditEventEntity(
                        actorUserId = actor.userId,
                        subjectUserId = id,
                        eventType = "INVENTORY_WRITEOFF_EXPENSE_RECORDED",
                        details = "movementId=$id; amount=$writeOffAmount",
                        occurredAtEpochMillis = nowEpochMillis
                    ),
                    actorRole = actor.role.name
                )
            }
            id
        }
        runCatching { onLocalMutation(if (writeOff) "INVENTORY_STOCK_WRITEOFF" else "INVENTORY_STOCK_ADJUSTED", movementId) }
        return movementId
    }

    suspend fun updateSalePrice(actor: AuthenticatedUser, productId: Long, newPrice: Long, nowEpochMillis: Long) {
        requireManager(actor)
        require(newPrice > 0L && nowEpochMillis >= 0L) { "Harga jual atau waktu tidak valid." }
        val changed = dao.updateSalePriceAuthorized(
            actor.userId, actor.role.name, productId, newPrice, nowEpochMillis,
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = productId,
                eventType = "INVENTORY_SALE_PRICE_CHANGED", details = "price=$newPrice",
                occurredAtEpochMillis = nowEpochMillis)
        )
        require(changed) { "Harga jual tidak berhasil diperbarui." }
        runCatching { onLocalMutation("INVENTORY_PRICE_CHANGED", productId) }
    }

    suspend fun setActive(actor: AuthenticatedUser, productId: Long, active: Boolean, nowEpochMillis: Long) {
        requireManager(actor)
        require(nowEpochMillis >= 0L) { "Waktu perubahan status tidak valid." }
        val changed = dao.updateActiveAuthorized(
            actor.userId, actor.role.name, productId, active, nowEpochMillis,
            AuditEventEntity(actorUserId = actor.userId, subjectUserId = productId,
                eventType = "INVENTORY_PRODUCT_STATUS_CHANGED", details = "active=$active",
                occurredAtEpochMillis = nowEpochMillis)
        )
        require(changed) { "Status product lot tidak berhasil diperbarui." }
        runCatching { onLocalMutation("INVENTORY_STATUS_CHANGED", productId) }
    }

    private fun requireManager(actor: AuthenticatedUser) {
        require(isCurrentSession(actor) && actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            "Hanya sesi Admin/Creator aktif yang dapat mengelola stok."
        }
    }
}
