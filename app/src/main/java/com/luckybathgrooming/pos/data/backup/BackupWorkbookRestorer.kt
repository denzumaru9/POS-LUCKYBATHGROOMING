package com.luckybathgrooming.pos.data.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.local.POS_DATABASE_VERSION
import com.luckybathgrooming.pos.security.AuthRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class BackupWorkbookRestorer(
    private val context: Context,
    private val database: PosDatabase,
    private val authRepository: AuthRepository
) {
    private val writer = BackupWorkbookWriter(context, database)
    private val reader = BackupWorkbookReader()

    private val sheetToTable = linkedMapOf(
        "Customers" to "customers",
        "Cats" to "cats",
        "Transactions" to "pos_transactions",
        "TransactionItems" to "transaction_lines",
        "Payments" to "transaction_payments",
        "Refunds" to "transaction_refunds",
        "RefundRequests" to "transaction_refund_requests",
        "FinanceEntries" to "finance_entries",
        "BusinessProfile" to "business_profile",
        "AuditTrail" to "audit_events",
        "Services" to "service_catalog",
        "HppSettings" to "hpp_settings",
        "BoardingRates" to "boarding_rate_settings",
        "BoardingRooms" to "boarding_rooms",
        "BoardingStays" to "boarding_stays",
        "Reservations" to "boarding_reservations",
        "InventoryProducts" to "inventory_products",
        "InventoryMovements" to "inventory_movements",
        "Employees" to "employees",
        "Advances" to "employee_advances",
        "AdvanceRepayments" to "employee_advance_repayments",
        "WageLedger" to "wage_ledger",
        "WagePayouts" to "wage_payouts"
    )

    private val deleteOrder = listOf(
        "boarding_reservations", "boarding_stays", "inventory_movements",
        "employee_advance_repayments", "employee_advances", "wage_payouts",
        "wage_ledger", "transaction_refund_requests", "transaction_refunds", "transaction_payments", "transaction_lines",
        "inventory_products", "pos_transactions", "finance_entries", "business_profile", "cats",
        "customers", "service_catalog", "hpp_settings", "boarding_rate_settings",
        "boarding_rooms", "employees"
    )

    private val insertOrder = listOf(
        "customers", "cats", "service_catalog", "hpp_settings", "boarding_rate_settings",
        "boarding_rooms", "employees", "inventory_products", "pos_transactions", "transaction_lines",
        "transaction_payments", "transaction_refunds", "transaction_refund_requests", "inventory_movements", "finance_entries", "business_profile", "boarding_stays", "boarding_reservations",
        "employee_advances", "employee_advance_repayments", "wage_ledger", "wage_payouts",
        "audit_events"
    )

    private val requiredUserReferences = mapOf(
                "boarding_reservations" to setOf("createdByUserId"),
        "transaction_refunds" to setOf("approvedByUserId"),
        "transaction_refund_requests" to setOf("requestedByUserId"),
        "finance_entries" to setOf("createdByUserId"),
        "employee_advances" to setOf("createdByUserId", "approvedByUserId"),
        "employee_advance_repayments" to setOf("recordedByUserId"),
        "wage_ledger" to setOf("recordedByUserId"),
        "wage_payouts" to setOf("recordedByUserId"),
        "inventory_movements" to setOf("actorUserId")
    )

    private val userReferenceColumns = setOf(
        "actorUserId", "subjectUserId", "createdByUserId", "approvedByUserId",
        "recordedByUserId", "updatedByUserId", "checkedOutByUserId", "requestedByUserId", "decidedByUserId"
    )

    suspend fun restore(
        actor: AuthenticatedUser,
        sourceUri: Uri,
        preRestoreBackupUri: Uri,
        password: CharArray,
        nowEpochMillis: Long
    ): Int {
        try {
            require(actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
                "Hanya Admin/Creator yang dapat memulihkan backup."
            }
            require(nowEpochMillis >= 0L) { "Waktu restore tidak valid." }
            require(sourceUri != preRestoreBackupUri) {
                "Pilih dokumen terpisah untuk file sumber dan backup sebelum restore."
            }
            authRepository.verifyManagerPassword(actor, password, nowEpochMillis)
        } finally {
            password.fill('\u0000')
        }

        val sourceCopy = File(context.cacheDir, "luckypet-restore-source-${UUID.randomUUID()}.xlsx")
        try {
            withContext(Dispatchers.IO) {
                val input = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IllegalArgumentException("File sumber backup tidak dapat dibaca.")
                input.use { source ->
                    sourceCopy.outputStream().use { target ->
                        val buffer = ByteArray(16 * 1024)
                        var totalBytes = 0L
                        while (true) {
                            val count = source.read(buffer)
                            if (count < 0) break
                            if (count == 0) {
                                val singleByte = source.read()
                                if (singleByte < 0) break
                                totalBytes = Math.addExact(totalBytes, 1L)
                                require(totalBytes <= MAX_SOURCE_BYTES) { "File backup melebihi batas 100 MB." }
                                target.write(singleByte)
                                continue
                            }
                            totalBytes = Math.addExact(totalBytes, count.toLong())
                            require(totalBytes <= MAX_SOURCE_BYTES) { "File backup melebihi batas 100 MB." }
                            target.write(buffer, 0, count)
                        }
                    }
                }
            }

            val snapshot = withContext(Dispatchers.IO) { reader.read(sourceCopy) }
            require(snapshot.formatVersion == 1 && snapshot.databaseVersion in 21..POS_DATABASE_VERSION) {
                "Versi backup tidak cocok dengan skema aplikasi saat ini. Restore dibatalkan."
            }
            require(snapshot.sheets.keys.containsAll(listOf("BackupInfo", "StaffDirectory") + sheetToTable.keys)) {
                "Workbook tidak memiliki seluruh sheet data yang diwajibkan."
            }
            val staffIdMap = loadStaffIdMap(snapshot.sheets.getValue("StaffDirectory"))
            validateColumns(snapshot)

            // The current database is preserved to a separate user-selected workbook first.
            writer.write(preRestoreBackupUri)

            require(authRepository.isCurrentSession(actor)) {
                "Sesi Admin berakhir sebelum restore dimulai. Silakan login kembali."
            }
            return database.withTransaction {
                val sqlite = database.openHelper.writableDatabase
                requireActiveManager(sqlite, actor)
                deleteOrder.forEach { table -> sqlite.execSQL("DELETE FROM $table") }

                var restoredRows = 0
                insertOrder.forEach { table ->
                    val sheetName = sheetToTable.entries.first { it.value == table }.key
                    val sheet = snapshot.sheets.getValue(sheetName)
                    sheet.rows.forEach { original ->
                        val row = remapUserReferences(table, original, staffIdMap).toMutableMap()
                        if (table == "audit_events") {
                            val args = arrayOf<Any?>(
                                row["eventType"],
                                row["details"],
                                row["occurredAtEpochMillis"]?.toLongOrNull(),
                                row["actorUserId"]?.toLongOrNull(),
                                row["subjectUserId"]?.toLongOrNull()
                            )
                            val alreadyImported = sqlite.query(
                                "SELECT 1 FROM audit_events WHERE eventType = ? AND details = ? AND occurredAtEpochMillis = ? AND actorUserId IS ? AND subjectUserId IS ? LIMIT 1",
                                args
                            ).use { it.moveToFirst() }
                            if (alreadyImported) return@forEach
                            row.remove("eventId")
                        }
                        val values = ContentValues()
                        row.forEach { (column, value) -> values.put(column, value) }
                        val id = sqlite.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
                        require(id != -1L) { "Gagal memulihkan data tabel $table." }
                        restoredRows++
                    }
                }

                requireActiveManager(sqlite, actor)
                sqlite.query("PRAGMA foreign_key_check").use { violations ->
                    require(!violations.moveToFirst()) {
                        "Restore ditolak karena ditemukan relasi data yang tidak valid."
                    }
                }
                database.auditEventDao().insert(
                    AuditEventEntity(
                        actorUserId = actor.userId,
                        subjectUserId = null,
                        eventType = "BACKUP_RESTORED",
                        details = "restoredRows=$restoredRows; sourceFormat=1; sourceDatabaseVersion=${snapshot.databaseVersion}",
                        occurredAtEpochMillis = nowEpochMillis
                    )
                )
                restoredRows
            }
        } finally {
            sourceCopy.delete()
        }
    }

    private fun requireActiveManager(sqlite: SupportSQLiteDatabase, actor: AuthenticatedUser) {
        require(authRepository.isCurrentSession(actor)) {
            "Sesi Admin/Creator berakhir selama restore. Seluruh perubahan dibatalkan."
        }
        val active = sqlite.query(
            "SELECT 1 FROM staff_users WHERE userId = ? AND active = 1 AND role = ? LIMIT 1",
            arrayOf(actor.userId.toString(), actor.role.name)
        ).use { it.moveToFirst() }
        require(active && actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            "Akun Admin/Creator tidak lagi aktif. Seluruh perubahan restore dibatalkan."
        }
    }

    private suspend fun loadStaffIdMap(directory: BackupSheet): Map<Long, Long> = withContext(Dispatchers.IO) {
        require(directory.columns.contains("userId") && directory.columns.contains("username")) {
            "Sheet StaffDirectory tidak lengkap."
        }
        val current = mutableMapOf<String, Long>()
        database.openHelper.readableDatabase.query("SELECT userId, username FROM staff_users").use { cursor ->
            while (cursor.moveToNext()) {
                val username = cursor.getString(1)
                require(username.isNotBlank() && current.put(username, cursor.getLong(0)) == null) {
                    "Direktori akun pada database saat ini tidak konsisten."
                }
            }
        }
        val oldIds = mutableSetOf<Long>()
        val usernames = mutableSetOf<String>()
        val result = linkedMapOf<Long, Long>()
        directory.rows.forEach { row ->
            val oldId = row["userId"]?.toLongOrNull()
                ?: throw IllegalArgumentException("ID akun pada StaffDirectory tidak valid.")
            val username = row["username"]?.takeIf(String::isNotBlank)
                ?: throw IllegalArgumentException("Username pada StaffDirectory tidak valid.")
            require(oldId > 0L && oldIds.add(oldId) && usernames.add(username)) {
                "StaffDirectory berisi ID atau username duplikat."
            }
            current[username]?.let { newId -> result[oldId] = newId }
        }
        result
    }

    private suspend fun validateColumns(snapshot: BackupWorkbookSnapshot) = withContext(Dispatchers.IO) {
        val sqlite = database.openHelper.readableDatabase
        sheetToTable.forEach { (sheetName, table) ->
            val actual = mutableSetOf<String>()
            sqlite.query("PRAGMA table_info($table)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) actual += cursor.getString(nameIndex)
            }
            val backup = snapshot.sheets.getValue(sheetName).columns.toSet()
            require(actual == backup) {
                "Struktur tabel $table berbeda dari backup. Restore lintas versi tidak diizinkan."
            }
        }
    }

    companion object {
        private const val MAX_SOURCE_BYTES = 100L * 1024L * 1024L
    }

    private fun remapUserReferences(
        table: String,
        original: Map<String, String>,
        staffIdMap: Map<Long, Long>
    ): Map<String, String> {
        val row = original.toMutableMap()
        val required = requiredUserReferences[table].orEmpty()
        userReferenceColumns.forEach { column ->
            val oldValue = row[column] ?: return@forEach
            val oldId = oldValue.toLongOrNull()
                ?: throw IllegalArgumentException("Referensi akun pada $table.$column tidak valid.")
            val mapped = staffIdMap[oldId]
            if (mapped == null) {
                require(column !in required) {
                    "Akun dengan ID lama $oldId tidak ditemukan pada perangkat ini. Buat akun dengan username yang sama sebelum restore."
                }
                row.remove(column)
            } else {
                row[column] = mapped.toString()
            }
        }
        return row
    }
}
