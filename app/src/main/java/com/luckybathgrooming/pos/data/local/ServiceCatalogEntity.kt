package com.luckybathgrooming.pos.data.local

import androidx.room.ColumnInfo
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
    /** Only core grooming services may be included in grooming HPP; add-ons default excluded. */
    @ColumnInfo(defaultValue = "0") val hppEligible: Boolean = false,
    val active: Boolean = true,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)


/** Canonical business categories used by the catalog and transaction validation. */
object ServiceCatalogCategory {
    const val GROOMING = "Grooming"
    const val PENITIPAN = "Penitipan"
    const val LAINNYA = "Lainnya"

    val options: List<String> = listOf(GROOMING, PENITIPAN, LAINNYA)

    fun normalize(value: String): String? = when (value.trim().lowercase()) {
        "grooming" -> GROOMING
        "penitipan" -> PENITIPAN
        "lainnya", "produk" -> LAINNYA
        else -> null
    }

    fun requiresCat(value: String): Boolean =
        normalize(value) == GROOMING || normalize(value) == PENITIPAN
}
