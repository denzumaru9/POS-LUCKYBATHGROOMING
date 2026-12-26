package com.luckybathgrooming.pos.data.local

import androidx.room.Room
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

    @Test
    fun fullRoomUpgradeFromVersion5To17PreservesLegacyBusinessDataAndValidatesSchema() {
        val legacy = openHelper(
            version = 5,
            callback = object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        )
        val oldDb = legacy.writableDatabase
        oldDb.execSQL("CREATE TABLE customers (customerId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL, address TEXT NOT NULL, notes TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL)")
        oldDb.execSQL("CREATE TABLE cats (catId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, customerId INTEGER NOT NULL, name TEXT NOT NULL, breed TEXT NOT NULL, sex TEXT NOT NULL, birthDate TEXT NOT NULL, notes TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, FOREIGN KEY(customerId) REFERENCES customers(customerId) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        oldDb.execSQL("CREATE INDEX index_cats_customerId ON cats(customerId)")
        oldDb.execSQL("CREATE TABLE pos_transactions (transactionId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, transactionCode TEXT NOT NULL, customerId INTEGER NOT NULL, customerNameSnapshot TEXT NOT NULL, customerPhoneSnapshot TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, subtotal INTEGER NOT NULL, totalAmount INTEGER NOT NULL, status TEXT NOT NULL, FOREIGN KEY(customerId) REFERENCES customers(customerId) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        oldDb.execSQL("CREATE INDEX index_pos_transactions_customerId ON pos_transactions(customerId)")
        oldDb.execSQL("CREATE UNIQUE INDEX index_pos_transactions_transactionCode ON pos_transactions(transactionCode)")
        oldDb.execSQL("CREATE TABLE transaction_lines (lineId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, transactionId INTEGER NOT NULL, category TEXT NOT NULL, itemNameSnapshot TEXT NOT NULL, quantity INTEGER NOT NULL, unitPriceSnapshot INTEGER NOT NULL, lineTotalSnapshot INTEGER NOT NULL, catId INTEGER, catNameSnapshot TEXT, FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(catId) REFERENCES cats(catId) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        oldDb.execSQL("CREATE INDEX index_transaction_lines_transactionId ON transaction_lines(transactionId)")
        oldDb.execSQL("CREATE INDEX index_transaction_lines_catId ON transaction_lines(catId)")
        oldDb.execSQL("CREATE TABLE transaction_payments (paymentId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, transactionId INTEGER NOT NULL, amount INTEGER NOT NULL, method TEXT NOT NULL, receivedAtEpochMillis INTEGER NOT NULL, reference TEXT NOT NULL, recordedByUserId INTEGER, FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        oldDb.execSQL("CREATE INDEX index_transaction_payments_transactionId ON transaction_payments(transactionId)")
        oldDb.execSQL("CREATE TABLE staff_users (userId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, displayName TEXT NOT NULL, username TEXT NOT NULL, role TEXT NOT NULL, passwordSalt TEXT NOT NULL, passwordHash TEXT NOT NULL, active INTEGER NOT NULL, failedAttempts INTEGER NOT NULL, lockedUntilEpochMillis INTEGER NOT NULL, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL)")
        oldDb.execSQL("CREATE UNIQUE INDEX index_staff_users_username ON staff_users(username)")
        oldDb.execSQL("CREATE TABLE audit_events (eventId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, actorUserId INTEGER, subjectUserId INTEGER, eventType TEXT NOT NULL, details TEXT NOT NULL, occurredAtEpochMillis INTEGER NOT NULL)")
        oldDb.execSQL("CREATE INDEX index_audit_events_occurredAtEpochMillis ON audit_events(occurredAtEpochMillis)")
        oldDb.execSQL("CREATE INDEX index_audit_events_actorUserId ON audit_events(actorUserId)")
        oldDb.execSQL("CREATE INDEX index_audit_events_subjectUserId ON audit_events(subjectUserId)")
        oldDb.execSQL("CREATE TRIGGER audit_events_no_update BEFORE UPDATE ON audit_events BEGIN SELECT RAISE(ABORT, 'audit_events are append-only'); END")
        oldDb.execSQL("CREATE TRIGGER audit_events_no_delete BEFORE DELETE ON audit_events BEGIN SELECT RAISE(ABORT, 'audit_events are append-only'); END")
        oldDb.execSQL("INSERT INTO customers VALUES(1, 'Customer Lama', '08123456789', 'Alamat lama', 'Catatan lama', 100)")
        oldDb.execSQL("INSERT INTO cats VALUES(2, 1, 'Mochi', 'Domestic', 'Betina', '2022-01-01', 'Kucing lama', 101)")
        oldDb.execSQL("INSERT INTO pos_transactions VALUES(3, 'POS-LEGACY-001', 1, 'Customer Snapshot', '08123456789', 102, 125000, 125000, 'PAID')")
        oldDb.execSQL("INSERT INTO transaction_lines VALUES(4, 3, 'Grooming', 'Grooming Basic', 1, 125000, 125000, 2, 'Mochi')")
        oldDb.execSQL("INSERT INTO transaction_payments VALUES(5, 3, 125000, 'Tunai', 103, 'REF-OLD', 6)")
        oldDb.execSQL("INSERT INTO staff_users VALUES(6, 'Admin Lama', 'admin.lama', 'ADMIN', 'salt', 'hash', 1, 0, 0, 90, 90)")
        oldDb.execSQL("INSERT INTO audit_events VALUES(7, 6, NULL, 'LEGACY_EVENT', 'preserve-me', 104)")
        legacy.close()

        val upgraded = Room.databaseBuilder(context, PosDatabase::class.java, databaseName)
            .addMigrations(PosDatabase.MIGRATION_5_6, PosDatabase.MIGRATION_6_7, PosDatabase.MIGRATION_7_8, PosDatabase.MIGRATION_8_9, PosDatabase.MIGRATION_9_10, PosDatabase.MIGRATION_10_11, PosDatabase.MIGRATION_11_12, PosDatabase.MIGRATION_12_13, PosDatabase.MIGRATION_13_14, PosDatabase.MIGRATION_14_15, PosDatabase.MIGRATION_15_16, PosDatabase.MIGRATION_16_17)
            .allowMainThreadQueries()
            .build()
        val db = upgraded.openHelper.writableDatabase

        // Opening the real Room database validates the complete v17 schema after all migrations.
        db.query("SELECT name FROM customers WHERE customerId=1").use {
            assertTrue(it.moveToFirst())
            assertEquals("Customer Lama", it.getString(0))
        }
        db.query("SELECT name FROM cats WHERE catId=2").use {
            assertTrue(it.moveToFirst())
            assertEquals("Mochi", it.getString(0))
        }
        db.query("SELECT transactionCode FROM pos_transactions WHERE transactionId=3").use {
            assertTrue(it.moveToFirst())
            assertEquals("POS-LEGACY-001", it.getString(0))
        }
        db.query("SELECT catalogItemId, itemNameSnapshot, unitPriceSnapshot, catId, hppEligibleSnapshot FROM transaction_lines WHERE lineId=4").use {
            assertTrue(it.moveToFirst())
            assertEquals(null, it.getString(it.getColumnIndexOrThrow("catalogItemId")))
            assertEquals("Grooming Basic", it.getString(it.getColumnIndexOrThrow("itemNameSnapshot")))
            assertEquals(125000L, it.getLong(it.getColumnIndexOrThrow("unitPriceSnapshot")))
            assertEquals(2L, it.getLong(it.getColumnIndexOrThrow("catId")))
            assertEquals(0, it.getInt(it.getColumnIndexOrThrow("hppEligibleSnapshot")))
        }
        db.query("SELECT amount, method, reference FROM transaction_payments WHERE paymentId=5").use {
            assertTrue(it.moveToFirst())
            assertEquals(125000L, it.getLong(0))
            assertEquals("Tunai", it.getString(1))
            assertEquals("REF-OLD", it.getString(2))
        }
        db.query("SELECT username FROM staff_users WHERE userId=6").use {
            assertTrue(it.moveToFirst())
            assertEquals("admin.lama", it.getString(0))
        }
        db.query("SELECT details FROM audit_events WHERE eventId=7").use {
            assertTrue(it.moveToFirst())
            assertEquals("preserve-me", it.getString(0))
        }
        assertEquals(0L, db.query("SELECT COUNT(*) FROM service_catalog").use { it.moveToFirst(); it.getLong(0) })
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'service_catalog'").use {
            assertTrue(it.moveToFirst())
        }
        db.query("PRAGMA table_info(hpp_settings)").use { cursor ->
            var hasBoardingRate = false
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == "boardingRatePercent") hasBoardingRate = true
            }
            assertTrue("v14 HPP settings must include boardingRatePercent", hasBoardingRate)
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'boarding_rooms'").use {
            assertTrue("boarding_rooms table must exist after migration", it.moveToFirst())
        }
        db.query("PRAGMA table_info(boarding_stays)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            var hasRoomId = false
            while (cursor.moveToNext()) if (cursor.getString(nameIndex) == "roomId") hasRoomId = true
            assertTrue("boarding_stays must include roomId after v14 migration", hasRoomId)
        }
        }
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'employees'").use {
            assertTrue("employees table must exist after v17 migration", it.moveToFirst())
        }
        db.query("PRAGMA table_info(employees)").use { cursor ->
            var hasDailyWage = false
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) if (cursor.getString(nameIndex) == "dailyWageRupiah") hasDailyWage = true
            assertTrue("employees must include dailyWageRupiah in v17", hasDailyWage)
        }
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name IN ('employee_advances', 'employee_advance_repayments')").use {
            var count = 0
            while (it.moveToNext()) count++
            assertEquals("both advance ledger tables must exist after v17 migration", 2, count)
        }
        upgraded.close()
    }

    @Test
    fun migration7To8AddsHppEligibilityAndDefaultsExistingCatalogItemsToExcluded() {
        val helper = openHelper(
            version = 7,
            callback = object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("""CREATE TABLE service_catalog (
                        itemId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        itemCode TEXT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        priceRupiah INTEGER NOT NULL,
                        active INTEGER NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        updatedAtEpochMillis INTEGER NOT NULL
                    )""")
                    db.execSQL("INSERT INTO service_catalog VALUES(1,'GR-OLD','Legacy Grooming','Grooming','ekor',90000,1,10,10)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        )
        helper.writableDatabase
        helper.close()

        val upgraded = openHelper(
            version = 8,
            callback = object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(7, oldVersion)
                    assertEquals(8, newVersion)
                    PosDatabase.MIGRATION_7_8.migrate(db)
                }
            }
        )
        val db = upgraded.writableDatabase
        db.query("SELECT hppEligible, name FROM service_catalog WHERE itemId=1").use {
            assertTrue(it.moveToFirst())
            assertEquals(0, it.getInt(it.getColumnIndexOrThrow("hppEligible")))
            assertEquals("Legacy Grooming", it.getString(it.getColumnIndexOrThrow("name")))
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

    @Test
    fun migration8To9AddsHppSnapshotAndDefaultsLegacyTransactionLinesToExcluded() {
        val helper = openHelper(
            version = 8,
            callback = object : SupportSQLiteOpenHelper.Callback(8) {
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
                        catNameSnapshot TEXT,
                        catalogItemId INTEGER
                    )""")
                    db.execSQL("INSERT INTO transaction_lines VALUES(1,2,'Grooming','Old Service',1,50000,50000,NULL,NULL,NULL)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        )
        helper.writableDatabase
        helper.close()

        val upgraded = openHelper(
            version = 9,
            callback = object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(8, oldVersion)
                    assertEquals(9, newVersion)
                    PosDatabase.MIGRATION_8_9.migrate(db)
                }
            }
        )
        upgraded.writableDatabase.query("SELECT hppEligibleSnapshot FROM transaction_lines WHERE lineId=1").use {
            assertTrue(it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        upgraded.close()
    }

    @Test
    fun migration12To13AddsBoardingHppRateWithZeroDefaultAndPreservesGroomingRate() {
        val helper = openHelper(
            version = 12,
            callback = object : SupportSQLiteOpenHelper.Callback(12) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE hpp_settings (settingId INTEGER NOT NULL PRIMARY KEY, ratePercent INTEGER NOT NULL DEFAULT 0, updatedAtEpochMillis INTEGER NOT NULL DEFAULT 0, updatedByUserId INTEGER)")
                    db.execSQL("INSERT INTO hpp_settings VALUES(1,30,123,7)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        )
        helper.writableDatabase
        helper.close()

        val upgraded = openHelper(
            version = 13,
            callback = object : SupportSQLiteOpenHelper.Callback(13) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(12, oldVersion)
                    assertEquals(13, newVersion)
                    PosDatabase.MIGRATION_12_13.migrate(db)
                }
            }
        )
        upgraded.writableDatabase.query("SELECT ratePercent, boardingRatePercent, updatedAtEpochMillis, updatedByUserId FROM hpp_settings WHERE settingId=1").use {
            assertTrue(it.moveToFirst())
            assertEquals(30, it.getInt(0))
            assertEquals(0, it.getInt(1))
            assertEquals(123L, it.getLong(2))
            assertEquals(7L, it.getLong(3))
        }
        upgraded.close()
    }

}
