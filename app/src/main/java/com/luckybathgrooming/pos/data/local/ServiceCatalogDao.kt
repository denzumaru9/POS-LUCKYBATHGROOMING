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

    @Query("""
        SELECT COUNT(*) FROM staff_users
        WHERE userId = :actorUserId
          AND active = 1
          AND role = :expectedRole
          AND role IN ('ADMIN', 'CREATOR')
    """)
    suspend fun countActiveCatalogManagers(actorUserId: Long, expectedRole: String): Int

    @Transaction
    suspend fun insertAuthorizedWithAudit(
        actorUserId: Long, expectedRole: String, item: ServiceCatalogEntity, event: AuditEventEntity
    ): Long {
        if (countActiveCatalogManagers(actorUserId, expectedRole) != 1) {
            insertAuditEvent(
                AuditEventEntity(
                    actorUserId = actorUserId.takeIf { it > 0L },
                    subjectUserId = null,
                    eventType = "SERVICE_CATALOG_ACCESS_DENIED",
                    details = "action=ADD",
                    occurredAtEpochMillis = event.occurredAtEpochMillis
                )
            )
            return -1L
        }
        val itemId = insert(item)
        insertAuditEvent(event.copy(details = ("itemId=" + itemId + "; " + event.details).take(240)))
        return itemId
    }

    @Update
    suspend fun update(item: ServiceCatalogEntity): Int

    @Transaction
    suspend fun updateAuthorizedWithAudit(
        actorUserId: Long, expectedRole: String, item: ServiceCatalogEntity, event: AuditEventEntity
    ): Int {
        if (countActiveCatalogManagers(actorUserId, expectedRole) != 1) {
            insertAuditEvent(
                AuditEventEntity(
                    actorUserId = actorUserId.takeIf { it > 0L },
                    subjectUserId = null,
                    eventType = "SERVICE_CATALOG_ACCESS_DENIED",
                    details = "action=UPDATE",
                    occurredAtEpochMillis = event.occurredAtEpochMillis
                )
            )
            return -1
        }
        val changed = update(item)
        if (changed > 0) insertAuditEvent(event.copy(details = ("itemId=" + item.itemId + "; " + event.details).take(240)))
        return changed
    }

    @Query("UPDATE service_catalog SET active = :active, updatedAtEpochMillis = :updatedAt WHERE itemId = :itemId")
    suspend fun setActive(itemId: Long, active: Boolean, updatedAt: Long): Int

    @Transaction
    suspend fun setActiveAuthorizedWithAudit(
        actorUserId: Long, expectedRole: String, itemId: Long, active: Boolean, updatedAt: Long, event: AuditEventEntity
    ): Int {
        if (countActiveCatalogManagers(actorUserId, expectedRole) != 1) {
            insertAuditEvent(
                AuditEventEntity(
                    actorUserId = actorUserId.takeIf { it > 0L },
                    subjectUserId = null,
                    eventType = "SERVICE_CATALOG_ACCESS_DENIED",
                    details = "action=" + if (active) "ACTIVATE" else "DEACTIVATE",
                    occurredAtEpochMillis = event.occurredAtEpochMillis
                )
            )
            return -1
        }
        val changed = setActive(itemId, active, updatedAt)
        if (changed > 0) insertAuditEvent(event.copy(details = ("itemId=" + itemId + "; " + event.details).take(240)))
        return changed
    }
}
