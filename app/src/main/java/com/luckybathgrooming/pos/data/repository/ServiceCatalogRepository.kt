package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventDao
import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.ServiceCatalogDao
import com.luckybathgrooming.pos.data.local.ServiceCatalogCategory
import com.luckybathgrooming.pos.data.local.ServiceCatalogEntity
import com.luckybathgrooming.pos.data.local.StaffUserDao
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole

/**
 * Domain boundary for catalog mutations. The supplied session is never trusted by itself:
 * the current account state and role are reloaded from the local database for every write.
 */
class ServiceCatalogRepository(
    private val dao: ServiceCatalogDao,
    private val staffDao: StaffUserDao,
    private val auditDao: AuditEventDao
) {
    private suspend fun requireCatalogManager(actor: AuthenticatedUser, action: String) {
        val stored = staffDao.findById(actor.userId)
        val storedRole = stored?.role?.let { runCatching { StaffRole.valueOf(it) }.getOrNull() }
        val allowed = stored != null && stored.active &&
            storedRole == actor.role &&
            (storedRole == StaffRole.ADMIN || storedRole == StaffRole.CREATOR)
        if (!allowed) {
            auditDao.insert(
                AuditEventEntity(
                    actorUserId = actor.userId.takeIf { it > 0L },
                    subjectUserId = null,
                    eventType = "SERVICE_CATALOG_ACCESS_DENIED",
                    details = "action=$action",
                    occurredAtEpochMillis = System.currentTimeMillis()
                )
            )
            throw IllegalArgumentException("Akses katalog ditolak. Sesi Admin/Creator tidak valid.")
        }
    }

    private fun changeEvent(actor: AuthenticatedUser, event: String, details: String, now: Long) =
        AuditEventEntity(
            actorUserId = actor.userId,
            subjectUserId = null,
            eventType = event,
            details = details,
            occurredAtEpochMillis = now
        )

    suspend fun add(
        actor: AuthenticatedUser,
        itemCode: String,
        name: String,
        category: String,
        unit: String,
        priceRupiah: Long,
        nowEpochMillis: Long
    ): Long {
        requireCatalogManager(actor, "ADD")
        val code = itemCode.trim().uppercase()
        val normalizedName = name.trim()
        val normalizedCategory = ServiceCatalogCategory.normalize(category)
            ?: throw IllegalArgumentException("Kategori harus Grooming, Penitipan, atau Lainnya.")
        val normalizedUnit = unit.trim()
        require(code.isNotEmpty()) { "Kode item wajib diisi." }
        require(normalizedName.isNotEmpty()) { "Nama item wajib diisi." }
        require(normalizedCategory.isNotEmpty()) { "Kategori wajib diisi." }
        require(normalizedUnit.isNotEmpty()) { "Satuan wajib diisi." }
        require(priceRupiah >= 0L) { "Harga tidak boleh negatif." }
        require(dao.findByCode(code) == null) { "Kode item sudah digunakan." }

        return dao.insertWithAudit(
            ServiceCatalogEntity(
                itemCode = code,
                name = normalizedName,
                category = normalizedCategory,
                unit = normalizedUnit,
                priceRupiah = priceRupiah,
                createdAtEpochMillis = nowEpochMillis,
                updatedAtEpochMillis = nowEpochMillis
            ),
            changeEvent(actor, "SERVICE_CATALOG_CREATED", "code=$code", nowEpochMillis)
        )
    }

    suspend fun update(actor: AuthenticatedUser, item: ServiceCatalogEntity, nowEpochMillis: Long): Int {
        requireCatalogManager(actor, "UPDATE")
        require(item.itemId > 0L) { "Item katalog belum tersimpan." }
        val code = item.itemCode.trim().uppercase()
        val name = item.name.trim()
        val category = ServiceCatalogCategory.normalize(item.category)
            ?: throw IllegalArgumentException("Kategori harus Grooming, Penitipan, atau Lainnya.")
        val unit = item.unit.trim()
        require(code.isNotEmpty()) { "Kode item wajib diisi." }
        require(name.isNotEmpty()) { "Nama item wajib diisi." }
        require(category.isNotEmpty()) { "Kategori wajib diisi." }
        require(unit.isNotEmpty()) { "Satuan wajib diisi." }
        require(item.priceRupiah >= 0L) { "Harga tidak boleh negatif." }
        val duplicate = dao.findByCode(code)
        require(duplicate == null || duplicate.itemId == item.itemId) { "Kode item sudah digunakan." }
        return dao.updateWithAudit(
            item.copy(itemCode = code, name = name, category = category, unit = unit, updatedAtEpochMillis = nowEpochMillis),
            changeEvent(actor, "SERVICE_CATALOG_UPDATED", "code=$code", nowEpochMillis)
        )
    }

    suspend fun setActive(actor: AuthenticatedUser, itemId: Long, active: Boolean, nowEpochMillis: Long): Int {
        requireCatalogManager(actor, if (active) "ACTIVATE" else "DEACTIVATE")
        require(itemId > 0L) { "ID item tidak valid." }
        return dao.setActiveWithAudit(
            itemId,
            active,
            nowEpochMillis,
            changeEvent(
                actor,
                if (active) "SERVICE_CATALOG_ACTIVATED" else "SERVICE_CATALOG_DEACTIVATED",
                "active=$active",
                nowEpochMillis
            )
        )
    }
}
