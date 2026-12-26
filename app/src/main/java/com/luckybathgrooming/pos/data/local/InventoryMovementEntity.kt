package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "inventory_movements",
    foreignKeys = [
        ForeignKey(entity = InventoryProductEntity::class, parentColumns = ["productId"], childColumns = ["productId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = PosTransactionEntity::class, parentColumns = ["transactionId"], childColumns = ["transactionId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = PosTransactionEntity::class, parentColumns = ["transactionId"], childColumns = ["sourceTransactionId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("productId"), Index("transactionId"), Index("sourceTransactionId"), Index("occurredAtEpochMillis")]
)
data class InventoryMovementEntity(
    @PrimaryKey(autoGenerate = true) val movementId: Long = 0,
    val productId: Long,
    val movementType: String,
    /** Positive for incoming stock and negative for sale outflow. */
    val quantityDelta: Long,
    val unitCostSnapshotRupiah: Long,
    val totalCostSnapshotRupiah: Long,
    val sourceType: String,
    val sourceTransactionId: Long? = null,
    val transactionId: Long? = null,
    val paymentMethod: String = "",
    val sourceReference: String = "",
    val notes: String = "",
    val actorUserId: Long,
    val occurredAtEpochMillis: Long
)
