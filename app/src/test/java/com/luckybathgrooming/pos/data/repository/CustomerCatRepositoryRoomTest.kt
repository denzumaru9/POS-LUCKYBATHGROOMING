package com.luckybathgrooming.pos.data.repository

import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.luckybathgrooming.pos.data.local.PosDatabase
import kotlinx.coroutines.runBlocking
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CustomerCatRepositoryRoomTest {
    private lateinit var database: PosDatabase
    private lateinit var repository: CustomerCatRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PosDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = CustomerCatRepository(database.customerCatDao(), database.auditEventDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun customerAndCatCreationAreAttributedInAuditLog() = runBlocking {
        val customerId = repository.addCustomer("Audit Owner", "", 1L, actorUserId = 21L)
        val catId = repository.addCat(customerId, "Milo", "", 2L, actorUserId = 22L)
        val events = database.auditEventDao().latest(10).associateBy { it.eventType }
        assertEquals(21L, events["CUSTOMER_CREATED"]?.actorUserId)
        assertEquals(customerId, events["CUSTOMER_CREATED"]?.subjectUserId)
        assertEquals(22L, events["CAT_CREATED"]?.actorUserId)
        assertEquals(catId, events["CAT_CREATED"]?.subjectUserId)
    }

    @Test
    fun catCannotBeSavedWithoutAnExistingCustomer() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.addCat(
                    customerId = -999L,
                    name = "Milo",
                    notes = "",
                    nowEpochMillis = 1L
                )
            }
        }
        assertEquals(0, database.query("SELECT * FROM cats", null).use { it.count })
    }

    @Test
    fun blankCatNameIsRejectedWithoutWritingCatRow() = runBlocking {
        val customerId = repository.addCustomer("Pemilik Milo", "", 1L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.addCat(
                    customerId = customerId,
                    name = "   ",
                    notes = "",
                    nowEpochMillis = 2L
                )
            }
        }
        assertEquals(0, database.query("SELECT * FROM cats", null).use { it.count })
    }

    @Test
    fun directDaoInsertRejectsCatWithMissingCustomerForeignKey() = runBlocking {
        assertThrows(Exception::class.java) {
            runBlocking {
                database.customerCatDao().insertCat(
                    com.luckybathgrooming.pos.data.local.CatEntity(
                        customerId = -999L,
                        name = "Milo",
                        notes = "",
                        createdAtEpochMillis = 1L
                    )
                )
            }
        }
        assertEquals(0, database.query("SELECT * FROM cats", null).use { it.count })
    }

    @Test
    fun catIsSavedWithRequiredCustomerRelationship() = runBlocking {
        val customerId = repository.addCustomer("Pemilik Milo", "08123456789", 1L)
        val catId = repository.addCat(customerId, "Milo", "", 2L)

        val cat = database.customerCatDao().getCat(catId)
        assertEquals(customerId, cat?.customerId)
        assertEquals("Milo", cat?.name)
    }

    @Test
    fun blankCustomerNameIsRejectedBeforeCatCanBeRegistered() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addCustomer("   ", "", 1L) }
        }
        assertEquals(0, database.query("SELECT * FROM customers", null).use { it.count })
        assertEquals(0, database.query("SELECT * FROM cats", null).use { it.count })
    }

    @Test
    fun customerAndCatWritesRejectInvalidSessionWhenStrictModeEnabled() = runBlocking {
        val strictRepository = CustomerCatRepository(
            database.customerCatDao(), database.auditEventDao(),
            isCurrentSession = { false }, enforceCurrentSession = true
        )
        val actor = AuthenticatedUser(91L, "Cashier", "cashier", StaffRole.KASIR)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { strictRepository.addCustomer("Blocked", "", 1L, actor = actor) }
        }
        assertEquals(0, database.query("SELECT * FROM customers", null).use { it.count })
    }
}
