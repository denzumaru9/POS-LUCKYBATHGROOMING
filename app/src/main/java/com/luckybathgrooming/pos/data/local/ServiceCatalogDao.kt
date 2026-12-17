package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceCatalogDao {
    @Query("SELECT * FROM service_catalog ORDER BY category COLLATE NOCASE, name COLLATE NOCASE")
    fun observeAll(): Flow<List<ServiceCatalogEntity>>

    @Query("SELECT * FROM service_catalog WHERE active = 1 ORDER BY category COLLATE NOCASE, name COLLATE NOCASE")
    fun observeActive(): Flow<List<ServiceCatalogEntity>>

    @Query("SELECT * FROM service_catalog WHERE itemId = :itemId LIMIT 1")
    suspend fun findById(itemId: Long): ServiceCatalogEntity?

    @Query("SELECT * FROM service_catalog WHERE itemCode = :itemCode LIMIT 1")
    suspend fun findByCode(itemCode: String): ServiceCatalogEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: ServiceCatalogEntity): Long

    @Update
    suspend fun update(item: ServiceCatalogEntity): Int

    @Query("UPDATE service_catalog SET active = :active, updatedAtEpochMillis = :updatedAt WHERE itemId = :itemId")
    suspend fun setActive(itemId: Long, active: Boolean, updatedAt: Long): Int
}
