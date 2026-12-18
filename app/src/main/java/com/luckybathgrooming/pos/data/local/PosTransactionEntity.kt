package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pos_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["customerId"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("customerId"), Index(value = ["transactionCode"], unique = true)]
)
data class PosTransactionEntity(
    @PrimaryKey(autoGenerate = true) val transactionId: Long = 0,
    val transactionCode: String,
    val customerId: Long,
    val customerNameSnapshot: String,
    val customerPhoneSnapshot: String,
    val createdAtEpochMillis: Long,
    val subtotal: Long,
    val totalAmount: Long,
    val status: String
)
