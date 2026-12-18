package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "backup_jobs", indices = [Index("status"), Index("updatedAtEpochMillis")])
data class BackupJobEntity(
 @PrimaryKey val stableJobId: String,
 val destinationUri: String,
 val status: String,
 val attemptCount: Int,
 val lastError: String,
 val createdAtEpochMillis: Long,
 val updatedAtEpochMillis: Long,
 val completedAtEpochMillis: Long? = null
)
