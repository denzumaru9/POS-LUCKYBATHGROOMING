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

data class CalendarStayRow(
 val stayId: Long,
 val customerName: String,
 val catName: String,
 val roomCode: String?,
 val boardingClass: String,
 val checkInEpochMillis: Long,
 val checkOutEpochMillis: Long?,
 val status: String,
 val dailyRateSnapshotRupiah: Long,
 val totalAmountSnapshotRupiah: Long?
)

data class CalendarReservationRow(
 val reservationId: Long,
 val customerName: String,
 val catName: String,
 val roomCode: String,
 val boardingClass: String,
 val startAtEpochMillis: Long,
 val endAtEpochMillis: Long,
 val status: String,
 val dailyRateSnapshotRupiah: Long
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

 @Query("""
  SELECT s.stayId AS stayId, cu.name AS customerName, c.name AS catName,
         r.roomCode AS roomCode, s.boardingClass AS boardingClass,
         s.checkInEpochMillis AS checkInEpochMillis,
         s.checkOutEpochMillis AS checkOutEpochMillis, s.status AS status,
         s.dailyRateSnapshotRupiah AS dailyRateSnapshotRupiah,
         s.totalAmountSnapshotRupiah AS totalAmountSnapshotRupiah
  FROM boarding_stays s
  INNER JOIN customers cu ON cu.customerId = s.customerId
  INNER JOIN cats c ON c.catId = s.catId
  LEFT JOIN boarding_rooms r ON r.roomId = s.roomId
  WHERE s.checkInEpochMillis < :rangeEnd
    AND (s.checkOutEpochMillis IS NULL OR s.checkOutEpochMillis >= :rangeStart)
  ORDER BY s.checkInEpochMillis, s.stayId
 """)
 fun observeCalendarStays(rangeStart: Long, rangeEnd: Long): Flow<List<CalendarStayRow>>

 @Query("""
  SELECT b.reservationId AS reservationId, cu.name AS customerName, c.name AS catName,
         r.roomCode AS roomCode, b.boardingClass AS boardingClass,
         b.startAtEpochMillis AS startAtEpochMillis, b.endAtEpochMillis AS endAtEpochMillis,
         b.status AS status, b.dailyRateSnapshotRupiah AS dailyRateSnapshotRupiah
  FROM boarding_reservations b
  INNER JOIN customers cu ON cu.customerId = b.customerId
  INNER JOIN cats c ON c.catId = b.catId
  INNER JOIN boarding_rooms r ON r.roomId = b.roomId
  WHERE b.status = 'BOOKED'
    AND b.startAtEpochMillis < :rangeEnd
    AND b.endAtEpochMillis > :rangeStart
  ORDER BY b.startAtEpochMillis, b.reservationId
 """)
 fun observeCalendarReservations(rangeStart: Long, rangeEnd: Long): Flow<List<CalendarReservationRow>>
}
