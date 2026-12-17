package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface AuditEventDao {
    @Insert
    suspend fun insert(event: AuditEventEntity): Long

    @Query("SELECT * FROM audit_events ORDER BY occurredAtEpochMillis DESC, eventId DESC LIMIT :limit")
    suspend fun latest(limit: Int = 200): List<AuditEventEntity>

    @Query("SELECT COUNT(*) FROM audit_events")
    suspend fun count(): Int
}
