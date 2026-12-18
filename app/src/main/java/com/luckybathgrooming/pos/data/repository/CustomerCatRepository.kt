package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.CatEntity
import com.luckybathgrooming.pos.data.local.CustomerCatDao
import com.luckybathgrooming.pos.data.local.AuditEventDao
import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.CustomerEntity
import kotlinx.coroutines.flow.Flow

class CustomerCatRepository(
    private val dao: CustomerCatDao,
    private val auditDao: AuditEventDao? = null
) {
    fun observeCustomers(): Flow<List<CustomerEntity>> = dao.observeCustomers()

    fun observeCatsForCustomer(customerId: Long): Flow<List<CatEntity>> =
        dao.observeCatsForCustomer(customerId)

    suspend fun countCatsForCustomer(customerId: Long): Int =
        dao.countCatsForCustomer(customerId)

    suspend fun addCustomer(
        name: String,
        phone: String,
        nowEpochMillis: Long,
        address: String = "",
        notes: String = "",
        actorUserId: Long? = null
    ): Long {
        require(name.isNotBlank()) { "Nama customer wajib diisi." }
        val customerId = dao.insertCustomer(
            CustomerEntity(
                name = name.trim(),
                phone = phone.trim(),
                address = address.trim(),
                notes = notes.trim(),
                createdAtEpochMillis = nowEpochMillis
            )
        )
        auditDao?.insert(AuditEventEntity(actorUserId = actorUserId, subjectUserId = customerId, eventType = "CUSTOMER_CREATED", details = "Customer record created", occurredAtEpochMillis = nowEpochMillis))
        return customerId
    }

    suspend fun addCat(
        customerId: Long,
        name: String,
        notes: String,
        nowEpochMillis: Long,
        breed: String = "",
        sex: String = "",
        birthDate: String = "",
        actorUserId: Long? = null
    ): Long {
        require(name.isNotBlank()) { "Nama kucing wajib diisi." }
        require(dao.getCustomer(customerId) != null) { "Customer tidak ditemukan." }
        val catId = dao.insertCat(
            CatEntity(
                customerId = customerId,
                name = name.trim(),
                breed = breed.trim(),
                sex = sex.trim(),
                birthDate = birthDate.trim(),
                notes = notes.trim(),
                createdAtEpochMillis = nowEpochMillis
            )
        )
        auditDao?.insert(AuditEventEntity(actorUserId = actorUserId, subjectUserId = catId, eventType = "CAT_CREATED", details = "customerId=$customerId; cat record created", occurredAtEpochMillis = nowEpochMillis))
        return catId
    }
}
