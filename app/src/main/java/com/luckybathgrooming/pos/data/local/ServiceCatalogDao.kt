package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Insert
    suspend fun insertAuditEvent(event: AuditEventEntity): Long

    @Transaction
    suspend fun insertWithAudit(item: ServiceCatalogEntity, event: AuditEventEntity): Long {
        val itemId = insert(item)
        insertAuditEvent(event.copy(details = "itemId=" + itemId + "; " + event.details).copy(details = ("itemId=" + itemId + "; " + event.details).take(240)))
        return itemId
    }

    @Update
    suspend fun update(item: ServiceCatalogEntity): Int

    @Transaction
    suspend fun updateWithAudit(item: ServiceCatalogEntity, event: AuditEventEntity): Int {
        val changed = update(item)
        if (changed > 0) insertAuditEvent(event.copy(details = ("itemId=" + item.itemId + "; " + event.details).take(240)))
        return changed
    }

    @Query("UPDATE service_catalog SET active = :active, updatedAtEpochMillis = :updatedAt WHERE itemId = :itemId")
    suspend fun setActive(itemId: Long, active: Boolean, updatedAt: Long): Int

    @Transaction
    suspend fun setActiveWithAudit(itemId: Long, active: Boolean, updatedAt: Long, event: AuditEventEntity): Int {
        val changed = setActive(itemId, active, updatedAt)
        if (changed > 0) insertAuditEvent(event.copy(details = ("itemId=" + itemId + "; " + event.details).take(240)))
        return changed
    }
}
