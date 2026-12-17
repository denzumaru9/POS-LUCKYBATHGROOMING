package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "audit_events",
    indices = [
        Index(value = ["occurredAtEpochMillis"]),
        Index(value = ["actorUserId"]),
        Index(value = ["subjectUserId"])
    ]
)
data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0,
    val actorUserId: Long?,
    val subjectUserId: Long?,
    val eventType: String,
    val details: String,
    val occurredAtEpochMillis: Long
)
