package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_refunds",
    foreignKeys = [
        ForeignKey(
            entity = PosTransactionEntity::class,
            parentColumns = ["transactionId"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("transactionId"), Index("occurredAtEpochMillis")]
)
data class TransactionRefundEntity(
    @PrimaryKey(autoGenerate = true) val refundId: Long = 0,
    val transactionId: Long,
    val amountRupiah: Long,
    val method: String,
    val reference: String = "",
    val reason: String,
    val approvedByUserId: Long,
    val occurredAtEpochMillis: Long
)
