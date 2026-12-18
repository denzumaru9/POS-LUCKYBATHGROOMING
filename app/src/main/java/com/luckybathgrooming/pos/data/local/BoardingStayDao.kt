package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BoardingStayDao {
    @Query("SELECT * FROM boarding_stays ORDER BY checkInEpochMillis DESC")
    fun observeAll(): Flow<List<BoardingStayEntity>>

    @Query("SELECT * FROM boarding_stays WHERE stayId = :stayId LIMIT 1")
    suspend fun getById(stayId: Long): BoardingStayEntity?

    @Query("SELECT * FROM boarding_stays WHERE catId = :catId AND status = 'ACTIVE' LIMIT 1")
    suspend fun getActiveForCat(catId: Long): BoardingStayEntity?

    @Query("SELECT * FROM boarding_stays WHERE status = 'ACTIVE' ORDER BY checkInEpochMillis")
    suspend fun getActiveStays(): List<BoardingStayEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(stay: BoardingStayEntity): Long

    @Query("""
        UPDATE boarding_stays
        SET status = 'CHECKED_OUT',
            checkOutEpochMillis = :checkOutEpochMillis,
            billableDaysSnapshot = :billableDays,
            totalAmountSnapshotRupiah = :totalAmount,
            checkedOutByUserId = :actorId
        WHERE stayId = :stayId AND status = 'ACTIVE'
    """)
    suspend fun markCheckedOut(
        actorId: Long,
        stayId: Long,
        checkOutEpochMillis: Long,
        billableDays: Long,
        totalAmount: Long
    ): Int

    @Query("""
        UPDATE boarding_stays SET transactionId = :transactionId
        WHERE stayId = :stayId AND status = 'CHECKED_OUT' AND transactionId IS NULL
    """)
    suspend fun linkBillOnce(stayId: Long, transactionId: Long): Int

    @Query("SELECT COUNT(*) FROM boarding_stays WHERE status = 'ACTIVE' AND catId = :catId")
    suspend fun countActiveForCat(catId: Long): Int

    @Query("SELECT COUNT(*) FROM boarding_stays WHERE status = 'ACTIVE' AND roomId = :roomId")
    suspend fun countActiveInRoom(roomId: Long): Int

    @Query("SELECT * FROM boarding_rooms WHERE roomId = :roomId AND active = 1 LIMIT 1")
    suspend fun getActiveRoom(roomId: Long): BoardingRoomEntity?

    @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :actorId AND active = 1 AND role = :expectedRole")
    suspend fun countActiveActor(actorId: Long, expectedRole: String): Int

    @Query("SELECT customerId FROM cats WHERE catId = :catId LIMIT 1")
    suspend fun getCatOwnerId(catId: Long): Long?

    @Insert
    suspend fun insertAudit(event: AuditEventEntity): Long

    @Transaction
    suspend fun checkInAuthorized(
        actorId: Long,
        expectedRole: String,
        stay: BoardingStayEntity,
        audit: AuditEventEntity
    ): Long {
        val room = stay.roomId?.let { getActiveRoom(it) }
        val roomUnavailable = stay.roomId != null && (
            room == null || countActiveInRoom(stay.roomId) >= (room?.capacity ?: 0)
        )
        if (countActiveActor(actorId, expectedRole) != 1 || getCatOwnerId(stay.catId) != stay.customerId ||
            countActiveForCat(stay.catId) > 0 || roomUnavailable
        ) {
            insertAudit(audit.copy(
                actorUserId = actorId.takeIf { it > 0L },
                eventType = "BOARDING_CHECKIN_DENIED",
                details = "catId=${stay.catId}; customerId=${stay.customerId}"
            ))
            return -1L
        }
        val id = insert(stay)
        insertAudit(audit.copy(
            details = "stayId=$id; catId=${stay.catId}; class=${stay.boardingClass}; rate=${stay.dailyRateSnapshotRupiah}"
        ))
        return id
    }

    @Transaction
    suspend fun checkoutAuthorized(
        actorId: Long,
        expectedRole: String,
        stayId: Long,
        checkoutAt: Long,
        billableDays: Long,
        totalAmount: Long,
        audit: AuditEventEntity
    ): Boolean {
        if (countActiveActor(actorId, expectedRole) != 1 ||
            markCheckedOut(actorId, stayId, checkoutAt, billableDays, totalAmount) != 1
        ) {
            insertAudit(audit.copy(
                actorUserId = actorId.takeIf { it > 0L },
                eventType = "BOARDING_CHECKOUT_DENIED",
                details = "stayId=$stayId"
            ))
            return false
        }
        insertAudit(audit.copy(
            details = "stayId=$stayId; checkoutAt=$checkoutAt; days=$billableDays; total=$totalAmount"
        ))
        return true
    }
}
