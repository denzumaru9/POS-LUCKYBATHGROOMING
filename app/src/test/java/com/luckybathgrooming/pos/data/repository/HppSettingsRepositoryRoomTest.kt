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
class HppSettingsRepositoryRoomTest {
    private lateinit var database: PosDatabase
    private lateinit var repository: HppSettingsRepository
    private lateinit var admin: AuthenticatedUser

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), PosDatabase::class.java
        ).allowMainThreadQueries().build()
        val id = runBlocking {
            database.staffUserDao().insert(StaffUserEntity(
                displayName = "Admin HPP", username = "admin.hpp", role = StaffRole.ADMIN.name,
                passwordSalt = "salt", passwordHash = "hash",
                createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            ))
        }
        admin = AuthenticatedUser(id, "Admin HPP", "admin.hpp", StaffRole.ADMIN)
        repository = HppSettingsRepository(database.hppSettingsDao()) { true }
    }

    @After fun tearDown() { database.close() }

    @Test fun rateIsLocalPersistentAndAuditLogged() = runBlocking {
        assertEquals(0, repository.currentRatePercent())
        repository.saveRate(admin, 30, 20L)
        assertEquals(30, repository.currentRatePercent())
        assertEquals("HPP_SETTINGS_UPDATED", database.auditEventDao().latest(1).single().eventType)
        assertEquals("groomingRatePercent=30; boardingRatePercent=0; settingId=1", database.auditEventDao().latest(1).single().details)
    }

    @Test fun invalidRateOutsideZeroToHundredIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.saveRate(admin, 101, 20L) }
        }
        assertEquals(0, runBlocking { database.hppSettingsDao().getCurrent()?.ratePercent ?: 0 })
    }

    @Test fun reconstructedOrExpiredSessionCannotChangeRate() {
        val repositoryWithInvalidSession = HppSettingsRepository(database.hppSettingsDao()) { false }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repositoryWithInvalidSession.saveRate(admin, 25, 20L) }
        }
        assertEquals(0, runBlocking { database.hppSettingsDao().getCurrent()?.ratePercent ?: 0 })
    }

    @Test fun savingGroomingRatePreservesBoardingRate() = runBlocking {
        repository.saveBoardingRate(admin, 35, 10L)
        repository.saveRate(admin, 40, 20L)
        assertEquals(40, repository.currentRatePercent())
        assertEquals(35, repository.currentBoardingRatePercent())
    }


    @Test fun boardingRatePersistsAndIsAuditLogged() = runBlocking {
        assertEquals(0, repository.currentBoardingRatePercent())
        repository.saveBoardingRate(admin, 35, 50L)
        assertEquals(35, repository.currentBoardingRatePercent())
        assertTrue(database.auditEventDao().latest(10).any {
            it.eventType == "HPP_BOARDING_SETTINGS_UPDATED" && it.details == "boardingRatePercent=35; settingId=1"
        })
    }

    @Test fun boardingRateRejectsInvalidValueAndInvalidSession() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.saveBoardingRate(admin, 101, 50L) }
        }
        val invalid = HppSettingsRepository(database.hppSettingsDao()) { false }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { invalid.saveBoardingRate(admin, 30, 50L) }
        }
        assertEquals(0, runBlocking { repository.currentBoardingRatePercent() })
    }

}
