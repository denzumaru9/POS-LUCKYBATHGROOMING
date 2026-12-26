package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BoardingReservationDao {
    @Query("SELECT * FROM boarding_reservations ORDER BY startAtEpochMillis")
    fun observeAll(): Flow<List<BoardingReservationEntity>>

    @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :actorId AND active = 1 AND role = :expectedRole AND role IN ('CREATOR','ADMIN','KASIR')")
    suspend fun countActiveOperator(actorId: Long, expectedRole: String): Int

    @Query("SELECT customerId FROM cats WHERE catId = :catId LIMIT 1")
    suspend fun getCatOwnerId(catId: Long): Long?

    @Query("SELECT * FROM boarding_rooms WHERE roomId = :roomId AND active = 1 LIMIT 1")
    suspend fun getActiveRoom(roomId: Long): BoardingRoomEntity?

    @Query("""
        SELECT COUNT(*) FROM boarding_reservations
        WHERE roomId = :roomId AND status = 'BOOKED'
          AND startAtEpochMillis < :endAt AND endAtEpochMillis > :startAt
    """)
    suspend fun countOverlappingBookings(roomId: Long, startAt: Long, endAt: Long): Int

    @Query("""
        SELECT COUNT(*) FROM boarding_stays
        WHERE roomId = :roomId AND status = 'ACTIVE'
          AND checkInEpochMillis < :endAt
          AND (checkOutEpochMillis IS NULL OR checkOutEpochMillis > :startAt)
    """)
    suspend fun countOverlappingActiveStays(roomId: Long, startAt: Long, endAt: Long): Int

    @Query("""
        SELECT COUNT(*) FROM boarding_reservations
        WHERE catId = :catId AND status = 'BOOKED'
          AND startAtEpochMillis < :endAt AND endAtEpochMillis > :startAt
    """)
    suspend fun countCatBookingConflicts(catId: Long, startAt: Long, endAt: Long): Int

    @Query("""
        SELECT COUNT(*) FROM boarding_stays
        WHERE catId = :catId AND status = 'ACTIVE'
          AND checkInEpochMillis < :endAt
          AND (checkOutEpochMillis IS NULL OR checkOutEpochMillis > :startAt)
    """)
    suspend fun countCatStayConflicts(catId: Long, startAt: Long, endAt: Long): Int


    @Query("""
        SELECT COUNT(*) FROM boarding_reservations
        WHERE roomId = :roomId AND reservationId != :excludeId AND status = 'BOOKED'
          AND startAtEpochMillis < :endAt AND endAtEpochMillis > :startAt
    """)
    suspend fun countOtherOverlappingBookings(roomId: Long, excludeId: Long, startAt: Long, endAt: Long): Int

    @Query("""
        SELECT COUNT(*) FROM boarding_reservations
        WHERE catId = :catId AND reservationId != :excludeId AND status = 'BOOKED'
          AND startAtEpochMillis < :endAt AND endAtEpochMillis > :startAt
    """)
    suspend fun countOtherCatBookingConflicts(catId: Long, excludeId: Long, startAt: Long, endAt: Long): Int

    @Query("UPDATE boarding_reservations SET startAtEpochMillis = :startAt, endAtEpochMillis = :endAt WHERE reservationId = :id AND status = 'BOOKED'")
    suspend fun updateReservationDates(id: Long, startAt: Long, endAt: Long): Int

    @Transaction
    suspend fun rescheduleAuthorized(
        actorId: Long,
        expectedRole: String,
        reservationId: Long,
        newStartAt: Long,
        newEndAt: Long,
        previousTotalRupiah: Long,
        newTotalRupiah: Long,
        differenceRupiah: Long,
        audit: AuditEventEntity
    ): Boolean {
        val reservation = getById(reservationId)
        val room = reservation?.let { getActiveRoom(it.roomId) }
        val occupied = reservation?.let {
            countOtherOverlappingBookings(it.roomId, reservationId, newStartAt, newEndAt) +
                countOverlappingActiveStays(it.roomId, newStartAt, newEndAt)
        } ?: 0
        val catBookingConflict = reservation?.let {
            countOtherCatBookingConflicts(it.catId, reservationId, newStartAt, newEndAt) > 0
        } ?: true
        val catStayConflict = reservation?.let {
            countCatStayConflicts(it.catId, newStartAt, newEndAt) > 0
        } ?: true
        val denied = expectedRole !in setOf("ADMIN", "CREATOR") ||
            countActiveOperator(actorId, expectedRole) != 1 ||
            reservation?.status != "BOOKED" ||
            room == null ||
            occupied >= (room?.capacity ?: 0) ||
            catBookingConflict ||
            catStayConflict
        if (denied || updateReservationDates(reservationId, newStartAt, newEndAt) != 1) {
            insertAudit(audit.copy(actorUserId = actorId, eventType = "BOARDING_RESCHEDULE_DENIED",
                details = "reservationId=$reservationId; start=$newStartAt; end=$newEndAt".take(240)))
            return false
        }
        insertAudit(audit.copy(details = "reservationId=$reservationId; start=$newStartAt; end=$newEndAt; previousTotal=$previousTotalRupiah; newTotal=$newTotalRupiah; delta=$differenceRupiah".take(240)))
        return true
    }

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reservation: BoardingReservationEntity): Long

    @Query("SELECT * FROM boarding_reservations WHERE reservationId = :id LIMIT 1")
    suspend fun getById(id: Long): BoardingReservationEntity?

    @Query("UPDATE boarding_reservations SET status = 'CANCELLED' WHERE reservationId = :id AND status = 'BOOKED'")
    suspend fun cancel(id: Long): Int

    @Query("UPDATE boarding_reservations SET status = 'CHECKED_IN', linkedStayId = :stayId WHERE reservationId = :id AND status = 'BOOKED'")
    suspend fun markCheckedIn(id: Long, stayId: Long): Int

    @Insert
    suspend fun insertAudit(event: AuditEventEntity): Long

    @Transaction
    suspend fun createAuthorized(
        actorId: Long,
        expectedRole: String,
        reservation: BoardingReservationEntity,
        audit: AuditEventEntity
    ): Long {
        val room = getActiveRoom(reservation.roomId)
        val occupied = countOverlappingBookings(reservation.roomId, reservation.startAtEpochMillis, reservation.endAtEpochMillis) +
            countOverlappingActiveStays(reservation.roomId, reservation.startAtEpochMillis, reservation.endAtEpochMillis)
        val denied = countActiveOperator(actorId, expectedRole) != 1 ||
            getCatOwnerId(reservation.catId) != reservation.customerId ||
            room == null ||
            occupied >= (room?.capacity ?: 0) ||
            countCatBookingConflicts(reservation.catId, reservation.startAtEpochMillis, reservation.endAtEpochMillis) > 0 ||
            countCatStayConflicts(reservation.catId, reservation.startAtEpochMillis, reservation.endAtEpochMillis) > 0
        if (denied) {
            insertAudit(audit.copy(actorUserId = actorId, eventType = "BOARDING_RESERVATION_CREATE_DENIED",
                details = "catId=${reservation.catId}; roomId=${reservation.roomId}".take(240)))
            return -1L
        }
        val id = insert(reservation)
        insertAudit(audit.copy(details =
            "reservationId=$id; catId=${reservation.catId}; roomId=${reservation.roomId}; start=${reservation.startAtEpochMillis}; end=${reservation.endAtEpochMillis}".take(240)))
        return id
    }

    @Transaction
    suspend fun cancelAuthorized(
        actorId: Long,
        expectedRole: String,
        reservationId: Long,
        audit: AuditEventEntity
    ): Boolean {
        val reservation = getById(reservationId)
        val manager = expectedRole == "ADMIN" || expectedRole == "CREATOR"
        if (!manager || countActiveOperator(actorId, expectedRole) != 1 ||
            reservation?.status != "BOOKED" || cancel(reservationId) != 1
        ) {
            insertAudit(audit.copy(actorUserId = actorId, eventType = "BOARDING_RESERVATION_CANCEL_DENIED",
                details = "reservationId=$reservationId".take(240)))
            return false
        }
        insertAudit(audit.copy(details = "reservationId=$reservationId; status=CANCELLED"))
        return true
    }
}
