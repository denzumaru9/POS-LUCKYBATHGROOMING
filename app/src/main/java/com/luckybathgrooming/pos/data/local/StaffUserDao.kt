package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface StaffUserDao {
    @Query("SELECT COUNT(*) FROM staff_users")
    suspend fun countUsers(): Int

    @Query("SELECT COUNT(*) FROM staff_users WHERE role = 'ADMIN' AND active = 1")
    suspend fun countActiveAdmins(): Int

    @Query("SELECT * FROM staff_users WHERE username = :username COLLATE NOCASE LIMIT 1")
    suspend fun findByUsername(username: String): StaffUserEntity?

    @Query("SELECT * FROM staff_users WHERE userId = :userId LIMIT 1")
    suspend fun findById(userId: Long): StaffUserEntity?

    @Query("SELECT * FROM staff_users ORDER BY displayName COLLATE NOCASE")
    suspend fun getAll(): List<StaffUserEntity>

    @Insert
    suspend fun insert(user: StaffUserEntity): Long

    @Query("UPDATE staff_users SET failedAttempts = :attempts, lockedUntilEpochMillis = :lockedUntil, updatedAtEpochMillis = :now WHERE userId = :userId")
    suspend fun updateLoginFailure(userId: Long, attempts: Int, lockedUntil: Long, now: Long)

    @Query("UPDATE staff_users SET failedAttempts = 0, lockedUntilEpochMillis = 0, updatedAtEpochMillis = :now WHERE userId = :userId")
    suspend fun resetLoginFailures(userId: Long, now: Long)

    @Query("UPDATE staff_users SET active = :active, updatedAtEpochMillis = :now WHERE userId = :userId")
    suspend fun setActive(userId: Long, active: Boolean, now: Long)

    @Query("UPDATE staff_users SET passwordSalt = :salt, passwordHash = :hash, failedAttempts = 0, lockedUntilEpochMillis = 0, updatedAtEpochMillis = :now WHERE userId = :userId")
    suspend fun updatePassword(userId: Long, salt: String, hash: String, now: Long)
}
