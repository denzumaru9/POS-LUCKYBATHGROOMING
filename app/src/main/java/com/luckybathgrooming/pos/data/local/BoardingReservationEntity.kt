package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Future boarding booking; dates and price are immutable booking-time snapshots. */
@Entity(
    tableName = "boarding_reservations",
    foreignKeys = [
        ForeignKey(entity = CustomerEntity::class, parentColumns = ["customerId"], childColumns = ["customerId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = CatEntity::class, parentColumns = ["catId"], childColumns = ["catId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = BoardingRoomEntity::class, parentColumns = ["roomId"], childColumns = ["roomId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = StaffUserEntity::class, parentColumns = ["userId"], childColumns = ["createdByUserId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("customerId"), Index("catId"), Index("roomId"), Index("status"), Index("startAtEpochMillis"), Index("endAtEpochMillis")]
)
data class BoardingReservationEntity(
    @PrimaryKey(autoGenerate = true) val reservationId: Long = 0,
    val customerId: Long,
    val catId: Long,
    val roomId: Long,
    val boardingClass: String,
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long,
    val dailyRateSnapshotRupiah: Long,
    val status: String = "BOOKED",
    val createdByUserId: Long,
    val createdAtEpochMillis: Long,
    val linkedStayId: Long? = null
)
