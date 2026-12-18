package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BoardingRoomDao {
    @Query("SELECT * FROM boarding_rooms ORDER BY active DESC, roomCode")
    fun observeAll(): Flow<List<BoardingRoomEntity>>

    @Query("SELECT * FROM boarding_rooms WHERE active = 1 ORDER BY roomCode")
    fun observeActive(): Flow<List<BoardingRoomEntity>>

    @Query("SELECT * FROM boarding_rooms WHERE roomId = :roomId LIMIT 1")
    suspend fun getById(roomId: Long): BoardingRoomEntity?

    @Query("SELECT * FROM boarding_rooms WHERE roomCode = :roomCode AND roomId != :excludeRoomId LIMIT 1")
    suspend fun findDuplicateCode(roomCode: String, excludeRoomId: Long): BoardingRoomEntity?

    @Query("SELECT COUNT(*) FROM boarding_stays WHERE roomId = :roomId AND status = 'ACTIVE'")
    suspend fun countActiveStays(roomId: Long): Int

    @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :actorId AND active = 1 AND role = :expectedRole AND role IN ('ADMIN','CREATOR')")
    suspend fun countActiveManager(actorId: Long, expectedRole: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(room: BoardingRoomEntity): Long

    @Update
    suspend fun update(room: BoardingRoomEntity): Int

    @Query("UPDATE boarding_rooms SET active = 0, updatedAtEpochMillis = :now, updatedByUserId = :actorId WHERE roomId = :roomId AND active = 1")
    suspend fun deactivate(roomId: Long, actorId: Long, now: Long): Int

    @Insert
    suspend fun insertAudit(event: AuditEventEntity): Long

    @Transaction
    suspend fun saveAuthorized(
        actorId: Long,
        expectedRole: String,
        room: BoardingRoomEntity,
        audit: AuditEventEntity
    ): Long {
        val existing = room.roomId.takeIf { it > 0L }?.let { getById(it) }
        val denied = (room.roomId > 0L && existing == null) ||
            countActiveManager(actorId, expectedRole) != 1 ||
            findDuplicateCode(room.roomCode, room.roomId) != null ||
            (existing != null && room.capacity < countActiveStays(room.roomId))
        if (denied) {
            insertAudit(audit.copy(actorUserId = actorId, eventType = "BOARDING_ROOM_SAVE_DENIED",
                details = "roomId=${room.roomId}; code=${room.roomCode}; capacity=${room.capacity}".take(240)))
            return -1L
        }
        val id = if (existing == null) insert(room) else {
            if (update(room.copy(createdAtEpochMillis = existing.createdAtEpochMillis)) == 1) room.roomId else -1L
        }
        if (id > 0L) insertAudit(audit.copy(details =
            "roomId=${id}; code=${room.roomCode}; capacity=${room.capacity}; active=${room.active}".take(240)))
        return id
    }

    @Transaction
    suspend fun deactivateAuthorized(
        actorId: Long,
        expectedRole: String,
        roomId: Long,
        now: Long,
        audit: AuditEventEntity
    ): Boolean {
        val occupied = countActiveStays(roomId) > 0
        if (countActiveManager(actorId, expectedRole) != 1 || occupied ||
            deactivate(roomId, actorId, now) != 1
        ) {
            insertAudit(audit.copy(actorUserId = actorId, eventType = "BOARDING_ROOM_DEACTIVATE_DENIED",
                details = "roomId=${roomId}; occupied=${occupied}"))
            return false
        }
        insertAudit(audit.copy(details = "roomId=${roomId}; active=false"))
        return true
    }
}
