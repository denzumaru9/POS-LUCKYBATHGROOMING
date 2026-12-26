package com.luckybathgrooming.pos.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Singleton local Admin setting. A zero rate is explicit until Admin configures HPP. */
@Entity(tableName = "hpp_settings")
data class HppSettingsEntity(
    @PrimaryKey val settingId: Int = 1,
    @ColumnInfo(defaultValue = "0") val ratePercent: Int = 0,
    @ColumnInfo(defaultValue = "0") val boardingRatePercent: Int = 0,
    @ColumnInfo(defaultValue = "0") val updatedAtEpochMillis: Long = 0L,
    val updatedByUserId: Long? = null
)
