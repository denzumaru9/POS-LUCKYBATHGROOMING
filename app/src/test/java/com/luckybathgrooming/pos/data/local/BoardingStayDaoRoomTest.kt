package com.luckybathgrooming.pos.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BoardingStayDaoRoomTest {
    private lateinit var database: PosDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), PosDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After fun tearDown() = database.close()

    @Test
    fun stayPersistsRateAndCheckoutSnapshotsAndCanLinkBillOnlyOnce() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Pemilik", phone = "0812", createdAtEpochMillis = 10L)
        )
        val catId = database.customerCatDao().insertCat(
            CatEntity(customerId = customerId, name = "Mochi", createdAtEpochMillis = 11L)
        )
        val stayId = database.boardingStayDao().insert(
            BoardingStayEntity(
                customerId = customerId,
                catId = catId,
                boardingClass = "VIP",
                checkInEpochMillis = 100L,
                dailyRateSnapshotRupiah = 85000L,
                createdByUserId = 7L
            )
        )

        val active = database.boardingStayDao().getById(stayId)
        assertNotNull(active)
        assertEquals("ACTIVE", active!!.status)
        assertEquals(85000L, active.dailyRateSnapshotRupiah)
        assertEquals(stayId, database.boardingStayDao().getActiveForCat(catId)!!.stayId)

        val checkout = database.boardingStayDao().markCheckedOut(
            actorId = 7L,
            stayId = stayId,
            checkOutEpochMillis = 24L * 60L * 60L * 1000L + 6L * 60L * 60L * 1000L,
            billableDays = 2L,
            totalAmount = 170000L
        )
        assertEquals(1, checkout)
        assertEquals(0, database.boardingStayDao().markCheckedOut(7L, stayId, 200L, 1L, 85000L))

        val completed = database.boardingStayDao().getById(stayId)!!
        assertEquals("CHECKED_OUT", completed.status)
        assertEquals(2L, completed.billableDaysSnapshot)
        assertEquals(170000L, completed.totalAmountSnapshotRupiah)
        assertEquals(7L, completed.checkedOutByUserId)
        assertEquals(85000L, completed.dailyRateSnapshotRupiah)

        val transactionId = database.transactionDao().insertTransaction(PosTransactionEntity(transactionCode = "TEST-BOARDING-001", customerId = customerId, customerNameSnapshot = "Pemilik", customerPhoneSnapshot = "0812", createdAtEpochMillis = 200L, subtotal = 170000L, totalAmount = 170000L, status = "UNPAID"))
        assertEquals(1, database.boardingStayDao().linkBillOnce(stayId, transactionId))
        assertEquals(0, database.boardingStayDao().linkBillOnce(stayId, 1000L))
        assertEquals(transactionId, database.boardingStayDao().getById(stayId)!!.transactionId)
    }

    @Test
    fun unknownCustomerOrCatCannotBeStored() = runBlocking {
        val exception = runCatching {
            database.boardingStayDao().insert(
                BoardingStayEntity(
                    customerId = 123L, catId = 456L, boardingClass = "NORMAL",
                    checkInEpochMillis = 1L, dailyRateSnapshotRupiah = 50000L
                )
            )
        }.exceptionOrNull()
        assertNotNull(exception)
    }

    @Test
    fun activeStayQueryReturnsOnlyActiveRecords() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Pemilik", createdAtEpochMillis = 1L)
        )
        val catId = database.customerCatDao().insertCat(
            CatEntity(customerId = customerId, name = "Mochi", createdAtEpochMillis = 2L)
        )
        val stayId = database.boardingStayDao().insert(
            BoardingStayEntity(customerId = customerId, catId = catId, boardingClass = "NORMAL", checkInEpochMillis = 3L, dailyRateSnapshotRupiah = 50000L)
        )
        assertEquals(1, database.boardingStayDao().countActiveForCat(catId))
        database.boardingStayDao().markCheckedOut(7L, stayId, 4L, 1L, 50000L)
        assertNull(database.boardingStayDao().getActiveForCat(catId))
        assertTrue(database.boardingStayDao().getActiveStays().isEmpty())
    }
}
