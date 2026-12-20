package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_refund_requests",
    foreignKeys = [
        ForeignKey(
            entity = PosTransactionEntity::class,
            parentColumns = ["transactionId"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("transactionId"), Index("status"), Index("requestedByUserId")]
)
data class TransactionRefundRequestEntity(
    @PrimaryKey(autoGenerate = true) val requestId: Long = 0,
    val transactionId: Long,
    val requestedAmountRupiah: Long,
    val method: String,
    val reference: String = "",
    val reason: String,
    val cancelBillAfterApproval: Boolean = false,
    val requestedByUserId: Long,
    val status: String = "PENDING",
    val requestedAtEpochMillis: Long,
    val decidedByUserId: Long? = null,
    val decidedAtEpochMillis: Long? = null,
    val decisionReason: String = ""
)
