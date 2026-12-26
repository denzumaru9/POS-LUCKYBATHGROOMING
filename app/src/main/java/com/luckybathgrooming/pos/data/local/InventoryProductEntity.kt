package com.luckybathgrooming.pos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A stock lot is a distinct product ID with one fixed purchase-cost basis.
 * Same display names may coexist when their modal prices differ.
 */
@Entity(
    tableName = "inventory_products",
    indices = [Index("displayName"), Index("active"), Index("unitCostRupiah")]
)
data class InventoryProductEntity(
    @PrimaryKey(autoGenerate = true) val productId: Long = 0,
    val displayName: String,
    val unit: String,
    val unitCostRupiah: Long,
    val salePriceRupiah: Long,
    val stockQuantity: Long = 0,
    val active: Boolean = true,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
