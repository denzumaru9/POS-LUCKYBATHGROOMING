package com.luckybathgrooming.pos.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckybathgrooming.pos.data.local.HppSettingsEntity
import com.luckybathgrooming.pos.data.local.BoardingRateSettingsEntity
import com.luckybathgrooming.pos.data.local.CustomerEntity
import com.luckybathgrooming.pos.data.local.CatEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.repository.TransactionRepository
import com.luckybathgrooming.pos.data.local.StaffUserEntity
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BoardingStayRepositoryRoomTest {
    private lateinit var database: PosDatabase
    private lateinit var repository: BoardingStayRepository
    private lateinit var admin: AuthenticatedUser
    private var customerId = 0L
    private var catId = 0L

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), PosDatabase::class.java
        ).allowMainThreadQueries().build()
        val userId = database.staffUserDao().insert(
            StaffUserEntity(
                displayName = "Admin", username = "boarding.admin", role = StaffRole.ADMIN.name,
                passwordSalt = "salt", passwordHash = "hash",
                createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        admin = AuthenticatedUser(userId, "Admin", "boarding.admin", StaffRole.ADMIN)
        customerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Pemilik", createdAtEpochMillis = 2L)
        )
        catId = database.customerCatDao().insertCat(
            CatEntity(customerId = customerId, name = "Mochi", createdAtEpochMillis = 3L)
        )
        database.boardingRateSettingsDao().save(
            BoardingRateSettingsEntity(vipRateRupiahPerDay = 85000L, normalRateRupiahPerDay = 60000L)
        )
        database.hppSettingsDao().save(HppSettingsEntity(ratePercent = 30, boardingRatePercent = 25))
        repository = BoardingStayRepository(
            database.boardingStayDao(), database.customerCatDao(), database.boardingRateSettingsDao(),
            TransactionRepository(database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database), database
        ) { true }
    }

    @After fun tearDown() = database.close()

    @Test
    fun checkInSnapshotsConfiguredClassRateAndPreventsDuplicateActiveStay() = runBlocking {
        val id = repository.checkIn(admin, customerId, catId, BoardingClass.VIP, 100L)
        assertTrue(id > 0L)
        assertEquals(85000L, database.boardingStayDao().getById(id)!!.dailyRateSnapshotRupiah)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 101L) }
        }
        Unit
    }

    @Test
    fun checkInAssignsRoomAndRejectsRoomAtCapacity() = runBlocking {
        val roomId = database.boardingRoomDao().insert(
            com.luckybathgrooming.pos.data.local.BoardingRoomEntity(
                roomCode = "R1", name = "Room 1", capacity = 1,
                createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        val firstStayId = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L, roomId)
        assertEquals(roomId, database.boardingStayDao().getById(firstStayId)!!.roomId)

        val secondCatId = database.customerCatDao().insertCat(
            CatEntity(customerId = customerId, name = "Milo", createdAtEpochMillis = 4L)
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.checkIn(admin, customerId, secondCatId, BoardingClass.NORMAL, 101L, roomId) }
        }
        assertEquals(1, database.boardingStayDao().getActiveStays().size)
        assertTrue(database.auditEventDao().latest(10).any { it.eventType == "BOARDING_CHECKIN_DENIED" })
    }

    @Test
    fun checkoutUsesSavedRateAndDurationAndAudits() = runBlocking {
        val id = repository.checkIn(admin, customerId, catId, BoardingClass.VIP, 100L)
        val quote = repository.checkout(
            admin, id, 100L + 30L * 60L * 60L * 1000L
        )
        assertEquals(2L, quote.billableDays)
        assertEquals(85000L, quote.dailyRateSnapshotRupiah)
        assertEquals(170000L, quote.totalAmountRupiah)
        val stay = database.boardingStayDao().getById(id)!!
        assertEquals(170000L, stay.totalAmountSnapshotRupiah)
        assertEquals(2L, stay.billableDaysSnapshot)
        assertEquals("CHECKED_OUT", stay.status)
        assertEquals(admin.userId, stay.checkedOutByUserId)
        val auditEvents = database.auditEventDao().latest(10)
        val checkInAudit = auditEvents.first { it.eventType == "BOARDING_CHECKIN" }
        val checkoutAudit = auditEvents.first { it.eventType == "BOARDING_CHECKOUT" }
        assertEquals(admin.userId, checkInAudit.actorUserId)
        assertTrue(checkInAudit.details.contains("stayId=$id"))
        assertEquals(admin.userId, checkoutAudit.actorUserId)
        assertTrue(checkoutAudit.details.contains("stayId=$id"))
    }

    @Test
    fun failedBillCreationRollsBackCheckoutAndAudit() = runBlocking {
        val id = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L)
        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_boarding_bill_insert
            BEFORE INSERT ON pos_transactions
            BEGIN
                SELECT RAISE(ABORT, 'forced bill insert failure');
            END
            """.trimIndent()
        )

        assertThrows(RuntimeException::class.java) {
            runBlocking {
                repository.checkoutAndCreateBill(
                    admin, id, 100L + 24L * 60L * 60L * 1000L
                )
            }
        }

        assertEquals("ACTIVE", database.boardingStayDao().getById(id)!!.status)
        assertEquals(null, database.boardingStayDao().getById(id)!!.checkOutEpochMillis)
        assertEquals(0, database.transactionDao().observeTransactions().first().size)
        assertTrue(database.auditEventDao().latest(20).none {
            it.eventType == "BOARDING_CHECKOUT"
        })
    }

    @Test
    fun checkInRequiresConfiguredRateAndMatchingCatOwner() = runBlocking {
        database.boardingRateSettingsDao().save(BoardingRateSettingsEntity())
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 10L) }
        }
        val anotherCustomer = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Customer lain", createdAtEpochMillis = 4L)
        )
        database.boardingRateSettingsDao().save(
            BoardingRateSettingsEntity(vipRateRupiahPerDay = 85000L, normalRateRupiahPerDay = 60000L)
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.checkIn(admin, anotherCustomer, catId, BoardingClass.VIP, 10L) }
        }
        Unit
    }

    @Test
    fun checkoutAndCreateBillLinksOneUnpaidBoardingLine() = runBlocking {
        val id = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L)
        val (quote, transactionId) = repository.checkoutAndCreateBill(
            admin, id, 100L + 24L * 60L * 60L * 1000L
        )
        assertEquals(60000L, quote.totalAmountRupiah)
        val bill = database.transactionDao().getTransaction(transactionId)!!
        assertEquals(60000L, bill.totalAmount)
        assertEquals("UNPAID", bill.status)
        val lines = database.transactionDao().getLines(transactionId)
        assertEquals(1, lines.size)
        assertEquals("Penitipan", lines.single().category)
        assertEquals(catId, lines.single().catId)
        assertEquals(true, lines.single().hppEligibleSnapshot)
        assertEquals(25, lines.single().hppRateSnapshot)
        assertEquals(60000L, lines.single().hppBasisSnapshot)
        assertEquals(1500000L, lines.single().hppAmountNumeratorSnapshot)
        assertEquals(transactionId, database.boardingStayDao().getById(id)!!.transactionId)
        assertEquals(1, database.transactionDao().observeTransactions().first().size)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.checkoutAndCreateBill(admin, id, 100L + 25L * 60L * 60L * 1000L) }
        }
        assertEquals(1, database.transactionDao().observeTransactions().first().size)
    }

    @Test
    fun checkoutAppendsBoardingToExistingCustomerBillAndKeepsPaymentHistory() = runBlocking {
        val stayId = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L)
        val transactionRepository = TransactionRepository(
            database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database
        )
        val groomingTransactionId = transactionRepository.createBill(
            customerId = customerId,
            lines = listOf(NewTransactionLine("Grooming", "Grooming Basic", 1, 100000L, catId = catId)),
            paymentAmount = 25000L,
            paymentMethod = "Tunai",
            nowEpochMillis = 110L,
            actor = admin
        )

        val quote = repository.checkoutAndAppendToBill(
            admin, stayId, groomingTransactionId, 100L + 24L * 60L * 60L * 1000L
        )

        val bill = database.transactionDao().getTransaction(groomingTransactionId)!!
        val lines = database.transactionDao().getLines(groomingTransactionId)
        val payments = database.transactionDao().getPayments(groomingTransactionId)
        assertEquals(60000L, quote.totalAmountRupiah)
        assertEquals(160000L, bill.totalAmount)
        assertEquals("PARTIAL", bill.status)
        assertEquals(1, database.transactionDao().observeTransactions().first().size)
        assertEquals(listOf("Grooming", "Penitipan"), lines.map { it.category })
        assertEquals(listOf(100000L, 60000L), lines.map { it.lineTotalSnapshot })
        assertEquals(1, payments.size)
        assertEquals(25000L, payments.single().amount)
        assertEquals(groomingTransactionId, database.boardingStayDao().getById(stayId)!!.transactionId)
        assertTrue(database.auditEventDao().latest(30).any { it.eventType == "BOARDING_BILL_LINKED" })
    }

    @Test
    fun appendToAnotherCustomersBillRollsBackBoardingCheckout() = runBlocking {
        val stayId = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L)
        val otherCustomerId = database.customerCatDao().insertCustomer(
            CustomerEntity(name = "Customer berbeda", createdAtEpochMillis = 5L)
        )
        val otherCatId = database.customerCatDao().insertCat(
            CatEntity(customerId = otherCustomerId, name = "Luna", createdAtEpochMillis = 6L)
        )
        val transactionRepository = TransactionRepository(
            database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database
        )
        val otherBillId = transactionRepository.createBill(
            customerId = otherCustomerId,
            lines = listOf(NewTransactionLine("Grooming", "Grooming Basic", 1, 100000L, catId = otherCatId)),
            paymentAmount = 0L,
            paymentMethod = "",
            nowEpochMillis = 110L,
            actor = admin
        )

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.checkoutAndAppendToBill(
                    admin, stayId, otherBillId, 100L + 24L * 60L * 60L * 1000L
                )
            }
        }

        assertEquals("ACTIVE", database.boardingStayDao().getById(stayId)!!.status)
        assertEquals(null, database.boardingStayDao().getById(stayId)!!.transactionId)
        assertEquals(100000L, database.transactionDao().getTransaction(otherBillId)!!.totalAmount)
        assertEquals(1, database.transactionDao().getLines(otherBillId).size)
        assertTrue(database.auditEventDao().latest(30).none { it.eventType == "BOARDING_CHECKOUT" })
    }

    @Test
    fun appendToPaidBillRollsBackBoardingCheckout() = runBlocking {
        val stayId = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L)
        val transactionRepository = TransactionRepository(
            database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database
        )
        val paidBillId = transactionRepository.createBill(
            customerId = customerId,
            lines = listOf(NewTransactionLine("Grooming", "Grooming Basic", 1, 100000L, catId = catId)),
            paymentAmount = 100000L,
            paymentMethod = "Tunai",
            nowEpochMillis = 110L,
            actor = admin
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.checkoutAndAppendToBill(
                    admin, stayId, paidBillId, 100L + 24L * 60L * 60L * 1000L
                )
            }
        }
        assertEquals("ACTIVE", database.boardingStayDao().getById(stayId)!!.status)
        assertEquals(null, database.boardingStayDao().getById(stayId)!!.transactionId)
        assertEquals(1, database.transactionDao().observeTransactions().first().size)
        assertTrue(database.auditEventDao().latest(30).none { it.eventType == "BOARDING_CHECKOUT" })
    }

    @Test
    fun invalidSessionCannotCheckInOrCheckout() = runBlocking {
        val invalidRepository = BoardingStayRepository(
            database.boardingStayDao(), database.customerCatDao(), database.boardingRateSettingsDao(),
            TransactionRepository(database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database), database
        ) { false }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { invalidRepository.checkIn(admin, customerId, catId, BoardingClass.VIP, 10L) }
        }
        val id = repository.checkIn(admin, customerId, catId, BoardingClass.VIP, 100L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { invalidRepository.checkout(admin, id, 100L + 6L * 60L * 60L * 1000L) }
        }
        assertEquals("ACTIVE", database.boardingStayDao().getById(id)!!.status)
    }

    @Test
    fun employeeRoleCannotCheckInOrCheckoutBoarding() = runBlocking {
        val employeeId = database.staffUserDao().insert(
            StaffUserEntity(
                displayName = "Karyawan", username = "employee.boarding", role = StaffRole.KARYAWAN.name,
                passwordSalt = "salt", passwordHash = "hash",
                createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        val employee = AuthenticatedUser(employeeId, "Karyawan", "employee.boarding", StaffRole.KARYAWAN)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.checkIn(employee, customerId, catId, BoardingClass.NORMAL, 10L) }
        }
        assertTrue(database.boardingStayDao().getActiveStays().isEmpty())
    }

    @Test
    fun checkoutCannotBeRepeated() = runBlocking {
        val id = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L)
        repository.checkout(admin, id, 100L + 6L * 60L * 60L * 1000L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.checkout(admin, id, 100L + 7L * 60L * 60L * 1000L) }
        }
        Unit
    }

    @Test
    fun checkoutHppSnapshotsConfiguredBoardingRateAndDoesNotRewriteOldBill() = runBlocking {
        val id = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 100L)
        val (_, transactionId) = repository.checkoutAndCreateBill(
            admin, id, 100L + 24L * 60L * 60L * 1000L
        )
        val oldLine = database.transactionDao().getLines(transactionId).single()
        database.hppSettingsDao().save(HppSettingsEntity(ratePercent = 30, boardingRatePercent = 40))
        val nextId = repository.checkIn(admin, customerId, catId, BoardingClass.NORMAL, 200L + 30L * 60L * 60L * 1000L)
        val (_, nextTransactionId) = repository.checkoutAndCreateBill(
            admin, nextId, 200L + 60L * 60L * 60L * 1000L
        )
        val nextLine = database.transactionDao().getLines(nextTransactionId).single()
        assertEquals(25, oldLine.hppRateSnapshot)
        assertEquals(60000L, oldLine.hppBasisSnapshot)
        assertEquals(1500000L, oldLine.hppAmountNumeratorSnapshot)
        assertEquals(40, nextLine.hppRateSnapshot)
        assertEquals(120000L, nextLine.hppBasisSnapshot)
        assertEquals(4800000L, nextLine.hppAmountNumeratorSnapshot)
    }

}
