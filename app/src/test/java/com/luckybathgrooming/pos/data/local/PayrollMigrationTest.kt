package com.luckybathgrooming.pos.data.local

import androidx.test.core.app.ApplicationProvider
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PayrollMigrationTest {
 private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
 private val name = "payroll_migration_test.db"
 @Before fun cleanBefore() { context.deleteDatabase(name) }
 @After fun cleanAfter() { context.deleteDatabase(name) }
 private fun helper(version: Int, callback: SupportSQLiteOpenHelper.Callback) =
  FrameworkSQLiteOpenHelperFactory().create(
   SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(callback).build()
  )

 @Test fun migration16To17AddsDailyWageAndAdvanceLedgers() {
  val legacy = helper(15, object : SupportSQLiteOpenHelper.Callback(15) {
   override fun onCreate(db: SupportSQLiteDatabase) = Unit
   override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
  })
  legacy.writableDatabase
  legacy.close()
  val version16 = helper(16, object : SupportSQLiteOpenHelper.Callback(16) {
   override fun onCreate(db: SupportSQLiteDatabase) = Unit
   override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
    require(oldVersion == 15 && newVersion == 16)
    PosDatabase.MIGRATION_15_16.migrate(db)
   }
  })
  val legacyDb = version16.writableDatabase
  legacyDb.execSQL("INSERT INTO employees (employeeCode, displayName, active, createdAtEpochMillis, updatedAtEpochMillis) VALUES ('EMP-OLD', 'Legacy Employee', 1, 1, 1)")
  version16.close()
  val upgraded = helper(17, object : SupportSQLiteOpenHelper.Callback(17) {
   override fun onCreate(db: SupportSQLiteDatabase) = Unit
   override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
    assertEquals(16, oldVersion)
    assertEquals(17, newVersion)
    PosDatabase.MIGRATION_16_17.migrate(db)
   }
  })
  val db = upgraded.writableDatabase
  val employeeColumns = mutableSetOf<String>()
  db.query("PRAGMA table_info(employees)").use { c ->
   while (c.moveToNext()) employeeColumns += c.getString(c.getColumnIndexOrThrow("name"))
  }
  assertTrue(employeeColumns.contains("dailyWageRupiah"))
  db.query("SELECT dailyWageRupiah FROM employees WHERE employeeCode = 'EMP-OLD'").use { c ->
   assertTrue(c.moveToFirst())
   assertEquals(0L, c.getLong(0))
  }
  val tables = mutableSetOf<String>()
  db.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
   while (c.moveToNext()) tables += c.getString(0)
  }
  assertTrue(tables.containsAll(setOf("employee_advances", "employee_advance_repayments")))
  val indexes = mutableSetOf<String>()
  db.query("SELECT name FROM sqlite_master WHERE type='index'").use { c ->
   while (c.moveToNext()) indexes += c.getString(0)
  }
  assertTrue(indexes.containsAll(setOf(
   "index_employee_advances_employeeId", "index_employee_advances_createdAtEpochMillis",
   "index_employee_advance_repayments_employeeId", "index_employee_advance_repayments_advanceId",
   "index_employee_advance_repayments_paidAtEpochMillis"
  )))
  upgraded.close()
 }
}
