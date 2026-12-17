package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.ServiceCatalogDao
import com.luckybathgrooming.pos.data.local.ServiceCatalogEntity

class ServiceCatalogRepository(private val dao: ServiceCatalogDao) {
    suspend fun add(
        itemCode: String,
        name: String,
        category: String,
        unit: String,
        priceRupiah: Long,
        nowEpochMillis: Long
    ): Long {
        val code = itemCode.trim().uppercase()
        val normalizedName = name.trim()
        val normalizedCategory = category.trim()
        val normalizedUnit = unit.trim()
        require(code.isNotEmpty()) { "Kode item wajib diisi." }
        require(normalizedName.isNotEmpty()) { "Nama item wajib diisi." }
        require(normalizedCategory.isNotEmpty()) { "Kategori wajib diisi." }
        require(normalizedUnit.isNotEmpty()) { "Satuan wajib diisi." }
        require(priceRupiah >= 0L) { "Harga tidak boleh negatif." }
        require(dao.findByCode(code) == null) { "Kode item sudah digunakan." }

        return dao.insert(
            ServiceCatalogEntity(
                itemCode = code,
                name = normalizedName,
                category = normalizedCategory,
                unit = normalizedUnit,
                priceRupiah = priceRupiah,
                createdAtEpochMillis = nowEpochMillis,
                updatedAtEpochMillis = nowEpochMillis
            )
        )
    }

    suspend fun update(item: ServiceCatalogEntity, nowEpochMillis: Long): Int {
        require(item.itemId > 0L) { "Item katalog belum tersimpan." }
        val code = item.itemCode.trim().uppercase()
        val name = item.name.trim()
        val category = item.category.trim()
        val unit = item.unit.trim()
        require(code.isNotEmpty()) { "Kode item wajib diisi." }
        require(name.isNotEmpty()) { "Nama item wajib diisi." }
        require(category.isNotEmpty()) { "Kategori wajib diisi." }
        require(unit.isNotEmpty()) { "Satuan wajib diisi." }
        require(item.priceRupiah >= 0L) { "Harga tidak boleh negatif." }
        val duplicate = dao.findByCode(code)
        require(duplicate == null || duplicate.itemId == item.itemId) { "Kode item sudah digunakan." }
        return dao.update(item.copy(itemCode = code, name = name, category = category, unit = unit, updatedAtEpochMillis = nowEpochMillis))
    }

    suspend fun setActive(itemId: Long, active: Boolean, nowEpochMillis: Long): Int {
        require(itemId > 0L) { "ID item tidak valid." }
        return dao.setActive(itemId, active, nowEpochMillis)
    }
}
