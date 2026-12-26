package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.BusinessProfileDao
import com.luckybathgrooming.pos.data.local.BusinessProfileEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class BusinessProfileRepository(
    private val dao: BusinessProfileDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean,
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }
) {
    fun observeProfile(actor: AuthenticatedUser): Flow<BusinessProfileEntity?> {
        if (!isCurrentSession(actor) || actor.role !in setOf(StaffRole.ADMIN, StaffRole.CREATOR, StaffRole.KASIR)) {
            return flowOf(null)
        }
        return dao.observeProfile()
    }

    suspend fun save(
        actor: AuthenticatedUser,
        businessName: String,
        address: String,
        phone: String,
        email: String,
        bankAccount: String,
        receiptFooter: String,
        nowEpochMillis: Long
    ) {
        require(isCurrentSession(actor) && actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            "Hanya sesi Admin/Creator aktif yang dapat mengubah profil usaha."
        }
        val profile = BusinessProfileEntity(
            profileId = 1L,
            businessName = businessName.trim(),
            address = address.trim(),
            phone = phone.trim(),
            email = email.trim(),
            bankAccount = bankAccount.trim(),
            receiptFooter = receiptFooter.trim(),
            updatedByUserId = actor.userId,
            updatedAtEpochMillis = nowEpochMillis
        )
        dao.saveAuthorized(
            actor.userId,
            actor.role.name,
            profile,
            AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = 1L,
                eventType = "BUSINESS_PROFILE_UPDATED",
                details = "businessName=${profile.businessName}",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        runCatching { onLocalMutation("BUSINESS_PROFILE_UPDATED", 1L) }
    }
}
