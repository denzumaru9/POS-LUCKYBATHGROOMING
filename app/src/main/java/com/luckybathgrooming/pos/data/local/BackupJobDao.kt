package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BackupJobDao {
 @Insert(onConflict = OnConflictStrategy.IGNORE)
 suspend fun enqueue(job: BackupJobEntity): Long
 @Query("SELECT * FROM backup_jobs WHERE status IN ('PENDING','RETRY','WAITING_DESTINATION') ORDER BY createdAtEpochMillis")
 fun observePending(): Flow<List<BackupJobEntity>>
 @Query("UPDATE backup_jobs SET status = :status, attemptCount = attemptCount + 1, lastError = :error, updatedAtEpochMillis = :updatedAt, completedAtEpochMillis = :completedAt WHERE stableJobId = :stableId")
 suspend fun updateStatus(stableId: String, status: String, error: String, updatedAt: Long, completedAt: Long?): Int
 @Query("SELECT * FROM backup_jobs WHERE stableJobId = :stableId LIMIT 1")
 suspend fun getById(stableId: String): BackupJobEntity?
 @Query("SELECT * FROM backup_jobs ORDER BY createdAtEpochMillis DESC LIMIT 30")
 fun observeRecent(): Flow<List<BackupJobEntity>>
}
