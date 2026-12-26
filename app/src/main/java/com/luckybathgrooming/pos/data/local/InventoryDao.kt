package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class InventoryFundingTransaction(val transactionId: Long, val transactionCode: String, val totalAmount: Long, val receivedAmount: Long, val unallocatedAmount: Long)

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_products WHERE active = 1 AND stockQuantity > 0 ORDER BY displayName COLLATE NOCASE, productId")
    fun observeAvailableProducts(): Flow<List<InventoryProductEntity>>

    @Query("SELECT * FROM inventory_products ORDER BY displayName COLLATE NOCASE, unitCostRupiah, productId")
    fun observeAllProducts(): Flow<List<InventoryProductEntity>>

    @Query("SELECT * FROM inventory_movements ORDER BY occurredAtEpochMillis DESC, movementId DESC LIMIT 500")
    fun observeRecentMovements(): Flow<List<InventoryMovementEntity>>

    @Query("""
        SELECT t.transactionId AS transactionId, t.transactionCode AS transactionCode,
               t.totalAmount AS totalAmount,
               COALESCE((SELECT SUM(p.amount) FROM transaction_payments p WHERE p.transactionId = t.transactionId), 0)
                 - COALESCE((SELECT SUM(r.amountRupiah) FROM transaction_refunds r WHERE r.transactionId = t.transactionId), 0) AS receivedAmount,
               COALESCE((SELECT SUM(p.amount) FROM transaction_payments p WHERE p.transactionId = t.transactionId), 0)
                 - COALESCE((SELECT SUM(r.amountRupiah) FROM transaction_refunds r WHERE r.transactionId = t.transactionId), 0)
                 - COALESCE((
                   SELECT SUM(m.totalCostSnapshotRupiah) FROM inventory_movements m
                   WHERE m.sourceTransactionId = t.transactionId
                     AND m.sourceType = 'TRANSACTION_PROCEEDS' AND m.movementType = 'PURCHASE_IN'
               ), 0) AS unallocatedAmount
        FROM pos_transactions t
        WHERE t.status != 'CANCELLED'
        GROUP BY t.transactionId
        HAVING unallocatedAmount > 0
        ORDER BY t.createdAtEpochMillis DESC
    """)
    fun observeFundingTransactions(): Flow<List<InventoryFundingTransaction>>

    @Query("SELECT * FROM inventory_products WHERE productId = :productId LIMIT 1")
    suspend fun getProduct(productId: Long): InventoryProductEntity?

    @Query("SELECT productId FROM inventory_products WHERE active = 1 AND displayName = :displayName COLLATE NOCASE AND unit = :unit COLLATE NOCASE AND unitCostRupiah = :unitCost LIMIT 1")
    suspend fun findMatchingActiveLot(displayName: String, unit: String, unitCost: Long): Long?

    @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :userId AND active = 1 AND role = :role")
    suspend fun activeActorCount(userId: Long, role: String): Int

    @Query("SELECT COUNT(*) FROM pos_transactions WHERE transactionId = :transactionId AND status != 'CANCELLED'")
    suspend fun activeTransactionCount(transactionId: Long): Int

    @Query("SELECT COUNT(*) FROM pos_transactions WHERE transactionId = :transactionId AND status = 'CANCELLED'")
    suspend fun cancelledTransactionCount(transactionId: Long): Int

    @Query("SELECT COUNT(*) FROM inventory_movements WHERE transactionId = :transactionId AND productId = :productId AND movementType = 'SALE_REVERSAL_IN'")
    suspend fun reversalMovementCount(transactionId: Long, productId: Long): Int

    @Query("""
        SELECT COALESCE(SUM(p.amount), 0) - COALESCE((
            SELECT SUM(r.amountRupiah) FROM transaction_refunds r WHERE r.transactionId = :transactionId
        ), 0)
        FROM transaction_payments p WHERE p.transactionId = :transactionId
    """)
    suspend fun receivedAmountForTransaction(transactionId: Long): Long

    @Query("SELECT COALESCE(SUM(totalCostSnapshotRupiah), 0) FROM inventory_movements WHERE sourceTransactionId = :transactionId AND sourceType = 'TRANSACTION_PROCEEDS' AND movementType = 'PURCHASE_IN'")
    suspend fun alreadyAllocatedProceeds(transactionId: Long): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProduct(product: InventoryProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMovement(movement: InventoryMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAudit(event: AuditEventEntity): Long

    @Query("UPDATE inventory_products SET stockQuantity = :newQuantity, updatedAtEpochMillis = :now WHERE productId = :productId AND active = 1")
    suspend fun setStock(productId: Long, newQuantity: Long, now: Long): Int

    @Query("UPDATE inventory_products SET stockQuantity = :newQuantity, updatedAtEpochMillis = :now WHERE productId = :productId")
    suspend fun restoreStockQuantity(productId: Long, newQuantity: Long, now: Long): Int

    @Query("UPDATE inventory_products SET salePriceRupiah = :price, updatedAtEpochMillis = :now WHERE productId = :productId AND active = 1")
    suspend fun updateSalePrice(productId: Long, price: Long, now: Long): Int

    @Query("UPDATE inventory_products SET active = :active, updatedAtEpochMillis = :now WHERE productId = :productId")
    suspend fun updateActive(productId: Long, active: Boolean, now: Long): Int

    @Transaction
    suspend fun createProductLotAuthorized(
        actorId: Long,
        actorRole: String,
        product: InventoryProductEntity,
        audit: AuditEventEntity
    ): Long {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat membuat product lot." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(product.displayName.isNotBlank() && product.displayName.trim().length <= 120) { "Nama produk wajib diisi (maksimal 120 karakter)." }
        require(product.unit.isNotBlank() && product.unit.trim().length <= 24) { "Satuan produk wajib diisi (maksimal 24 karakter)." }
        require(product.unitCostRupiah > 0L && product.salePriceRupiah > 0L && product.stockQuantity == 0L) {
            "Harga modal/harga jual tidak valid atau stok awal harus masuk melalui penerimaan stok."
        }
        require(audit.actorUserId == actorId) { "Aktor audit tidak sesuai." }
        require(findMatchingActiveLot(product.displayName.trim(), product.unit.trim(), product.unitCostRupiah) == null) {
            "Product lot dengan nama, satuan, dan harga modal sama sudah ada. Tambahkan stok ke product ID tersebut; harga modal berbeda harus memakai ID baru."
        }
        val id = insertProduct(product.copy(displayName = product.displayName.trim(), unit = product.unit.trim()))
        insertAudit(audit.copy(subjectUserId = id, details = "productId=$id; unitCost=${product.unitCostRupiah}; salePrice=${product.salePriceRupiah}"))
        return id
    }

    @Transaction
    suspend fun receiveStockAuthorized(
        actorId: Long,
        actorRole: String,
        productId: Long,
        quantity: Long,
        sourceType: String,
        sourceTransactionId: Long?,
        paymentMethod: String,
        sourceReference: String,
        notes: String,
        now: Long,
        audit: AuditEventEntity
    ): Long {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat mencatat pembelian stok." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(quantity > 0L && now >= 0L) { "Kuantitas atau waktu pembelian tidak valid." }
        require(sourceType in setOf("CASH", "TRANSACTION_PROCEEDS")) { "Sumber dana pembelian tidak valid." }
        require(sourceReference.length <= 120 && notes.length <= 300) { "Referensi atau catatan terlalu panjang." }
        require(audit.actorUserId == actorId) { "Aktor audit tidak sesuai." }
        if (sourceType == "TRANSACTION_PROCEEDS") {
            require(sourceTransactionId != null && activeTransactionCount(sourceTransactionId) == 1) {
                "Pilih transaksi sumber yang masih valid."
            }
            require(paymentMethod == "HASIL_TRANSAKSI") { "Metode sumber hasil transaksi tidak valid." }
        } else {
            require(sourceTransactionId == null && paymentMethod in setOf("TUNAI", "TRANSFER", "QRIS")) {
                "Metode pembayaran pembelian tunai tidak valid."
            }
        }
        val product = getProduct(productId) ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
        require(product.active) { "Product lot sudah nonaktif." }
        val newStock = Math.addExact(product.stockQuantity, quantity)
        val totalCost = Math.multiplyExact(product.unitCostRupiah, quantity)
        require(totalCost > 0L) { "Nilai modal stok harus lebih dari nol." }
        if (sourceType == "TRANSACTION_PROCEEDS") {
            val sourceId = sourceTransactionId!!
            val received = receivedAmountForTransaction(sourceId)
            val allocated = alreadyAllocatedProceeds(sourceId)
            val remaining = (received - allocated).coerceAtLeast(0L)
            require(totalCost <= remaining) {
                "Nilai pembelian melebihi penerimaan pembayaran yang belum dialokasikan dari transaksi sumber."
            }
        }
        require(setStock(productId, newStock, now) == 1) { "Stok gagal diperbarui." }
        val movementId = insertMovement(
            InventoryMovementEntity(
                productId = productId,
                movementType = "PURCHASE_IN",
                quantityDelta = quantity,
                unitCostSnapshotRupiah = product.unitCostRupiah,
                totalCostSnapshotRupiah = totalCost,
                sourceType = sourceType,
                sourceTransactionId = sourceTransactionId,
                paymentMethod = paymentMethod,
                sourceReference = sourceReference.trim(),
                notes = notes.trim(),
                actorUserId = actorId,
                occurredAtEpochMillis = now
            )
        )
        insertAudit(audit.copy(subjectUserId = movementId,
            details = "purchaseMovement=$movementId; productId=$productId; qty=$quantity; total=$totalCost; source=$sourceType"))
        movementId
    }

    @Transaction
    suspend fun adjustStockAuthorized(
        actorId: Long,
        actorRole: String,
        productId: Long,
        quantityDelta: Long,
        reason: String,
        now: Long,
        audit: AuditEventEntity,
        writeOff: Boolean = false
    ): Long {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat menyesuaikan stok." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(quantityDelta != 0L && quantityDelta != Long.MIN_VALUE && now >= 0L && (!writeOff || quantityDelta < 0L)) {
            "Jumlah penyesuaian/write-off atau waktu tidak valid."
        }
        require(reason.isNotBlank() && reason.trim().length <= 300) { "Alasan penyesuaian wajib diisi (maksimal 300 karakter)." }
        require(audit.actorUserId == actorId) { "Aktor audit tidak sesuai." }
        val product = getProduct(productId) ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
        require(product.active) { "Product lot sudah nonaktif." }
        val newStock = Math.addExact(product.stockQuantity, quantityDelta)
        require(newStock >= 0L) { "Penyesuaian tidak boleh membuat stok menjadi negatif." }
        val absoluteQuantity = kotlin.math.abs(quantityDelta)
        val totalCost = Math.multiplyExact(product.unitCostRupiah, absoluteQuantity)
        require(totalCost > 0L) { "Nilai modal penyesuaian tidak valid." }
        require(setStock(productId, newStock, now) == 1) { "Stok gagal diperbarui." }
        val movementType = when {
            writeOff -> "WRITEOFF_OUT"
            quantityDelta > 0L -> "ADJUSTMENT_IN"
            else -> "ADJUSTMENT_OUT"
        }
        val movementId = insertMovement(
            InventoryMovementEntity(
                productId = productId,
                movementType = movementType,
                quantityDelta = quantityDelta,
                unitCostSnapshotRupiah = product.unitCostRupiah,
                totalCostSnapshotRupiah = totalCost,
                sourceType = if (writeOff) "STOCK_WRITEOFF" else "MANUAL_ADJUSTMENT",
                sourceReference = if (writeOff) "stock_writeoff" else "manual_adjustment",
                notes = reason.trim(),
                actorUserId = actorId,
                occurredAtEpochMillis = now
            )
        )
        insertAudit(audit.copy(
            subjectUserId = movementId,
            details = "movementId=$movementId; productId=$productId; delta=$quantityDelta; reason=${reason.trim()}"
        ))
        movementId
    }

    @Transaction
    suspend fun consumeForSaleAuthorized(
        actorId: Long,
        actorRole: String,
        productId: Long,
        quantity: Long,
        salePriceSnapshot: Long,
        transactionId: Long,
        now: Long,
        audit: AuditEventEntity
    ): Long {
        require(actorRole in setOf("ADMIN", "CREATOR", "KASIR")) { "Role tidak diizinkan menjual stok." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi petugas tidak aktif." }
        require(quantity > 0L && salePriceSnapshot > 0L && transactionId > 0L && now >= 0L) {
            "Rincian penjualan stok tidak valid."
        }
        require(audit.actorUserId == actorId) { "Aktor audit tidak sesuai." }
        require(activeTransactionCount(transactionId) == 1) { "Transaksi penjualan tidak ditemukan atau dibatalkan." }
        val product = getProduct(productId) ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
        require(product.active && product.salePriceRupiah == salePriceSnapshot) {
            "Harga produk berubah atau product lot sudah nonaktif. Muat ulang pilihan barang."
        }
        require(product.stockQuantity >= quantity) { "Stok ${product.displayName} tidak mencukupi." }
        val newStock = Math.subtractExact(product.stockQuantity, quantity)
        val totalCost = Math.multiplyExact(product.unitCostRupiah, quantity)
        require(setStock(productId, newStock, now) == 1) { "Stok gagal dikurangi." }
        insertMovement(
            InventoryMovementEntity(
                productId = productId,
                movementType = "SALE_OUT",
                quantityDelta = -quantity,
                unitCostSnapshotRupiah = product.unitCostRupiah,
                totalCostSnapshotRupiah = totalCost,
                sourceType = "POS_SALE",
                transactionId = transactionId,
                sourceReference = "transaction:$transactionId",
                actorUserId = actorId,
                occurredAtEpochMillis = now
            )
        )
        insertAudit(audit.copy(subjectUserId = transactionId,
            details = "productId=$productId; qty=$quantity; unitCost=${product.unitCostRupiah}; totalCost=$totalCost"))
        totalCost
    }

    @Transaction
    suspend fun restoreCancelledSaleAuthorized(
        actorId: Long,
        actorRole: String,
        productId: Long,
        quantity: Long,
        unitCostSnapshotRupiah: Long,
        transactionId: Long,
        now: Long,
        audit: AuditEventEntity
    ): Long {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat memulihkan stok bill batal." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(cancelledTransactionCount(transactionId) == 1) { "Bill belum berstatus batal." }
        require(quantity > 0L && unitCostSnapshotRupiah > 0L && now >= 0L) { "Rincian reversal stok tidak valid." }
        require(audit.actorUserId == actorId) { "Aktor audit tidak sesuai." }
        require(reversalMovementCount(transactionId, productId) == 0) {
            "Reversal stok untuk product ID ini pada bill tersebut sudah pernah dicatat."
        }
        val product = getProduct(productId) ?: throw IllegalArgumentException("Product lot tidak ditemukan.")
        require(product.unitCostRupiah == unitCostSnapshotRupiah) {
            "Snapshot modal product lot tidak cocok dengan master."
        }
        val newStock = Math.addExact(product.stockQuantity, quantity)
        val totalCost = Math.multiplyExact(unitCostSnapshotRupiah, quantity)
        require(restoreStockQuantity(productId, newStock, now) == 1) { "Stok gagal dipulihkan." }
        val movementId = insertMovement(
            InventoryMovementEntity(
                productId = productId,
                movementType = "SALE_REVERSAL_IN",
                quantityDelta = quantity,
                unitCostSnapshotRupiah = unitCostSnapshotRupiah,
                totalCostSnapshotRupiah = totalCost,
                sourceType = "CANCELLED_POS_SALE",
                transactionId = transactionId,
                sourceReference = "cancelled_transaction:$transactionId",
                notes = "Pemulihan stok bill tanpa pembayaran",
                actorUserId = actorId,
                occurredAtEpochMillis = now
            )
        )
        insertAudit(audit.copy(
            subjectUserId = transactionId,
            details = "reversalMovement=$movementId; productId=$productId; qty=$quantity; totalCost=$totalCost"
        ))
        movementId
    }

    @Transaction
    suspend fun updateSalePriceAuthorized(
        actorId: Long,
        actorRole: String,
        productId: Long,
        newPrice: Long,
        now: Long,
        audit: AuditEventEntity
    ): Boolean {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat mengubah harga jual." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(newPrice > 0L && now >= 0L) { "Harga jual tidak valid." }
        require(audit.actorUserId == actorId) { "Aktor audit tidak sesuai." }
        val changed = updateSalePrice(productId, newPrice, now)
        if (changed == 1) insertAudit(audit.copy(subjectUserId = productId, details = "newSalePrice=$newPrice"))
        return changed == 1
    }

    @Transaction
    suspend fun updateActiveAuthorized(
        actorId: Long,
        actorRole: String,
        productId: Long,
        active: Boolean,
        now: Long,
        audit: AuditEventEntity
    ): Boolean {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat mengubah status produk." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(now >= 0L && audit.actorUserId == actorId) { "Waktu atau aktor audit tidak valid." }
        val changed = updateActive(productId, active, now)
        if (changed == 1) insertAudit(audit.copy(subjectUserId = productId, details = "active=$active"))
        return changed == 1
    }
}
