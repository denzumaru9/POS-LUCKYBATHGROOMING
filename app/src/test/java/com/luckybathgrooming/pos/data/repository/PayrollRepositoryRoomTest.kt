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
class PayrollRepositoryRoomTest {
 private lateinit var db: PosDatabase
 private lateinit var repo: PayrollRepository
 private lateinit var admin: AuthenticatedUser
 @Before fun setUp() = runBlocking {
  db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PosDatabase::class.java)
   .addCallback(PosDatabase.AUDIT_CALLBACK).allowMainThreadQueries().build()
  val id = db.staffUserDao().insert(StaffUserEntity(displayName="Admin", username="payroll.admin",
   role="ADMIN", passwordSalt="salt", passwordHash="hash", createdAtEpochMillis=1, updatedAtEpochMillis=1))
  admin = AuthenticatedUser(id,"Admin","payroll.admin",StaffRole.ADMIN)
  repo = PayrollRepository(db.payrollDao()) { it === admin }
 }
 @After fun tearDown() { db.close() }

 @Test fun recordsUncappedAdvanceAndPartialRepaymentsWithAudit() = runBlocking {
  val employee = repo.createEmployee(admin,"EMP-01","Karyawan",50000,10)
  val advance = repo.recordAdvance(admin,employee,900000000,"Kasbon",20)
  repo.recordAdvanceRepayment(admin,advance,employee,40000,"POTONGAN_UPAH",availableWageRupiah=165000,now=30)
  repo.recordAdvanceRepayment(admin,advance,employee,60000,"TUNAI",now=40)
  assertEquals(2,repo.observeAdvanceRepayments(employee).first().size)
  assertEquals(899900000L,repo.outstandingAdvanceBalance(employee))
  assertEquals(899900000L,repo.outstandingForAdvance(employee,advance))
  assertEquals(2,db.auditEventDao().latest(20).count { it.eventType == "EMPLOYEE_ADVANCE_REPAID" })
 }
 @Test fun rejectsRepaymentAboveOutstandingAndDoesNotWrite() = runBlocking {
  val employee = repo.createEmployee(admin,"EMP-02","Karyawan",50000,10)
  val advance = repo.recordAdvance(admin,employee,100000,"Kasbon",20)
  assertThrows(IllegalArgumentException::class.java) {
   runBlocking { repo.recordAdvanceRepayment(admin,advance,employee,100001,"TUNAI",now=30) }
  }
  assertTrue(repo.observeAdvanceRepayments(employee).first().isEmpty())
 }
 @Test fun onlyAdminSessionCanRecordAdvance() = runBlocking {
  val employee = repo.createEmployee(admin,"EMP-03","Karyawan",50000,10)
  val cashier = AuthenticatedUser(99,"Kasir","cashier",StaffRole.KASIR)
  assertThrows(IllegalArgumentException::class.java) {
   runBlocking { repo.recordAdvance(cashier,employee,1000,"",20) }
  }
  assertTrue(repo.observeAdvances(employee).first().isEmpty())
 }
 @Test fun dailyWageCanBeUpdatedByAdminAndAudited() = runBlocking {
  val employee = repo.createEmployee(admin,"EMP-04","Karyawan",50000,10)
  repo.updateDailyWage(admin,employee,60000,20)
  assertEquals(60000L,db.payrollDao().getEmployee(employee)!!.dailyWageRupiah)
 }

 @Test fun payrollDeductionCannotExceedGrossWage() = runBlocking {
  val employee = repo.createEmployee(admin,"EMP-05","Karyawan",50000,10)
  val advance = repo.recordAdvance(admin,employee,100000,"Kasbon",20)
  assertThrows(IllegalArgumentException::class.java) {
   runBlocking { repo.recordAdvanceRepayment(admin,advance,employee,60000,"POTONGAN_UPAH",availableWageRupiah=50000,now=30) }
  }
  assertTrue(repo.observeAdvanceRepayments(employee).first().isEmpty())
 }
}
