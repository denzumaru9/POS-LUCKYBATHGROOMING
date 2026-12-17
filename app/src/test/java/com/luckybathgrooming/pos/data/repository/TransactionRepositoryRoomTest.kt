package com.luckybathgrooming.pos.data.repository

import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.luckybathgrooming.pos.data.local.CustomerEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TransactionRepositoryRoomTest {
    private lateinit var database: PosDatabase
    private lateinit var repository: TransactionRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PosDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(
            database.transactionDao(),
            database.customerCatDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createBillPersistsHeaderLinesAndInitialPaymentTogether() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Test Customer", phone = "08123456789", createdAtEpochMillis = 1L)
        )
        val catId = database.customerCatDao().insertCat(
            com.luckybathgrooming.pos.data.local.CatEntity(
                customerId = customerId,
                name = "Milo",
                createdAtEpochMillis = 1L
            )
        )

        val transactionId = repository.createBill(
            customerId = customerId,
            lines = listOf(
                NewTransactionLine(
                    category = "Grooming",
                    itemName = "Grooming Basic",
                    quantity = 1,
                    unitPrice = 100_000L,
                    catId = catId
                ),
                NewTransactionLine(
                    category = "Produk",
                    itemName = "Snack",
                    quantity = 2,
                    unitPrice = 10_000L
                )
            ),
            paymentAmount = 50_000L,
            paymentMethod = "Tunai",
            nowEpochMillis = 10L
        )

        val bill = repository.getTransaction(transactionId)
        val lines = repository.getLines(transactionId)
        val payments = repository.getPayments(transactionId)

        assertNotNull(bill)
        assertEquals(120_000L, bill?.totalAmount)
        assertEquals("PARTIAL", bill?.status)
        assertEquals(2, lines.size)
        assertEquals("Milo", lines.first().catNameSnapshot)
        assertEquals(50_000L, payments.single().amount)
        assertEquals("Tunai", payments.single().method)
    }

    @Test
    fun rejectedBillDoesNotPersistTransactionHeader() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Test Customer", createdAtEpochMillis = 1L)
        )

        try {
            repository.createBill(
                customerId = customerId,
                lines = emptyList(),
                paymentAmount = 0L,
                paymentMethod = "",
                nowEpochMillis = 10L
            )
        } catch (_: IllegalArgumentException) {
            // Expected validation failure before DAO insertion.
        }

        assertNull(repository.getTransaction(1L))
    }
}
