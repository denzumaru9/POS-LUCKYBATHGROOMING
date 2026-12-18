package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.BoardingRoomDao
import com.luckybathgrooming.pos.data.local.BoardingRoomEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow

/** Admin/Creator-only local master data for boarding rooms and capacity. */
class BoardingRoomRepository(
    private val dao: BoardingRoomDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean
) {
    fun observeRooms(): Flow<List<BoardingRoomEntity>> = dao.observeAll()
    fun observeActiveRooms(): Flow<List<BoardingRoomEntity>> = dao.observeActive()

    suspend fun saveRoom(
        actor: AuthenticatedUser,
        roomId: Long = 0L,
        roomCode: String,
        name: String,
        capacity: Int,
        nowEpochMillis: Long
    ): Long {
        requireManager(actor)
        require(roomCode.trim().matches(Regex("[A-Za-z0-9_-]{2,20}"))) { "Kode kamar 2-20 karakter dan hanya boleh berisi huruf, angka, - atau _." }
        require(name.isNotBlank() && name.trim().length <= 60) { "Nama kamar wajib diisi (maksimal 60 karakter)." }
        require(capacity in 1..100) { "Kapasitas kamar harus antara 1 dan 100 kucing." }
        require(nowEpochMillis >= 0L && roomId >= 0L) { "Waktu atau ID kamar tidak valid." }
        val normalizedCode = roomCode.trim().uppercase()
        val existing = roomId.takeIf { it > 0L }?.let { dao.getById(it) }
        require(roomId == 0L || existing != null) { "Kamar tidak ditemukan." }
        val savedId = dao.saveAuthorized(
            actorId = actor.userId,
            expectedRole = actor.role.name,
            room = BoardingRoomEntity(
                roomId = roomId,
                roomCode = normalizedCode,
                name = name.trim(),
                capacity = capacity,
                active = existing?.active ?: true,
                createdAtEpochMillis = existing?.createdAtEpochMillis ?: nowEpochMillis,
                updatedAtEpochMillis = nowEpochMillis,
                updatedByUserId = actor.userId
            ),
            audit = AuditEventEntity(
                actorUserId = actor.userId, subjectUserId = roomId.takeIf { it > 0L },
                eventType = "BOARDING_ROOM_SAVED", details = "room save",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        require(savedId > 0L) { "Simpan kamar ditolak: role tidak valid, kode duplikat, atau kapasitas di bawah okupansi aktif." }
        return savedId
    }

    suspend fun deactivateRoom(actor: AuthenticatedUser, roomId: Long, nowEpochMillis: Long) {
        requireManager(actor)
        require(roomId > 0L && nowEpochMillis >= 0L) { "ID kamar atau waktu tidak valid." }
        val saved = dao.deactivateAuthorized(
            actor.userId, actor.role.name, roomId, nowEpochMillis,
            AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = roomId,
                eventType = "BOARDING_ROOM_DEACTIVATED",
                details = "deactivate room",
                occurredAtEpochMillis = nowEpochMillis
            )
        )
        require(saved) { "Kamar tidak dapat dinonaktifkan: sesi/role tidak valid, kamar sudah nonaktif, atau masih memiliki penitipan aktif." }
    }

    private fun requireManager(actor: AuthenticatedUser) {
        require(isCurrentSession(actor) && actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            "Hanya sesi Admin/Creator aktif yang dapat mengelola master kamar."
        }
    }
}
