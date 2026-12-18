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
            totalAmountSnapshotRupiah = :totalAmount
        WHERE stayId = :stayId AND status = 'ACTIVE'
    """)
    suspend fun markCheckedOut(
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
}
