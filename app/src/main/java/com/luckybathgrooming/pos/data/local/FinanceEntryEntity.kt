package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Immutable local cash-ledger event. POS receipts remain sourced from transaction_payments. */
@Entity(
    tableName = "finance_entries",
    indices = [Index("status"), Index("createdAtEpochMillis"), Index("createdByUserId")]
)
data class FinanceEntryEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0,
    val entryType: String,
    val category: String,
    val amountRupiah: Long,
    val paymentMethod: String,
    val description: String,
    val sourceReference: String,
    val status: String,
    val createdByUserId: Long,
    val approvedByUserId: Long? = null,
    val createdAtEpochMillis: Long,
    val approvedAtEpochMillis: Long? = null
)
