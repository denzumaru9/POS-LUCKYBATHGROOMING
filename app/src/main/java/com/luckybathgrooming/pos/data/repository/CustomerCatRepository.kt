package com.luckybathgrooming.pos.data.repository

import androidx.room.withTransaction
import com.luckybathgrooming.pos.data.local.AuditEventDao
import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.CatEntity
import com.luckybathgrooming.pos.data.local.CustomerCatDao
import com.luckybathgrooming.pos.data.local.CustomerEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.security.AuthenticatedUser
import kotlinx.coroutines.flow.Flow

class CustomerCatRepository(
    private val dao: CustomerCatDao,
    private val auditDao: AuditEventDao? = null,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean = { true },
    private val enforceCurrentSession: Boolean = false,
    private val database: PosDatabase? = null,
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }
) {
    fun observeCustomers(): Flow<List<CustomerEntity>> = dao.observeCustomers()

    fun observeCatsForCustomer(customerId: Long): Flow<List<CatEntity>> =
        dao.observeCatsForCustomer(customerId)

    fun observeAllCats(): Flow<List<CatEntity>> = dao.observeAllCats()

    suspend fun countCatsForCustomer(customerId: Long): Int =
        dao.countCatsForCustomer(customerId)

    suspend fun addCustomer(
        name: String,
        phone: String,
        nowEpochMillis: Long,
        address: String = "",
        notes: String = "",
        actor: AuthenticatedUser? = null,
        actorUserId: Long? = null
    ): Long {
        requireCurrentSession(actor)
        require(name.isNotBlank()) { "Nama customer wajib diisi." }
        suspend fun persist(): Long {
            requireActorActive(actor)
            val customerId = dao.insertCustomer(
                CustomerEntity(
                    name = name.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    notes = notes.trim(),
                    createdAtEpochMillis = nowEpochMillis
                )
            )
            auditDao?.insert(AuditEventEntity(
                actorUserId = actor?.userId ?: actorUserId,
                subjectUserId = customerId,
                eventType = "CUSTOMER_CREATED",
                details = "Customer record created",
                occurredAtEpochMillis = nowEpochMillis
            ))
            return customerId
        }
        val customerId = if (database != null) database.withTransaction { persist() } else persist()
        runCatching { onLocalMutation("CUSTOMER_CREATED", customerId) }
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
        actor: AuthenticatedUser? = null,
        actorUserId: Long? = null
    ): Long {
        requireCurrentSession(actor)
        require(name.isNotBlank()) { "Nama kucing wajib diisi." }
        suspend fun persist(): Long {
            requireActorActive(actor)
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
            auditDao?.insert(AuditEventEntity(
                actorUserId = actor?.userId ?: actorUserId,
                subjectUserId = catId,
                eventType = "CAT_CREATED",
                details = "customerId=$customerId; cat record created",
                occurredAtEpochMillis = nowEpochMillis
            ))
            return catId
        }
        val catId = if (database != null) database.withTransaction { persist() } else persist()
        runCatching { onLocalMutation("CAT_CREATED", catId) }
        return catId
    }

    private fun requireCurrentSession(actor: AuthenticatedUser?) {
        require(!enforceCurrentSession || (actor != null && isCurrentSession(actor))) {
            "Sesi tidak valid atau sudah berakhir. Silakan login kembali."
        }
    }

    private suspend fun requireActorActive(actor: AuthenticatedUser?) {
        if (!enforceCurrentSession) return
        require(actor != null && isCurrentSession(actor)) {
            "Sesi tidak valid atau sudah berakhir. Silakan login kembali."
        }
        val db = database ?: throw IllegalArgumentException("Validasi akun aktif membutuhkan database lokal.")
        val stored = db.staffUserDao().findById(actor.userId)
        require(stored != null && stored.active && stored.role == actor.role.name) {
            "Akun tidak aktif atau role telah berubah. Silakan login kembali."
        }
        require(actor.role.name in setOf("CREATOR", "ADMIN", "KASIR")) {
            "Role Karyawan tidak diizinkan mengelola data customer atau kucing."
        }
    }
}
