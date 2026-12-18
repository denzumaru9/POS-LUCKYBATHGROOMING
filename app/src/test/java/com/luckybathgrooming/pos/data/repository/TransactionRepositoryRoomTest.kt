package com.luckybathgrooming.pos.data.repository

import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import com.luckybathgrooming.pos.data.local.CustomerEntity
import com.luckybathgrooming.pos.data.local.StaffUserEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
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
            .addCallback(PosDatabase.AUDIT_CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(
            database.transactionDao(),
            database.customerCatDao(),
            database.serviceCatalogDao(),
            database
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun transactionWriteRejectsExpiredOrInvalidSession(): Unit = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Session Customer", createdAtEpochMillis = 1L)
        )
        val strictRepository = TransactionRepository(
            database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database,
            isCurrentSession = { false }, enforceCurrentSession = true
        )
        val actor = AuthenticatedUser(91L, "Cashier", "cashier", StaffRole.KASIR)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                strictRepository.createBill(
                    customerId, listOf(NewTransactionLine("Lainnya", "Item", 1, 1000L)),
                    0L, "", 2L, actor = actor
                )
            }
        }
    }

    @Test
    fun databaseRejectsTransactionAndPaymentWhenActorWasDeactivated() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Actor Customer", createdAtEpochMillis = 1L)
        )
        val actorId = database.staffUserDao().insert(
            StaffUserEntity(
                displayName = "Kasir", username = "actor.cashier", role = StaffRole.KASIR.name,
                passwordSalt = "salt", passwordHash = "hash",
                createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        val actor = AuthenticatedUser(actorId, "Kasir", "actor.cashier", StaffRole.KASIR)
        val strictRepository = TransactionRepository(
            database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database,
            isCurrentSession = { true }, enforceCurrentSession = true
        )
        val transactionId = strictRepository.createBill(
            customerId = customerId,
            lines = listOf(NewTransactionLine("Lainnya", "Item", 1, 10000L)),
            paymentAmount = 0L, paymentMethod = "", nowEpochMillis = 2L, actor = actor
        )
        database.staffUserDao().setActive(actorId, false, 3L)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                strictRepository.addPayment(
                    transactionId, 1000L, "Tunai", 4L, actor = actor
                )
            }
        }
        assertEquals(0, database.transactionDao().getPayments(transactionId).size)
        assertEquals("UNPAID", database.transactionDao().getTransaction(transactionId)!!.status)
    }

    @Test
    fun employeeRoleCannotCreateOrPayPosTransactions() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Employee Customer", createdAtEpochMillis = 1L)
        )
        val employeeId = database.staffUserDao().insert(
            StaffUserEntity(
                displayName = "Karyawan", username = "employee.pos", role = StaffRole.KARYAWAN.name,
                passwordSalt = "salt", passwordHash = "hash",
                createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        val employee = AuthenticatedUser(employeeId, "Karyawan", "employee.pos", StaffRole.KARYAWAN)
        val strictRepository = TransactionRepository(
            database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database,
            isCurrentSession = { true }, enforceCurrentSession = true
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                strictRepository.createBill(
                    customerId,
                    listOf(NewTransactionLine("Lainnya", "Item", 1, 1000L)),
                    0L, "", 2L, actor = employee
                )
            }
        }
        assertEquals(0, database.transactionDao().observeTransactions().first().size)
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
            nowEpochMillis = 10L,
            actorUserId = 77L
        )

        val bill = repository.getTransaction(transactionId)
        val lines = repository.getLines(transactionId)
        val payments = repository.getPayments(transactionId)

        assertNotNull(bill)
        assertEquals(120_000L, bill?.totalAmount)
        assertEquals("PARTIAL", bill?.status)
        assertEquals(2, lines.size)
        assertEquals("Milo", lines.first().catNameSnapshot)
        assertEquals(false, lines.first().hppEligibleSnapshot)
        assertEquals(false, lines.last().hppEligibleSnapshot)
        assertEquals(50_000L, payments.single().amount)
        assertEquals("Tunai", payments.single().method)
        assertEquals(77L, payments.single().recordedByUserId)
        val billAudit = database.auditEventDao().latest(10).first { it.eventType == "POS_BILL_CREATED" }
        assertEquals(77L, billAudit.actorUserId)
        assertEquals(transactionId, billAudit.subjectUserId)
        assertEquals("customerId=$customerId; total=120000; initialPayment=50000", billAudit.details)
    }


    @Test
    fun laterPaymentStoresActorAttribution() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Payment Customer", createdAtEpochMillis = 1L)
        )
        val transactionId = repository.createBill(
            customerId = customerId,
            lines = listOf(NewTransactionLine("Lainnya", "Produk", 1, 25_000L)),
            paymentAmount = 0L,
            paymentMethod = "",
            nowEpochMillis = 1L
        )
        repository.addPayment(
            transactionId = transactionId,
            amount = 10_000L,
            method = "Tunai",
            receivedAtEpochMillis = 2L,
            actorUserId = 88L
        )
        assertEquals(88L, repository.getPayments(transactionId).single().recordedByUserId)
        val audit = database.auditEventDao().latest(10).first { it.eventType == "POS_PAYMENT_RECORDED" }
        assertEquals(88L, audit.actorUserId)
        assertEquals(transactionId, audit.subjectUserId)
    }

    @Test
    fun createBillFromCatalogUsesCurrentMasterPriceAndStoresSnapshot() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Catalog Customer", createdAtEpochMillis = 1L)
        )
        val catId = database.customerCatDao().insertCat(
            com.luckybathgrooming.pos.data.local.CatEntity(
                customerId = customerId,
                name = "Luna",
                createdAtEpochMillis = 1L
            )
        )
        val catalogItemId = database.serviceCatalogDao().insert(
            com.luckybathgrooming.pos.data.local.ServiceCatalogEntity(
                itemCode = "GRM-001",
                name = "Grooming Standard",
                category = " gRoOmInG ",
                unit = "sesi",
                priceRupiah = 125_000L,
                hppEligible = true,
                createdAtEpochMillis = 1L,
                updatedAtEpochMillis = 1L
            )
        )

        database.hppSettingsDao().save(com.luckybathgrooming.pos.data.local.HppSettingsEntity(ratePercent = 30, updatedAtEpochMillis = 2L))
        val transactionId = repository.createBillFromCatalog(
            customerId = customerId,
            catalogItems = listOf(CatalogTransactionLine(catalogItemId, quantity = 1, catId = catId)),
            paymentAmount = 0L,
            paymentMethod = "",
            nowEpochMillis = 2L
        )
        val savedLine = repository.getLines(transactionId).single()
        // Changing the Admin rate must not rewrite an already-created transaction snapshot.
        database.hppSettingsDao().save(com.luckybathgrooming.pos.data.local.HppSettingsEntity(ratePercent = 40, updatedAtEpochMillis = 3L))
        val nextTransactionId = repository.createBillFromCatalog(
            customerId = customerId,
            catalogItems = listOf(CatalogTransactionLine(catalogItemId, quantity = 2, catId = catId)),
            paymentAmount = 0L,
            paymentMethod = "",
            nowEpochMillis = 3L
        )
        val nextSavedLine = repository.getLines(nextTransactionId).single()

        assertEquals(30, savedLine.hppRateSnapshot)
        assertEquals(125_000L, savedLine.hppBasisSnapshot)
        assertEquals(3_750_000L, savedLine.hppAmountNumeratorSnapshot)
        assertEquals(40, nextSavedLine.hppRateSnapshot)
        assertEquals(250_000L, nextSavedLine.hppBasisSnapshot)
        assertEquals(10_000_000L, nextSavedLine.hppAmountNumeratorSnapshot)

        assertEquals("Grooming", savedLine.category)
        assertEquals("Grooming Standard", savedLine.itemNameSnapshot)
        assertEquals(125_000L, savedLine.unitPriceSnapshot)
        assertEquals(125_000L, savedLine.lineTotalSnapshot)
        assertEquals("Luna", savedLine.catNameSnapshot)
        assertEquals(catalogItemId, savedLine.catalogItemId)
        assertEquals(true, savedLine.hppEligibleSnapshot)
        assertEquals(30, savedLine.hppRateSnapshot)
        assertEquals(125_000L, savedLine.hppBasisSnapshot)
        assertEquals(3_750_000L, savedLine.hppAmountNumeratorSnapshot)
    }

    @Test
    fun sameDisplayNameWithDifferentCatalogIdsRemainDistinctInTransactionLines() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Duplicate Name Customer", createdAtEpochMillis = 1L)
        )
        val firstId = database.serviceCatalogDao().insert(
            com.luckybathgrooming.pos.data.local.ServiceCatalogEntity(
                itemCode = "FOOD-001", name = "Snack", category = "Produk", unit = "pcs",
                priceRupiah = 12000L, createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        val secondId = database.serviceCatalogDao().insert(
            com.luckybathgrooming.pos.data.local.ServiceCatalogEntity(
                itemCode = "FOOD-002", name = "Snack", category = "Produk", unit = "pcs",
                priceRupiah = 15000L, createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        val transactionId = repository.createBillFromCatalog(
            customerId = customerId,
            catalogItems = listOf(CatalogTransactionLine(firstId, 1), CatalogTransactionLine(secondId, 1)),
            paymentAmount = 0L,
            paymentMethod = "",
            nowEpochMillis = 3L
        )
        val saved = repository.getLines(transactionId)
        assertEquals(listOf(firstId, secondId), saved.map { it.catalogItemId })
        assertEquals(listOf(12000L, 15000L), saved.map { it.unitPriceSnapshot })
        assertEquals(listOf("Snack", "Snack"), saved.map { it.itemNameSnapshot })
    }

    @Test
    fun createBillFromCatalogRejectsInactiveItem() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Catalog Customer", createdAtEpochMillis = 1L)
        )
        val catalogItemId = database.serviceCatalogDao().insert(
            com.luckybathgrooming.pos.data.local.ServiceCatalogEntity(
                itemCode = "PRD-001",
                name = "Snack",
                category = "Produk",
                unit = "pcs",
                priceRupiah = 15_000L,
                active = false,
                createdAtEpochMillis = 1L,
                updatedAtEpochMillis = 1L
            )
        )

        try {
            repository.createBillFromCatalog(
                customerId = customerId,
                catalogItems = listOf(CatalogTransactionLine(catalogItemId, quantity = 1)),
                paymentAmount = 0L,
                paymentMethod = "",
                nowEpochMillis = 2L
            )
            throw AssertionError("Inactive catalog item should not be accepted.")
        } catch (expected: IllegalArgumentException) {
            assertEquals(
                "Item katalog sudah nonaktif dan tidak dapat dipakai pada transaksi baru.",
                expected.message
            )
        }
        assertNull(repository.getTransaction(1L))
    }

    @Test
    fun groomingAndBoardingCategoriesRequireCatRegardlessOfCaseOrWhitespace() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Category Customer", createdAtEpochMillis = 1L)
        )
        listOf(" grooming ", "PENITIPAN").forEachIndexed { index, category ->
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repository.createBill(
                        customerId = customerId,
                        lines = listOf(
                            NewTransactionLine(
                                category = category,
                                itemName = "Service $index",
                                quantity = 1,
                                unitPrice = 10_000L
                            )
                        ),
                        paymentAmount = 0L,
                        paymentMethod = "",
                        nowEpochMillis = 10L + index
                    )
                }
            }
        }
        assertNull(repository.getTransaction(1L))
    }

    @Test
    fun unknownCategoryIsRejectedBeforeBillPersistence() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Unknown Category Customer", createdAtEpochMillis = 1L)
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createBill(
                    customerId = customerId,
                    lines = listOf(NewTransactionLine("Groomming", "Unknown", 1, 10000L)),
                    paymentAmount = 0L,
                    paymentMethod = "",
                    nowEpochMillis = 2L
                )
            }
        }
        assertNull(repository.getTransaction(1L))
    }

    @Test
    fun legacyProductCategoryAliasIsNormalizedToLainnya() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Product Alias Customer", createdAtEpochMillis = 1L)
        )
        val transactionId = repository.createBill(
            customerId = customerId,
            lines = listOf(NewTransactionLine(" Produk ", "Snack", 1, 5000L)),
            paymentAmount = 0L,
            paymentMethod = "",
            nowEpochMillis = 3L
        )
        assertEquals("Lainnya", repository.getLines(transactionId).single().category)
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

    @Test
    fun laterPaymentRejectsInvalidSessionInStrictMode() = runBlocking {
        val customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Strict Payment Customer", createdAtEpochMillis = 1L)
        )
        val transactionId = repository.createBill(
            customerId = customerId,
            lines = listOf(NewTransactionLine("Lainnya", "Produk", 1, 25_000L)),
            paymentAmount = 0L, paymentMethod = "", nowEpochMillis = 1L
        )
        val strictRepository = TransactionRepository(
            database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database,
            isCurrentSession = { false }, enforceCurrentSession = true
        )
        val actor = AuthenticatedUser(91L, "Cashier", "cashier", StaffRole.KASIR)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                strictRepository.addPayment(transactionId, 1_000L, "Tunai", 2L, actor = actor)
            }
        }
        assertEquals(0, database.transactionDao().getPayments(transactionId).size)
    }
}
