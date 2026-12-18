package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Admin-managed physical boarding room and its maximum simultaneous cat capacity. */
@Entity(
    tableName = "boarding_rooms",
    indices = [Index(value = ["roomCode"], unique = true), Index("active")]
)
data class BoardingRoomEntity(
    @PrimaryKey(autoGenerate = true) val roomId: Long = 0,
    val roomCode: String,
    val name: String,
    val capacity: Int,
    val active: Boolean = true,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val updatedByUserId: Long? = null
)
