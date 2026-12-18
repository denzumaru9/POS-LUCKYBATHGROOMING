package com.luckybathgrooming.pos.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.local.StaffUserEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BoardingRateSettingsRepositoryRoomTest {
    private lateinit var database: PosDatabase
    private lateinit var repository: BoardingRateSettingsRepository
    private lateinit var admin: AuthenticatedUser

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), PosDatabase::class.java
        ).allowMainThreadQueries().build()
        val id = runBlocking {
            database.staffUserDao().insert(StaffUserEntity(
                displayName = "Admin Boarding", username = "admin.boarding", role = StaffRole.ADMIN.name,
                passwordSalt = "salt", passwordHash = "hash",
                createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            ))
        }
        admin = AuthenticatedUser(id, "Admin Boarding", "admin.boarding", StaffRole.ADMIN)
        repository = BoardingRateSettingsRepository(database.boardingRateSettingsDao()) { true }
    }

    @After fun tearDown() { database.close() }

    @Test fun ratesAreLocalPersistentAndAuditLogged() = runBlocking {
        assertEquals(BoardingRates(0L, 0L), repository.currentRates())
        repository.saveRates(admin, 85000L, 60000L, 20L)
        assertEquals(BoardingRates(85000L, 60000L), repository.currentRates())
        val events = database.auditEventDao().latest(10)
        val savedEvent = events.first { it.eventType == "BOARDING_RATES_UPDATED" }
        assertTrue(savedEvent.details.contains("VIP=85000"))
        assertTrue(savedEvent.details.contains("Normal=60000"))
    }

    @Test fun negativeRatesAreRejectedAndNotPersisted() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.saveRates(admin, -1L, 60000L, 20L) }
        }
        assertEquals(BoardingRates(0L, 0L), runBlocking { repository.currentRates() })
    }

    @Test fun invalidSessionCannotChangeRates() {
        val invalid = BoardingRateSettingsRepository(database.boardingRateSettingsDao()) { false }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { invalid.saveRates(admin, 85000L, 60000L, 20L) }
        }
        assertEquals(BoardingRates(0L, 0L), runBlocking { repository.currentRates() })
    }

    @Test fun inactiveAdminIsDeniedAndAccessAttemptAudited() = runBlocking {
        database.staffUserDao().setActive(admin.userId, false, 30L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.saveRates(admin, 85000L, 60000L, 40L) }
        }
        assertEquals(BoardingRates(0L, 0L), repository.currentRates())
        assertEquals("BOARDING_RATE_ACCESS_DENIED", database.auditEventDao().latest(1).single().eventType)
    }
}
