package com.luckybathgrooming.pos.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Local configurable VIP/Normal boarding rates. No business price is seeded by default. */
@Entity(tableName = "boarding_rate_settings")
data class BoardingRateSettingsEntity(
    @PrimaryKey val settingId: Int = 1,
    @ColumnInfo(defaultValue = "0") val vipRateRupiahPerDay: Long = 0L,
    @ColumnInfo(defaultValue = "0") val normalRateRupiahPerDay: Long = 0L,
    @ColumnInfo(defaultValue = "0") val updatedAtEpochMillis: Long = 0L,
    val updatedByUserId: Long? = null
)
