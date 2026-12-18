package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.BoardingRateSettingsDao
import com.luckybathgrooming.pos.data.local.BoardingRateSettingsEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser

data class BoardingRates(
    val vipRateRupiahPerDay: Long,
    val normalRateRupiahPerDay: Long
)

class BoardingRateSettingsRepository(
    private val dao: BoardingRateSettingsDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean
) {
    suspend fun currentRates(): BoardingRates {
        val setting = dao.getCurrent() ?: return BoardingRates(0L, 0L)
        return BoardingRates(setting.vipRateRupiahPerDay, setting.normalRateRupiahPerDay)
    }

    suspend fun saveRates(
        actor: AuthenticatedUser,
        vipRateRupiahPerDay: Long,
        normalRateRupiahPerDay: Long,
        nowEpochMillis: Long
    ) {
        require(isCurrentSession(actor)) {
            "Sesi tidak valid atau sudah berakhir. Silakan login kembali."
        }
        require(vipRateRupiahPerDay >= 0L && normalRateRupiahPerDay >= 0L) {
            "Tarif Penitipan tidak boleh negatif."
        }
        val saved = dao.saveAuthorized(
            actorUserId = actor.userId,
            expectedRole = actor.role.name,
            setting = BoardingRateSettingsEntity(
                settingId = 1,
                vipRateRupiahPerDay = vipRateRupiahPerDay,
                normalRateRupiahPerDay = normalRateRupiahPerDay,
                updatedAtEpochMillis = nowEpochMillis,
                updatedByUserId = actor.userId
            ),
            event = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = null,
                eventType = "BOARDING_RATES_UPDATED",
                details = "setting=VIP_NORMAL_BOARDING",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        require(saved) { "Akses pengaturan tarif Penitipan ditolak. Sesi Admin/Creator tidak valid." }
    }
}
