package com.luckybathgrooming.pos.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckybathgrooming.pos.data.local.CatEntity
import com.luckybathgrooming.pos.data.local.CustomerEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.local.StaffUserEntity
import com.luckybathgrooming.pos.data.local.BoardingStayEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BoardingRoomRepositoryRoomTest {
    private lateinit var db: PosDatabase
    private lateinit var repo: BoardingRoomRepository
    private lateinit var admin: AuthenticatedUser

    @Before fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PosDatabase::class.java)
            .addCallback(PosDatabase.AUDIT_CALLBACK).allowMainThreadQueries().build()
        val id = db.staffUserDao().insert(StaffUserEntity(
            displayName = "Admin", username = "room.admin", role = StaffRole.ADMIN.name,
            passwordSalt = "salt", passwordHash = "hash", createdAtEpochMillis = 1, updatedAtEpochMillis = 1
        ))
        admin = AuthenticatedUser(id, "Admin", "room.admin", StaffRole.ADMIN)
        repo = BoardingRoomRepository(db.boardingRoomDao()) { true }
    }

    @After fun tearDown() { db.close() }

    @Test fun createsAndUpdatesRoomWithAudit() = runBlocking {
        val id = repo.saveRoom(admin, roomCode = "vip-01", name = "VIP 01", capacity = 2, nowEpochMillis = 10)
        assertEquals("VIP-01", db.boardingRoomDao().getById(id)!!.roomCode)
        repo.saveRoom(admin, id, "VIP-01", "VIP Suite", 3, 11)
        val room = db.boardingRoomDao().getById(id)!!
        assertEquals("VIP Suite", room.name)
        assertEquals(3, room.capacity)
        assertEquals(2, db.auditEventDao().latest(10).count { it.eventType == "BOARDING_ROOM_SAVED" })
    }

    @Test fun rejectsUnknownExistingRoomId() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.saveRoom(admin, roomId = 999L, roomCode = "R9", name = "Forged", capacity = 1, nowEpochMillis = 10) }
        }
        assertTrue(db.boardingRoomDao().observeAll().first().isEmpty())
    }

    @Test fun rejectsInvalidCapacityAndDuplicateRoomCode() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.saveRoom(admin, roomCode = "A1", name = "A", capacity = 0, nowEpochMillis = 10) }
        }
        repo.saveRoom(admin, roomCode = "A1", name = "Room A", capacity = 2, nowEpochMillis = 10)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.saveRoom(admin, roomCode = "a1", name = "Room B", capacity = 2, nowEpochMillis = 11) }
        }
        Unit
    }

    @Test fun onlyAdminOrCreatorCanManageRooms() = runBlocking {
        val employeeId = db.staffUserDao().insert(StaffUserEntity(
            displayName = "Karyawan", username = "room.employee", role = StaffRole.KARYAWAN.name,
            passwordSalt = "salt", passwordHash = "hash", createdAtEpochMillis = 1, updatedAtEpochMillis = 1
        ))
        val employee = AuthenticatedUser(employeeId, "Karyawan", "room.employee", StaffRole.KARYAWAN)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.saveRoom(employee, roomCode = "R1", name = "Room", capacity = 1, nowEpochMillis = 10) }
        }
        assertTrue(db.boardingRoomDao().observeAll().first().isEmpty())
    }

    @Test fun cannotDeactivateRoomWithActiveStay() = runBlocking {
        val roomId = repo.saveRoom(admin, roomCode = "R1", name = "Room 1", capacity = 2, nowEpochMillis = 10)
        val customerId = db.customerCatDao().insertCustomer(CustomerEntity(name = "Owner", createdAtEpochMillis = 1))
        val catId = db.customerCatDao().insertCat(CatEntity(customerId = customerId, name = "Mochi", createdAtEpochMillis = 2))
        db.boardingStayDao().insert(BoardingStayEntity(
            customerId = customerId, catId = catId, roomId = roomId, boardingClass = "NORMAL",
            checkInEpochMillis = 20, dailyRateSnapshotRupiah = 50000, createdByUserId = admin.userId
        ))
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.deactivateRoom(admin, roomId, 30) } }
        assertTrue(db.boardingRoomDao().getById(roomId)!!.active)
    }

    @Test fun capacityCannotBeReducedBelowActiveOccupancy() = runBlocking {
        val roomId = repo.saveRoom(admin, roomCode = "R1", name = "Room 1", capacity = 2, nowEpochMillis = 10)
        val customerId = db.customerCatDao().insertCustomer(CustomerEntity(name = "Owner", createdAtEpochMillis = 1))
        val catA = db.customerCatDao().insertCat(CatEntity(customerId = customerId, name = "Mochi", createdAtEpochMillis = 2))
        val catB = db.customerCatDao().insertCat(CatEntity(customerId = customerId, name = "Milo", createdAtEpochMillis = 3))
        for (catId in listOf(catA, catB)) db.boardingStayDao().insert(BoardingStayEntity(
            customerId = customerId, catId = catId, roomId = roomId, boardingClass = "NORMAL",
            checkInEpochMillis = 20, dailyRateSnapshotRupiah = 50000, createdByUserId = admin.userId
        ))
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.saveRoom(admin, roomId, "R1", "Room 1", 1, 30) }
        }
        assertEquals(2, db.boardingRoomDao().getById(roomId)!!.capacity)
    }
}
