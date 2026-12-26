package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.HppSettingsDao
import com.luckybathgrooming.pos.data.local.HppSettingsEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser

class HppSettingsRepository(
    private val dao: HppSettingsDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean
) {
    suspend fun currentRatePercent(): Int = dao.getCurrent()?.ratePercent ?: 0

    suspend fun currentBoardingRatePercent(): Int = dao.getCurrent()?.boardingRatePercent ?: 0

    suspend fun saveBoardingRate(actor: AuthenticatedUser, ratePercent: Int, nowEpochMillis: Long) {
        require(isCurrentSession(actor)) {
            "Sesi tidak valid atau sudah berakhir. Silakan login kembali."
        }
        require(ratePercent in 0..100) {
            "Persentase HPP Penitipan harus antara 0% dan 100%."
        }
        val saved = dao.saveBoardingRateAuthorized(
            actorUserId = actor.userId,
            expectedRole = actor.role.name,
            ratePercent = ratePercent,
            now = nowEpochMillis,
            event = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = null,
                eventType = "HPP_BOARDING_SETTINGS_UPDATED",
                details = "boardingRatePercent=$ratePercent; settingId=1",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        require(saved) { "Akses pengaturan HPP Penitipan ditolak. Sesi Admin/Creator tidak valid." }
    }

    suspend fun saveRate(actor: AuthenticatedUser, ratePercent: Int, nowEpochMillis: Long) {
        require(isCurrentSession(actor)) {
            "Sesi tidak valid atau sudah berakhir. Silakan login kembali."
        }
        require(ratePercent in 0..100) {
            "Persentase HPP harus antara 0% dan 100%."
        }
        val saved = dao.saveAuthorized(
            actorUserId = actor.userId,
            expectedRole = actor.role.name,
            setting = HppSettingsEntity(
                settingId = 1,
                ratePercent = ratePercent,
                boardingRatePercent = dao.getCurrent()?.boardingRatePercent ?: 0,
                updatedAtEpochMillis = nowEpochMillis,
                updatedByUserId = actor.userId
            ),
            event = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = null,
                eventType = "HPP_SETTINGS_UPDATED",
                details = "setting=GROOMING_HPP",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        require(saved) { "Akses pengaturan HPP ditolak. Sesi Admin/Creator tidak valid." }
    }
}
