package com.luckybathgrooming.pos.data.repository

import androidx.room.withTransaction
import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.BoardingRateSettingsDao
import com.luckybathgrooming.pos.data.local.BoardingReservationDao
import com.luckybathgrooming.pos.data.local.BoardingReservationEntity
import com.luckybathgrooming.pos.data.local.CustomerCatDao
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.domain.BoardingDurationCalculator
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow

data class BoardingReservationRescheduleQuote(
    val previousBillableDays: Long,
    val newBillableDays: Long,
    val previousTotalRupiah: Long,
    val newTotalRupiah: Long,
    val differenceRupiah: Long
)

/**
 * Offline reservation workflow. Room transaction serializes conflict/capacity
 * checks with insertion so two local bookings cannot claim the same final slot.
 */
class BoardingReservationRepository(
    private val dao: BoardingReservationDao,
    private val customerDao: CustomerCatDao,
    private val ratesDao: BoardingRateSettingsDao,
    private val database: PosDatabase,
    private val stayRepository: BoardingStayRepository,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean,
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }
) {
    fun observeReservations(): Flow<List<BoardingReservationEntity>> = dao.observeAll()

    suspend fun create(
        actor: AuthenticatedUser,
        customerId: Long,
        catId: Long,
        roomId: Long,
        boardingClass: BoardingClass,
        startAtEpochMillis: Long,
        endAtEpochMillis: Long,
        nowEpochMillis: Long
    ): Long {
        requireOperator(actor)
        require(customerId > 0 && catId > 0 && roomId > 0) { "Customer, kucing, dan kamar wajib dipilih." }
        require(startAtEpochMillis >= 0 && endAtEpochMillis > startAtEpochMillis) {
            "Tanggal selesai reservasi harus setelah tanggal mulai."
        }
        require(startAtEpochMillis >= nowEpochMillis - 60_000L) {
            "Tanggal mulai reservasi tidak boleh berada di masa lalu."
        }
        val customer = customerDao.getCustomer(customerId)
            ?: throw IllegalArgumentException("Customer tidak ditemukan.")
        val cat = customerDao.getCat(catId)
            ?: throw IllegalArgumentException("Kucing tidak ditemukan.")
        require(cat.customerId == customer.customerId) { "Kucing bukan milik customer yang dipilih." }
        val setting = ratesDao.getCurrent()
        val rate = when (boardingClass) {
            BoardingClass.VIP -> setting?.vipRateRupiahPerDay ?: 0L
            BoardingClass.NORMAL -> setting?.normalRateRupiahPerDay ?: 0L
        }
        require(rate > 0L) { "Tarif kelas penitipan belum diatur Admin/Creator." }
        val id = dao.createAuthorized(
            actorId = actor.userId,
            expectedRole = actor.role.name,
            reservation = BoardingReservationEntity(
                customerId = customerId,
                catId = catId,
                roomId = roomId,
                boardingClass = boardingClass.storedValue,
                startAtEpochMillis = startAtEpochMillis,
                endAtEpochMillis = endAtEpochMillis,
                dailyRateSnapshotRupiah = rate,
                createdByUserId = actor.userId,
                createdAtEpochMillis = nowEpochMillis
            ),
            audit = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = null,
                eventType = "BOARDING_RESERVATION_CREATED",
                details = "reservation request",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        require(id > 0L) {
            "Reservasi ditolak: kamar penuh pada rentang tanggal tersebut atau kucing memiliki jadwal yang bentrok."
        }
        runCatching { onLocalMutation("RESERVATION_CREATED", id) }
        return id
    }

    suspend fun checkInReservation(
        actor: AuthenticatedUser,
        reservationId: Long,
        nowEpochMillis: Long
    ): Long {
        val stayId = database.withTransaction {
        requireOperator(actor)
        val reservation = dao.getById(reservationId)
            ?: throw IllegalArgumentException("Reservasi tidak ditemukan.")
        require(reservation.status == "BOOKED") { "Reservasi sudah diproses atau dibatalkan." }
        require(nowEpochMillis >= reservation.startAtEpochMillis && nowEpochMillis < reservation.endAtEpochMillis) {
            "Check-in hanya dapat dilakukan pada rentang tanggal reservasi."
        }
        val boardingClass = runCatching { BoardingClass.valueOf(reservation.boardingClass) }.getOrNull()
            ?: throw IllegalArgumentException("Kelas penitipan pada reservasi tidak valid.")
        val stayId = stayRepository.checkIn(
            actor = actor,
            customerId = reservation.customerId,
            catId = reservation.catId,
            boardingClass = boardingClass,
            nowEpochMillis = nowEpochMillis,
            roomId = reservation.roomId,
            rateSnapshotOverride = reservation.dailyRateSnapshotRupiah
        )
        require(dao.markCheckedIn(reservationId, stayId) == 1) {
            "Reservasi gagal diubah menjadi stay; operasi dibatalkan."
        }
        dao.insertAudit(AuditEventEntity(
            actorUserId = actor.userId,
            subjectUserId = reservationId,
            eventType = "BOARDING_RESERVATION_CHECKED_IN",
            details = "reservationId=$reservationId; stayId=$stayId",
            occurredAtEpochMillis = nowEpochMillis
        ))
        stayId
        }
        runCatching { onLocalMutation("RESERVATION_CHECKIN", reservationId) }
        return stayId
    }

    suspend fun reschedule(
        actor: AuthenticatedUser,
        reservationId: Long,
        newStartAtEpochMillis: Long,
        newEndAtEpochMillis: Long,
        nowEpochMillis: Long
    ): BoardingReservationRescheduleQuote {
        requireCurrentSession(actor)
        require(actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            "Hanya Admin/Creator yang dapat mengubah jadwal reservasi."
        }
        require(reservationId > 0L && nowEpochMillis >= 0L) { "ID reservasi atau waktu tidak valid." }
        require(newStartAtEpochMillis >= nowEpochMillis - 60_000L && newEndAtEpochMillis > newStartAtEpochMillis) {
            "Rentang tanggal baru tidak valid atau berada di masa lalu."
        }
        val result = database.withTransaction {
            val reservation = dao.getById(reservationId)
                ?: throw IllegalArgumentException("Reservasi tidak ditemukan.")
            require(reservation.status == "BOOKED") { "Hanya reservasi aktif yang dapat diubah." }
            val previousDays = BoardingDurationCalculator.billableDays(
                reservation.startAtEpochMillis, reservation.endAtEpochMillis
            )
            val newDays = BoardingDurationCalculator.billableDays(newStartAtEpochMillis, newEndAtEpochMillis)
            val previousTotal = Math.multiplyExact(previousDays, reservation.dailyRateSnapshotRupiah)
            val newTotal = Math.multiplyExact(newDays, reservation.dailyRateSnapshotRupiah)
            val difference = Math.subtractExact(newTotal, previousTotal)
            val saved = dao.rescheduleAuthorized(
                actor.userId,
                actor.role.name,
                reservationId,
                newStartAtEpochMillis,
                newEndAtEpochMillis,
                previousTotal,
                newTotal,
                difference,
                AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = reservationId,
                    eventType = "BOARDING_RESERVATION_RESCHEDULED",
                    details = "schedule change request",
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
            BoardingReservationRescheduleQuote(
                previousBillableDays = previousDays,
                newBillableDays = newDays,
                previousTotalRupiah = previousTotal,
                newTotalRupiah = newTotal,
                differenceRupiah = difference
            ) to saved
        }
        require(result.second) {
            "Perubahan jadwal ditolak: reservasi tidak aktif, kucing bentrok, atau kapasitas kamar tidak mencukupi."
        }
        runCatching { onLocalMutation("RESERVATION_RESCHEDULED", reservationId) }
        return result.first
    }

    suspend fun cancel(actor: AuthenticatedUser, reservationId: Long, nowEpochMillis: Long) {
        requireCurrentSession(actor)
        require(actor.role == StaffRole.ADMIN || actor.role == StaffRole.CREATOR) {
            "Hanya Admin/Creator yang dapat membatalkan reservasi."
        }
        require(reservationId > 0L) { "ID reservasi tidak valid." }
        val cancelled = dao.cancelAuthorized(
            actor.userId,
            actor.role.name,
            reservationId,
            AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = reservationId,
                eventType = "BOARDING_RESERVATION_CANCELLED",
                details = "cancellation request",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        require(cancelled) { "Pembatalan ditolak: reservasi tidak aktif atau sesi tidak valid." }
        runCatching { onLocalMutation("RESERVATION_CANCELLED", reservationId) }
    }

    private fun requireOperator(actor: AuthenticatedUser) {
        requireCurrentSession(actor)
        require(actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR, StaffRole.KASIR)) {
            "Role Karyawan tidak diizinkan membuat reservasi."
        }
    }

    private fun requireCurrentSession(actor: AuthenticatedUser) {
        require(isCurrentSession(actor)) { "Sesi tidak valid atau sudah berakhir. Silakan login kembali." }
    }
}
