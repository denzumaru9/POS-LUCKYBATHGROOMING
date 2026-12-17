package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.ServiceCatalogDao
import com.luckybathgrooming.pos.data.local.ServiceCatalogCategory
import com.luckybathgrooming.pos.data.local.ServiceCatalogEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole

/**
 * Domain boundary for catalog mutations. The supplied session is never trusted by itself:
 * the current account state and role are reloaded inside the same Room transaction as every write.
 */
class ServiceCatalogRepository(
    private val dao: ServiceCatalogDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean
) {
    private fun requireCurrentSession(actor: AuthenticatedUser) {
        require(isCurrentSession(actor)) { "Sesi tidak valid atau sudah berakhir. Silakan login kembali." }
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
        nowEpochMillis: Long,
        hppEligible: Boolean = false
    ): Long {
        requireCurrentSession(actor)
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
        require(!hppEligible || normalizedCategory == ServiceCatalogCategory.GROOMING) { "HPP Grooming hanya boleh diaktifkan untuk kategori Grooming." }
        require(dao.findByCode(code) == null) { "Kode item sudah digunakan." }

        val createdId = dao.insertAuthorizedWithAudit(actor.userId, actor.role.name,
            ServiceCatalogEntity(
                itemCode = code,
                name = normalizedName,
                category = normalizedCategory,
                unit = normalizedUnit,
                priceRupiah = priceRupiah,
                hppEligible = hppEligible,
                createdAtEpochMillis = nowEpochMillis,
                updatedAtEpochMillis = nowEpochMillis
            ),
            changeEvent(actor, "SERVICE_CATALOG_CREATED", "code=$code", nowEpochMillis)
        )
        if (createdId < 0L) throw IllegalArgumentException("Akses katalog ditolak. Sesi Admin/Creator tidak valid.")
        return createdId
    }

    suspend fun update(actor: AuthenticatedUser, item: ServiceCatalogEntity, nowEpochMillis: Long): Int {
        requireCurrentSession(actor)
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
        require(!item.hppEligible || category == ServiceCatalogCategory.GROOMING) { "HPP Grooming hanya boleh diaktifkan untuk kategori Grooming." }
        val duplicate = dao.findByCode(code)
        require(duplicate == null || duplicate.itemId == item.itemId) { "Kode item sudah digunakan." }
        val changed = dao.updateAuthorizedWithAudit(
            actor.userId,
            actor.role.name,
            item.copy(itemCode = code, name = name, category = category, unit = unit, updatedAtEpochMillis = nowEpochMillis),
            changeEvent(actor, "SERVICE_CATALOG_UPDATED", "code=$code", nowEpochMillis)
        )
        if (changed < 0) throw IllegalArgumentException("Akses katalog ditolak. Sesi Admin/Creator tidak valid.")
        return changed
    }

    suspend fun setActive(actor: AuthenticatedUser, itemId: Long, active: Boolean, nowEpochMillis: Long): Int {
        requireCurrentSession(actor)
        require(itemId > 0L) { "ID item tidak valid." }
        val changed = dao.setActiveAuthorizedWithAudit(
            actor.userId,
            actor.role.name,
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
        if (changed < 0) throw IllegalArgumentException("Akses katalog ditolak. Sesi Admin/Creator tidak valid.")
        return changed
    }
}
