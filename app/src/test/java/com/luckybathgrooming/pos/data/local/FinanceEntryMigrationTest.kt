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
class FinanceEntryMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val databaseName = "finance_entry_migration_test.db"

    @Before fun cleanBefore() { context.deleteDatabase(databaseName) }
    @After fun cleanAfter() { context.deleteDatabase(databaseName) }

    private fun openHelper(version: Int, callback: SupportSQLiteOpenHelper.Callback): SupportSQLiteOpenHelper {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(databaseName).callback(callback).build()
        return FrameworkSQLiteOpenHelperFactory().create(configuration)
    }

    @Test fun migration14To15CreatesFinanceLedgerAndIndexes() {
        val legacy = openHelper(14, object : SupportSQLiteOpenHelper.Callback(14) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        })
        legacy.writableDatabase
        legacy.close()

        val upgraded = openHelper(15, object : SupportSQLiteOpenHelper.Callback(15) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                assertEquals(14, oldVersion)
                assertEquals(15, newVersion)
                PosDatabase.MIGRATION_14_15.migrate(db)
            }
        })
        val db = upgraded.writableDatabase
        val columns = mutableSetOf<String>()
        db.query("PRAGMA table_info(finance_entries)").use { cursor ->
            val index = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) columns += cursor.getString(index)
        }
        assertTrue(columns.containsAll(setOf(
            "entryId", "entryType", "category", "amountRupiah", "paymentMethod", "description",
            "sourceReference", "status", "createdByUserId", "approvedByUserId",
            "createdAtEpochMillis", "approvedAtEpochMillis"
        )))
        val indexes = mutableSetOf<String>()
        db.query("PRAGMA index_list(finance_entries)").use { cursor ->
            val index = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) indexes += cursor.getString(index)
        }
        assertTrue(indexes.containsAll(setOf(
            "index_finance_entries_status", "index_finance_entries_createdAtEpochMillis",
            "index_finance_entries_createdByUserId"
        )))
        upgraded.close()
    }
}
