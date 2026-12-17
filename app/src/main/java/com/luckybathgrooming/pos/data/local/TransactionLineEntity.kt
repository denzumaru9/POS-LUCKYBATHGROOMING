package com.luckybathgrooming.pos.data.local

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
        )
    ],
    indices = [Index("transactionId"), Index("catId")]
)
data class TransactionLineEntity(
    @PrimaryKey(autoGenerate = true) val lineId: Long = 0,
    val transactionId: Long,
    val category: String,
    val itemNameSnapshot: String,
    val quantity: Int,
    val unitPriceSnapshot: Long,
    val lineTotalSnapshot: Long,
    val catId: Long?,
    val catNameSnapshot: String?,
    /** Source catalog identity; nullable for legacy/manual historical rows. */
    val catalogItemId: Long? = null,
    /** Immutable transaction-time HPP eligibility snapshot; legacy/manual lines default excluded. */
    val hppEligibleSnapshot: Boolean = false
)
