package com.luckybathgrooming.pos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

const val POS_DATABASE_VERSION = 23

@Database(
    entities = [
        CustomerEntity::class,
        CatEntity::class,
        PosTransactionEntity::class,
        TransactionLineEntity::class,
        TransactionPaymentEntity::class,
        TransactionRefundEntity::class,
        TransactionRefundRequestEntity::class,
        StaffUserEntity::class,
        AuditEventEntity::class,
        ServiceCatalogEntity::class,
        HppSettingsEntity::class,
        BoardingRateSettingsEntity::class,
        BoardingStayEntity::class,
        BoardingRoomEntity::class,
        BoardingReservationEntity::class,
        FinanceEntryEntity::class,
        EmployeeEntity::class,
        EmployeeAdvanceEntity::class,
        EmployeeAdvanceRepaymentEntity::class,
        WageLedgerEntity::class,
        WagePayoutEntity::class,
        BackupJobEntity::class,
        InventoryProductEntity::class,
        InventoryMovementEntity::class,
        BusinessProfileEntity::class
    ],
    version = POS_DATABASE_VERSION,
    exportSchema = true
)
abstract class PosDatabase : RoomDatabase() {
    abstract fun customerCatDao(): CustomerCatDao
    abstract fun transactionDao(): TransactionDao
    abstract fun staffUserDao(): StaffUserDao
    abstract fun auditEventDao(): AuditEventDao
    abstract fun serviceCatalogDao(): ServiceCatalogDao
    abstract fun hppSettingsDao(): HppSettingsDao
    abstract fun boardingRateSettingsDao(): BoardingRateSettingsDao
    abstract fun boardingStayDao(): BoardingStayDao
    abstract fun boardingRoomDao(): BoardingRoomDao
    abstract fun boardingReservationDao(): BoardingReservationDao
    abstract fun financeEntryDao(): FinanceEntryDao
    abstract fun calendarOccupancyDao(): CalendarOccupancyDao
    abstract fun payrollDao(): PayrollDao
    abstract fun financeReportDao(): FinanceReportDao
    abstract fun backupJobDao(): BackupJobDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun businessProfileDao(): BusinessProfileDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS pos_transactions (
                        transactionId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionCode TEXT NOT NULL,
                        customerId INTEGER NOT NULL,
                        customerNameSnapshot TEXT NOT NULL,
                        customerPhoneSnapshot TEXT NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        subtotal INTEGER NOT NULL,
                        totalAmount INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        FOREIGN KEY(customerId) REFERENCES customers(customerId) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )"""
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_pos_transactions_customerId ON pos_transactions(customerId)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_pos_transactions_transactionCode ON pos_transactions(transactionCode)")
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS transaction_lines (
                        lineId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionId INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        itemNameSnapshot TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        unitPriceSnapshot INTEGER NOT NULL,
                        lineTotalSnapshot INTEGER NOT NULL,
                        catId INTEGER,
                        catNameSnapshot TEXT,
                        FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(catId) REFERENCES cats(catId) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )"""
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_lines_transactionId ON transaction_lines(transactionId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_lines_catId ON transaction_lines(catId)")
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS transaction_payments (
                        paymentId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionId INTEGER NOT NULL,
                        amount INTEGER NOT NULL,
                        method TEXT NOT NULL,
                        receivedAtEpochMillis INTEGER NOT NULL,
                        reference TEXT NOT NULL,
                        recordedByUserId INTEGER,
                        FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )"""
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_payments_transactionId ON transaction_payments(transactionId)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE customers ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE customers ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE cats ADD COLUMN breed TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE cats ADD COLUMN sex TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE cats ADD COLUMN birthDate TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS staff_users (
                        userId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        displayName TEXT NOT NULL,
                        username TEXT NOT NULL,
                        role TEXT NOT NULL,
                        passwordSalt TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        failedAttempts INTEGER NOT NULL,
                        lockedUntilEpochMillis INTEGER NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        updatedAtEpochMillis INTEGER NOT NULL
                    )"""
                )
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_staff_users_username ON staff_users(username)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS audit_events (
                        eventId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        actorUserId INTEGER,
                        subjectUserId INTEGER,
                        eventType TEXT NOT NULL,
                        details TEXT NOT NULL,
                        occurredAtEpochMillis INTEGER NOT NULL
                    )"""
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_audit_events_occurredAtEpochMillis ON audit_events(occurredAtEpochMillis)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_audit_events_actorUserId ON audit_events(actorUserId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_audit_events_subjectUserId ON audit_events(subjectUserId)")
                database.execSQL(
                    """CREATE TRIGGER IF NOT EXISTS audit_events_no_update
                    BEFORE UPDATE ON audit_events
                    BEGIN
                        SELECT RAISE(ABORT, 'audit_events are append-only');
                    END"""
                )
                database.execSQL(
                    """CREATE TRIGGER IF NOT EXISTS audit_events_no_delete
                    BEFORE DELETE ON audit_events
                    BEGIN
                        SELECT RAISE(ABORT, 'audit_events are append-only');
                    END"""
                )
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS service_catalog (
                        itemId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        itemCode TEXT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        priceRupiah INTEGER NOT NULL,
                        active INTEGER NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        updatedAtEpochMillis INTEGER NOT NULL
                    )"""
                )
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_service_catalog_itemCode ON service_catalog(itemCode)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_service_catalog_category_active ON service_catalog(category, active)")
            }
        }

        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Preserve legacy transaction rows; new catalog-based bills carry this identity.
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN catalogItemId INTEGER")
            }
        }

        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Legacy catalog rows are conservatively excluded until Admin explicitly marks core grooming.
                database.execSQL("ALTER TABLE service_catalog ADD COLUMN hppEligible INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Preserve old transaction lines and exclude them from HPP unless their snapshot is explicit.
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN hppEligibleSnapshot INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS hpp_settings (settingId INTEGER NOT NULL PRIMARY KEY, ratePercent INTEGER NOT NULL DEFAULT 0, updatedAtEpochMillis INTEGER NOT NULL DEFAULT 0, updatedByUserId INTEGER)")
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN hppRateSnapshot INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN hppBasisSnapshot INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN hppAmountNumeratorSnapshot INTEGER NOT NULL DEFAULT 0")
                // No assumed business rate is seeded; Admin explicitly configures the local setting.
            }
        }

        internal val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Admin configures VIP/Normal prices; never seed invented business rates.
                database.execSQL("CREATE TABLE IF NOT EXISTS boarding_rate_settings (settingId INTEGER NOT NULL PRIMARY KEY, vipRateRupiahPerDay INTEGER NOT NULL DEFAULT 0, normalRateRupiahPerDay INTEGER NOT NULL DEFAULT 0, updatedAtEpochMillis INTEGER NOT NULL DEFAULT 0, updatedByUserId INTEGER)")
            }
        }

        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Keep historical POS data untouched; boarding stays are new records.
                database.execSQL("""CREATE TABLE IF NOT EXISTS boarding_stays (
                    stayId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    customerId INTEGER NOT NULL,
                    catId INTEGER NOT NULL,
                    boardingClass TEXT NOT NULL,
                    checkInEpochMillis INTEGER NOT NULL,
                    dailyRateSnapshotRupiah INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    checkOutEpochMillis INTEGER,
                    billableDaysSnapshot INTEGER,
                    totalAmountSnapshotRupiah INTEGER,
                    transactionId INTEGER,
                    createdByUserId INTEGER,
                    checkedOutByUserId INTEGER,
                    FOREIGN KEY(customerId) REFERENCES customers(customerId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(catId) REFERENCES cats(catId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE RESTRICT
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_stays_customerId ON boarding_stays(customerId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_stays_catId ON boarding_stays(catId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_stays_transactionId ON boarding_stays(transactionId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_stays_status ON boarding_stays(status)")
            }
        }

        internal val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // New independent Admin-configured rate for boarding HPP; historical bills remain unchanged.
                database.execSQL("ALTER TABLE hpp_settings ADD COLUMN boardingRatePercent INTEGER NOT NULL DEFAULT 0")
            }
        }


        internal val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""CREATE TABLE IF NOT EXISTS boarding_rooms (
                    roomId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    roomCode TEXT NOT NULL,
                    name TEXT NOT NULL,
                    capacity INTEGER NOT NULL,
                    active INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    updatedByUserId INTEGER
                )""")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_boarding_rooms_roomCode ON boarding_rooms(roomCode)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_rooms_active ON boarding_rooms(active)")
                database.execSQL("ALTER TABLE boarding_stays ADD COLUMN roomId INTEGER REFERENCES boarding_rooms(roomId) ON UPDATE NO ACTION ON DELETE RESTRICT")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_stays_roomId ON boarding_stays(roomId)")
            }
        }

        internal val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""CREATE TABLE IF NOT EXISTS finance_entries (
                    entryId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    entryType TEXT NOT NULL,
                    category TEXT NOT NULL,
                    amountRupiah INTEGER NOT NULL,
                    paymentMethod TEXT NOT NULL,
                    description TEXT NOT NULL,
                    sourceReference TEXT NOT NULL,
                    status TEXT NOT NULL,
                    createdByUserId INTEGER NOT NULL,
                    approvedByUserId INTEGER,
                    createdAtEpochMillis INTEGER NOT NULL,
                    approvedAtEpochMillis INTEGER
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_finance_entries_status ON finance_entries(status)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_finance_entries_createdAtEpochMillis ON finance_entries(createdAtEpochMillis)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_finance_entries_createdByUserId ON finance_entries(createdByUserId)")
            }
        }

        internal val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""CREATE TABLE IF NOT EXISTS employees (
                    employeeId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    employeeCode TEXT NOT NULL, displayName TEXT NOT NULL,
                    active INTEGER NOT NULL, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL
                )""")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_employees_employeeCode ON employees(employeeCode)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_employees_active ON employees(active)")
                database.execSQL("""CREATE TABLE IF NOT EXISTS wage_ledger (
                    wageEntryId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    employeeId INTEGER NOT NULL, sourceTransactionId INTEGER,
                    componentType TEXT NOT NULL, amountRupiah INTEGER NOT NULL,
                    description TEXT NOT NULL, occurredAtEpochMillis INTEGER NOT NULL, recordedByUserId INTEGER NOT NULL
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_wage_ledger_employeeId ON wage_ledger(employeeId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_wage_ledger_sourceTransactionId ON wage_ledger(sourceTransactionId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_wage_ledger_occurredAtEpochMillis ON wage_ledger(occurredAtEpochMillis)")
                database.execSQL("""CREATE TABLE IF NOT EXISTS wage_payouts (
                    payoutId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    employeeId INTEGER NOT NULL, amountRupiah INTEGER NOT NULL,
                    paymentMethod TEXT NOT NULL, reference TEXT NOT NULL,
                    paidAtEpochMillis INTEGER NOT NULL, recordedByUserId INTEGER NOT NULL
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_wage_payouts_employeeId ON wage_payouts(employeeId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_wage_payouts_paidAtEpochMillis ON wage_payouts(paidAtEpochMillis)")
                database.execSQL("""CREATE TABLE IF NOT EXISTS backup_jobs (
                    stableJobId TEXT NOT NULL PRIMARY KEY, destinationUri TEXT NOT NULL,
                    status TEXT NOT NULL, attemptCount INTEGER NOT NULL, lastError TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, completedAtEpochMillis INTEGER
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_backup_jobs_status ON backup_jobs(status)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_backup_jobs_updatedAtEpochMillis ON backup_jobs(updatedAtEpochMillis)")
            }
        }


        internal val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE employees ADD COLUMN dailyWageRupiah INTEGER NOT NULL DEFAULT 0")
                database.execSQL("""CREATE TABLE IF NOT EXISTS employee_advances (
                    advanceId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    employeeId INTEGER NOT NULL,
                    amountRupiah INTEGER NOT NULL,
                    description TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    createdByUserId INTEGER NOT NULL,
                    approvedByUserId INTEGER NOT NULL
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_employee_advances_employeeId ON employee_advances(employeeId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_employee_advances_createdAtEpochMillis ON employee_advances(createdAtEpochMillis)")
                database.execSQL("""CREATE TABLE IF NOT EXISTS employee_advance_repayments (
                    repaymentId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    advanceId INTEGER NOT NULL,
                    employeeId INTEGER NOT NULL,
                    amountRupiah INTEGER NOT NULL,
                    paymentMethod TEXT NOT NULL,
                    reference TEXT NOT NULL,
                    paidAtEpochMillis INTEGER NOT NULL,
                    recordedByUserId INTEGER NOT NULL
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_employee_advance_repayments_employeeId ON employee_advance_repayments(employeeId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_employee_advance_repayments_advanceId ON employee_advance_repayments(advanceId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_employee_advance_repayments_paidAtEpochMillis ON employee_advance_repayments(paidAtEpochMillis)")
            }
        }

        internal val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""CREATE TABLE IF NOT EXISTS boarding_reservations (
                    reservationId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    customerId INTEGER NOT NULL,
                    catId INTEGER NOT NULL,
                    roomId INTEGER NOT NULL,
                    boardingClass TEXT NOT NULL,
                    startAtEpochMillis INTEGER NOT NULL,
                    endAtEpochMillis INTEGER NOT NULL,
                    dailyRateSnapshotRupiah INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    createdByUserId INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    linkedStayId INTEGER,
                    FOREIGN KEY(customerId) REFERENCES customers(customerId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(catId) REFERENCES cats(catId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(roomId) REFERENCES boarding_rooms(roomId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(createdByUserId) REFERENCES staff_users(userId) ON UPDATE NO ACTION ON DELETE RESTRICT
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_reservations_customerId ON boarding_reservations(customerId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_reservations_catId ON boarding_reservations(catId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_reservations_roomId ON boarding_reservations(roomId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_reservations_status ON boarding_reservations(status)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_reservations_startAtEpochMillis ON boarding_reservations(startAtEpochMillis)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_boarding_reservations_endAtEpochMillis ON boarding_reservations(endAtEpochMillis)")
            }
        }


        internal val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""CREATE TABLE IF NOT EXISTS inventory_products (
                    productId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    displayName TEXT NOT NULL,
                    unit TEXT NOT NULL,
                    unitCostRupiah INTEGER NOT NULL,
                    salePriceRupiah INTEGER NOT NULL,
                    stockQuantity INTEGER NOT NULL,
                    active INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_products_displayName ON inventory_products(displayName)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_products_active ON inventory_products(active)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_products_unitCostRupiah ON inventory_products(unitCostRupiah)")
                database.execSQL("""CREATE TABLE IF NOT EXISTS inventory_movements (
                    movementId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    productId INTEGER NOT NULL,
                    movementType TEXT NOT NULL,
                    quantityDelta INTEGER NOT NULL,
                    unitCostSnapshotRupiah INTEGER NOT NULL,
                    totalCostSnapshotRupiah INTEGER NOT NULL,
                    sourceType TEXT NOT NULL,
                    sourceTransactionId INTEGER,
                    transactionId INTEGER,
                    paymentMethod TEXT NOT NULL,
                    sourceReference TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    actorUserId INTEGER NOT NULL,
                    occurredAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(productId) REFERENCES inventory_products(productId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(sourceTransactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE RESTRICT
                )""")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_movements_productId ON inventory_movements(productId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_movements_transactionId ON inventory_movements(transactionId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_movements_sourceTransactionId ON inventory_movements(sourceTransactionId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_movements_occurredAtEpochMillis ON inventory_movements(occurredAtEpochMillis)")
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN inventoryProductId INTEGER REFERENCES inventory_products(productId) ON UPDATE NO ACTION ON DELETE RESTRICT")
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN inventoryUnitCostSnapshotRupiah INTEGER NOT NULL DEFAULT 0")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_lines_inventoryProductId ON transaction_lines(inventoryProductId)")
            }
        }


        internal val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""CREATE TABLE IF NOT EXISTS business_profile (
                    profileId INTEGER NOT NULL PRIMARY KEY,
                    businessName TEXT NOT NULL,
                    address TEXT NOT NULL,
                    phone TEXT NOT NULL,
                    email TEXT NOT NULL,
                    bankAccount TEXT NOT NULL,
                    receiptFooter TEXT NOT NULL,
                    updatedByUserId INTEGER,
                    updatedAtEpochMillis INTEGER NOT NULL
                )""")
                database.execSQL("""INSERT OR IGNORE INTO business_profile
                    (profileId, businessName, address, phone, email, bankAccount, receiptFooter, updatedByUserId, updatedAtEpochMillis)
                    VALUES (1, 'Lucky Cat Care', 'Jl. Situdarma No. 2, Kel. Cijagra, Kec. Lengkong', '083820592907', 'Luckybathgrooming@gmail.com', '', '', NULL, 0)""")
            }
        }


        internal val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN itemCodeSnapshot TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE transaction_lines ADD COLUMN unitSnapshot TEXT NOT NULL DEFAULT ''")
            }
        }


        internal val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS transaction_refunds (
                        refundId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionId INTEGER NOT NULL,
                        amountRupiah INTEGER NOT NULL,
                        method TEXT NOT NULL,
                        reference TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        approvedByUserId INTEGER NOT NULL,
                        occurredAtEpochMillis INTEGER NOT NULL,
                        FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )"""
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_refunds_transactionId ON transaction_refunds(transactionId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_refunds_occurredAtEpochMillis ON transaction_refunds(occurredAtEpochMillis)")
                database.execSQL("""
                    UPDATE business_profile
                    SET businessName = 'Lucky Cat Care',
                        address = 'Jl. Situdarma No. 2, Kel. Cijagra, Kec. Lengkong',
                        phone = '083820592907',
                        email = 'Luckybathgrooming@gmail.com'
                    WHERE profileId = 1
                      AND businessName = 'Luckybath Grooming'
                      AND address = '' AND phone = '' AND email = ''
                """)
            }
        }


        internal val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS transaction_refund_requests (
                        requestId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionId INTEGER NOT NULL,
                        requestedAmountRupiah INTEGER NOT NULL,
                        method TEXT NOT NULL,
                        reference TEXT NOT NULL DEFAULT '',
                        reason TEXT NOT NULL,
                        cancelBillAfterApproval INTEGER NOT NULL DEFAULT 0,
                        requestedByUserId INTEGER NOT NULL,
                        status TEXT NOT NULL DEFAULT 'PENDING',
                        requestedAtEpochMillis INTEGER NOT NULL,
                        decidedByUserId INTEGER,
                        decidedAtEpochMillis INTEGER,
                        decisionReason TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(transactionId) REFERENCES pos_transactions(transactionId) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )"""
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_refund_requests_transactionId ON transaction_refund_requests(transactionId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_refund_requests_status ON transaction_refund_requests(status)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_refund_requests_requestedByUserId ON transaction_refund_requests(requestedByUserId)")
            }
        }

        internal val AUDIT_CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("""INSERT OR IGNORE INTO business_profile
                    (profileId, businessName, address, phone, email, bankAccount, receiptFooter, updatedByUserId, updatedAtEpochMillis)
                    VALUES (1, 'Lucky Cat Care', 'Jl. Situdarma No. 2, Kel. Cijagra, Kec. Lengkong', '083820592907', 'Luckybathgrooming@gmail.com', '', '', NULL, 0)""")
                db.execSQL(
                    """CREATE TRIGGER IF NOT EXISTS audit_events_no_update
                    BEFORE UPDATE ON audit_events
                    BEGIN
                        SELECT RAISE(ABORT, 'audit_events are append-only');
                    END"""
                )
                db.execSQL(
                    """CREATE TRIGGER IF NOT EXISTS audit_events_no_delete
                    BEFORE DELETE ON audit_events
                    BEGIN
                        SELECT RAISE(ABORT, 'audit_events are append-only');
                    END"""
                )
            }
        }

        @Volatile
        private var INSTANCE: PosDatabase? = null

        fun getInstance(context: Context): PosDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PosDatabase::class.java,
                    "pos_luckybathgrooming.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23)
                    .addCallback(AUDIT_CALLBACK)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
