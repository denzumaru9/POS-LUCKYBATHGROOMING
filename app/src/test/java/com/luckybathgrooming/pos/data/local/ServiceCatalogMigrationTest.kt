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
class ServiceCatalogMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val databaseName = "service_catalog_migration_test.db"

    @Before
    fun cleanBefore() {
        context.deleteDatabase(databaseName)
    }

    @After
    fun cleanAfter() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migration5To6CreatesCatalogTableAndExpectedIndexes() {
        createVersion5Database()

        val helper = openHelper(
            version = 6,
            callback = object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(5, oldVersion)
                    assertEquals(6, newVersion)
                    PosDatabase.MIGRATION_5_6.migrate(db)
                }
            }
        )

        val db = helper.writableDatabase
        val tableExists = db.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name='service_catalog'"
        ).use { it.moveToFirst() }
        assertTrue("service_catalog table must exist after migration", tableExists)

        val columns = mutableSetOf<String>()
        db.query("PRAGMA table_info(service_catalog)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) columns += cursor.getString(nameIndex)
        }
        assertTrue(columns.containsAll(setOf(
            "itemId", "itemCode", "name", "category", "unit", "priceRupiah",
            "active", "createdAtEpochMillis", "updatedAtEpochMillis"
        )))

        val indexes = mutableSetOf<String>()
        db.query("PRAGMA index_list(service_catalog)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) indexes += cursor.getString(nameIndex)
        }
        assertTrue(indexes.contains("index_service_catalog_itemCode"))
        assertTrue(indexes.contains("index_service_catalog_category_active"))

        db.execSQL(
            "INSERT INTO service_catalog(itemCode,name,category,unit,priceRupiah,active,createdAtEpochMillis,updatedAtEpochMillis) VALUES(?,?,?,?,?,?,?,?)",
            arrayOf("GR-001", "Grooming Basic", "Grooming", "ekor", 85000L, 1, 100L, 100L)
        )
        assertEquals(1, db.query("SELECT itemId FROM service_catalog WHERE itemCode='GR-001'").use {
            if (it.moveToFirst()) 1 else 0
        })
        helper.close()
    }

    @Test
    fun migration6To7AddsNullableCatalogIdentityAndPreservesLegacyLines() {
        val helper = openHelper(
            version = 6,
            callback = object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("""CREATE TABLE transaction_lines (
                        lineId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionId INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        itemNameSnapshot TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        unitPriceSnapshot INTEGER NOT NULL,
                        lineTotalSnapshot INTEGER NOT NULL,
                        catId INTEGER,
                        catNameSnapshot TEXT
                    )""")
                    db.execSQL("INSERT INTO transaction_lines(transactionId,category,itemNameSnapshot,quantity,unitPriceSnapshot,lineTotalSnapshot,catId,catNameSnapshot) VALUES(1,'Produk','Snack',2,5000,10000,NULL,NULL)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        )
        helper.writableDatabase
        helper.close()

        val upgraded = openHelper(
            version = 7,
            callback = object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(6, oldVersion)
                    assertEquals(7, newVersion)
                    PosDatabase.MIGRATION_6_7.migrate(db)
                }
            }
        )
        val db = upgraded.writableDatabase
        val columns = mutableSetOf<String>()
        db.query("PRAGMA table_info(transaction_lines)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) columns += cursor.getString(nameIndex)
        }
        assertTrue(columns.contains("catalogItemId"))
        db.query("SELECT catalogItemId, itemNameSnapshot FROM transaction_lines WHERE lineId=1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(null, cursor.getString(cursor.getColumnIndexOrThrow("catalogItemId")))
            assertEquals("Snack", cursor.getString(cursor.getColumnIndexOrThrow("itemNameSnapshot")))
        }
        upgraded.close()
    }

    private fun createVersion5Database() {
        val helper = openHelper(
            version = 5,
            callback = object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        )
        helper.writableDatabase
        helper.close()
    }

    private fun openHelper(
        version: Int,
        callback: SupportSQLiteOpenHelper.Callback
    ): SupportSQLiteOpenHelper {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(databaseName)
            .callback(callback)
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(configuration)
    }
}
