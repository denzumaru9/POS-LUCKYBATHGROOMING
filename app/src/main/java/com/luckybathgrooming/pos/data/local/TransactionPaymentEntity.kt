package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_payments",
    foreignKeys = [
        ForeignKey(
            entity = PosTransactionEntity::class,
            parentColumns = ["transactionId"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("transactionId")]
)
data class TransactionPaymentEntity(
    @PrimaryKey(autoGenerate = true) val paymentId: Long = 0,
    val transactionId: Long,
    val amount: Long,
    val method: String,
    val receivedAtEpochMillis: Long,
    val reference: String = "",
    val recordedByUserId: Long? = null
)
