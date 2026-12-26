package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One cat's boarding stay. Rate and checkout totals are immutable snapshots
 * of the business values used for this stay; current master rates never
 * recalculate a saved stay.
 */
@Entity(
    tableName = "boarding_stays",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["customerId"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CatEntity::class,
            parentColumns = ["catId"],
            childColumns = ["catId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = BoardingRoomEntity::class,
            parentColumns = ["roomId"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PosTransactionEntity::class,
            parentColumns = ["transactionId"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("customerId"), Index("catId"), Index("transactionId"), Index("status"), Index("roomId")]
)
data class BoardingStayEntity(
    @PrimaryKey(autoGenerate = true) val stayId: Long = 0,
    val customerId: Long,
    val catId: Long,
    /** Nullable only for legacy/unassigned stays; new check-ins may assign a room. */
    val roomId: Long? = null,
    /** Only VIP or NORMAL are accepted by the domain/repository layer. */
    val boardingClass: String,
    val checkInEpochMillis: Long,
    /** Daily price frozen at check-in. */
    val dailyRateSnapshotRupiah: Long,
    val status: String = "ACTIVE",
    val checkOutEpochMillis: Long? = null,
    val billableDaysSnapshot: Long? = null,
    val totalAmountSnapshotRupiah: Long? = null,
    /** Transaction reference is assigned only after a bill is successfully linked. */
    val transactionId: Long? = null,
    val createdByUserId: Long? = null,
    val checkedOutByUserId: Long? = null
)
