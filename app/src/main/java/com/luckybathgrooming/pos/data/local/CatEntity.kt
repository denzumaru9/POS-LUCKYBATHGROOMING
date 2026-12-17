package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cats",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["customerId"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("customerId")]
)
data class CatEntity(
    @PrimaryKey(autoGenerate = true) val catId: Long = 0,
    val customerId: Long,
    val name: String,
    val breed: String = "",
    val sex: String = "",
    val birthDate: String = "",
    val notes: String = "",
    val createdAtEpochMillis: Long
)
