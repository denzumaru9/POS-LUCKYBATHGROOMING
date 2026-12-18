package com.luckybathgrooming.pos.data.local

import androidx.test.core.app.ApplicationProvider
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Stages8To11MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val name = "stages_8_11_migration_test.db"
    @Before fun cleanBefore() { context.deleteDatabase(name) }
    @After fun cleanAfter() { context.deleteDatabase(name) }

    private fun helper(version: Int, callback: SupportSQLiteOpenHelper.Callback) =
        FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(callback).build()
        )

    @Test fun migration15To16CreatesPayrollAndBackupTables() {
        val legacy = helper(15, object : SupportSQLiteOpenHelper.Callback(15) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        })
        legacy.writableDatabase
        legacy.close()
        val upgraded = helper(16, object : SupportSQLiteOpenHelper.Callback(16) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                require(oldVersion == 15 && newVersion == 16)
                PosDatabase.MIGRATION_15_16.migrate(db)
            }
        })
        val db = upgraded.writableDatabase
        val tables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables += c.getString(0)
        }
        assertTrue(tables.containsAll(setOf("employees", "wage_ledger", "wage_payouts", "backup_jobs")))
        val indexes = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='index'").use { c ->
            while (c.moveToNext()) indexes += c.getString(0)
        }
        assertTrue(indexes.containsAll(setOf(
            "index_employees_employeeCode", "index_employees_active",
            "index_wage_ledger_employeeId", "index_wage_ledger_sourceTransactionId",
            "index_wage_ledger_occurredAtEpochMillis", "index_wage_payouts_employeeId",
            "index_wage_payouts_paidAtEpochMillis", "index_backup_jobs_status",
            "index_backup_jobs_updatedAtEpochMillis"
        )))
        upgraded.close()
    }
}
