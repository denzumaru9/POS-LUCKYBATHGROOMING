package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class RoomOccupancyRow(
 val roomId: Long,
 val roomCode: String,
 val roomName: String,
 val capacity: Int,
 val occupiedCount: Int
)

@Dao
interface CalendarOccupancyDao {
 @Query("""
  SELECT r.roomId AS roomId, r.roomCode AS roomCode, r.name AS roomName,
         r.capacity AS capacity,
         (SELECT COUNT(*) FROM boarding_stays s WHERE s.roomId = r.roomId AND s.status = 'ACTIVE') AS occupiedCount
  FROM boarding_rooms r WHERE r.active = 1 ORDER BY r.roomCode
 """)
 fun observeCurrentRoomOccupancy(): Flow<List<RoomOccupancyRow>>

 @Query("""
  SELECT * FROM boarding_stays
  WHERE checkInEpochMillis < :rangeEnd AND
        (checkOutEpochMillis IS NULL OR checkOutEpochMillis >= :rangeStart)
  ORDER BY checkInEpochMillis
 """)
 fun observeStaysOverlapping(rangeStart: Long, rangeEnd: Long): Flow<List<BoardingStayEntity>>
}
