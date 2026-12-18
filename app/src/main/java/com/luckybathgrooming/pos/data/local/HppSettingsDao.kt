package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface HppSettingsDao {
    @Query("SELECT * FROM hpp_settings WHERE settingId = 1 LIMIT 1")
    suspend fun getCurrent(): HppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(setting: HppSettingsEntity)

    @Query("""
        SELECT COUNT(*) FROM staff_users
        WHERE userId = :actorUserId AND active = 1
          AND role = :expectedRole AND role IN ('ADMIN', 'CREATOR')
    """)
    suspend fun countActiveManagers(actorUserId: Long, expectedRole: String): Int

    @Insert
    suspend fun insertAudit(event: AuditEventEntity): Long

    @Transaction
    suspend fun saveAuthorized(
        actorUserId: Long,
        expectedRole: String,
        setting: HppSettingsEntity,
        event: AuditEventEntity
    ): Boolean {
        if (countActiveManagers(actorUserId, expectedRole) != 1) {
            insertAudit(event.copy(
                actorUserId = actorUserId.takeIf { it > 0L },
                eventType = "HPP_SETTINGS_ACCESS_DENIED",
                details = "action=SAVE"
            ))
            return false
        }
        save(setting)
        insertAudit(event.copy(
            details = "ratePercent=${setting.ratePercent}; settingId=1".take(240)
        ))
        return true
    }
}
