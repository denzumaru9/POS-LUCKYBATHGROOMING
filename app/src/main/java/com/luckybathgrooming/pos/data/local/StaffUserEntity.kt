package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "staff_users",
    indices = [Index(value = ["username"], unique = true)]
)
data class StaffUserEntity(
    @PrimaryKey(autoGenerate = true) val userId: Long = 0,
    val displayName: String,
    val username: String,
    val role: String,
    val passwordSalt: String,
    val passwordHash: String,
    val active: Boolean = true,
    val failedAttempts: Int = 0,
    val lockedUntilEpochMillis: Long = 0,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
