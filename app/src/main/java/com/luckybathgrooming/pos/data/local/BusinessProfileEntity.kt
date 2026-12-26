package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val profileId: Long = 1L,
    val businessName: String,
    val address: String,
    val phone: String,
    val email: String,
    val bankAccount: String,
    val receiptFooter: String,
    val updatedByUserId: Long? = null,
    val updatedAtEpochMillis: Long
)
