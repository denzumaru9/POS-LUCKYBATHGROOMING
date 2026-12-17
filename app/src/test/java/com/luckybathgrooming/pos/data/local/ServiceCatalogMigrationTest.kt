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
