package com.luckybathgrooming.pos.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_lines",
    foreignKeys = [
        ForeignKey(
            entity = PosTransactionEntity::class,
            parentColumns = ["transactionId"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CatEntity::class,
            parentColumns = ["catId"],
            childColumns = ["catId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = InventoryProductEntity::class,
            parentColumns = ["productId"],
            childColumns = ["inventoryProductId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("transactionId"), Index("catId"), Index("inventoryProductId")]
)
data class TransactionLineEntity(
    @PrimaryKey(autoGenerate = true) val lineId: Long = 0,
    val transactionId: Long,
    val category: String,
    val itemNameSnapshot: String,
    @ColumnInfo(defaultValue = "''") val itemCodeSnapshot: String = "",
    @ColumnInfo(defaultValue = "''") val unitSnapshot: String = "",
    val quantity: Int,
    val unitPriceSnapshot: Long,
    val lineTotalSnapshot: Long,
    val catId: Long?,
    val catNameSnapshot: String?,
    /** Source catalog identity; nullable for legacy/manual historical rows. */
    val catalogItemId: Long? = null,
    /** Immutable transaction-time HPP eligibility snapshot; legacy/manual lines default excluded. */
    val hppEligibleSnapshot: Boolean = false,
    /** Rate, eligible base and exact numerator are frozen at bill creation. */
    @ColumnInfo(defaultValue = "0") val hppRateSnapshot: Int = 0,
    @ColumnInfo(defaultValue = "0") val hppBasisSnapshot: Long = 0L,
    @ColumnInfo(defaultValue = "0") val hppAmountNumeratorSnapshot: Long = 0L,
    val inventoryProductId: Long? = null,
    @ColumnInfo(defaultValue = "0") val inventoryUnitCostSnapshotRupiah: Long = 0L
)
