package com.luckybathgrooming.pos.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckybathgrooming.pos.data.local.PosDatabase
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

@RunWith(RobolectricTestRunner::class)
class FinanceEntryRepositoryRoomTest {
    private lateinit var db: PosDatabase
    private lateinit var repo: FinanceEntryRepository
    private lateinit var admin: AuthenticatedUser
    private lateinit var cashier: AuthenticatedUser

    @Before fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PosDatabase::class.java)
            .addCallback(PosDatabase.AUDIT_CALLBACK).allowMainThreadQueries().build()
        val adminId = db.staffUserDao().insert(StaffUserEntity(
            displayName = "Admin", username = "finance.admin", role = StaffRole.ADMIN.name,
            passwordSalt = "salt", passwordHash = "hash", createdAtEpochMillis = 1, updatedAtEpochMillis = 1
        ))
        val cashierId = db.staffUserDao().insert(StaffUserEntity(
            displayName = "Kasir", username = "finance.cashier", role = StaffRole.KASIR.name,
            passwordSalt = "salt", passwordHash = "hash", createdAtEpochMillis = 1, updatedAtEpochMillis = 1
        ))
        admin = AuthenticatedUser(adminId, "Admin", "finance.admin", StaffRole.ADMIN)
        cashier = AuthenticatedUser(cashierId, "Kasir", "finance.cashier", StaffRole.KASIR)
        repo = FinanceEntryRepository(db.financeEntryDao()) { true }
    }

    @After fun tearDown() { db.close() }

    @Test fun cashierExpenseRequiresAdminApprovalAndKeepsAudit() = runBlocking {
        val id = repo.recordExpense(cashier, "Perlengkapan", 25000, "TUNAI", "Pembelian alat", nowEpochMillis = 10)
        val pending = db.financeEntryDao().getById(id)!!
        assertEquals("PENDING", pending.status)
        assertEquals(null, pending.approvedByUserId)
        assertEquals("FINANCE_EXPENSE_REQUESTED", db.auditEventDao().latest(10).first().eventType)

        repo.approveExpense(admin, id, 20)
        val posted = db.financeEntryDao().getById(id)!!
        assertEquals("POSTED", posted.status)
        assertEquals(admin.userId, posted.approvedByUserId)
        assertEquals(20L, posted.approvedAtEpochMillis)
        assertTrue(db.auditEventDao().latest(10).any { it.eventType == "FINANCE_EXPENSE_APPROVED" })
    }

    @Test fun cashierCannotRecordCapitalOrApproveExpense() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.recordCapital(cashier, "CAPITAL_IN", "Modal", 100000, "TUNAI", "Modal", nowEpochMillis = 10) }
        }
        val id = repo.recordExpense(cashier, "Operasional", 10000, "TRANSFER", "Biaya", nowEpochMillis = 11)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.approveExpense(cashier, id, 12) }
        }
        assertEquals("PENDING", db.financeEntryDao().getById(id)!!.status)
    }

    @Test fun adminCapitalIsPostedAndCashierCannotApproveOwnRequest() = runBlocking {
        val id = repo.recordCapital(admin, "CAPITAL_IN", "Modal awal", 500000, "TUNAI", "Setoran modal", nowEpochMillis = 10)
        assertEquals("POSTED", db.financeEntryDao().getById(id)!!.status)
        assertEquals(1, repo.observeEntries().first().size)
    }
}
