package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Admin-managed catalog item. Transaction rows must keep their own name/price snapshots;
 * catalog edits are not retroactive.
 */
@Entity(
    tableName = "service_catalog",
    indices = [Index(value = ["itemCode"], unique = true), Index(value = ["category", "active"])]
)
data class ServiceCatalogEntity(
    @PrimaryKey(autoGenerate = true) val itemId: Long = 0,
    val itemCode: String,
    val name: String,
    val category: String,
    val unit: String,
    val priceRupiah: Long,
    val active: Boolean = true,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
