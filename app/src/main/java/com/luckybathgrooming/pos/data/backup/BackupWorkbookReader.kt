package com.luckybathgrooming.pos.data.backup

import android.util.Xml
import com.luckybathgrooming.pos.data.local.POS_DATABASE_VERSION
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipFile

data class BackupSheet(
    val columns: List<String>,
    val rows: List<Map<String, String>>
)

data class BackupWorkbookSnapshot(
    val formatVersion: Int,
    val databaseVersion: Int,
    val sheets: Map<String, BackupSheet>
)

class BackupWorkbookReader {
    private val sheetOrderCurrent = listOf(
        "BackupInfo", "StaffDirectory", "BusinessProfile", "Customers", "Cats", "Transactions",
        "TransactionItems", "Payments", "Refunds", "RefundRequests", "FinanceEntries", "AuditTrail", "Services",
        "HppSettings", "BoardingRates", "BoardingRooms", "BoardingStays",
        "Reservations", "InventoryProducts", "InventoryMovements", "Employees", "Advances", "AdvanceRepayments", "WageLedger", "WagePayouts"
    )
    private val sheetOrderV22 = sheetOrderCurrent.filterNot { it == "RefundRequests" }
    private val sheetOrderV21 = sheetOrderCurrent.filterNot { it in setOf("Refunds", "RefundRequests") }

    fun read(file: File): BackupWorkbookSnapshot {
        require(file.length() in 1..MAX_ARCHIVE_BYTES) { "Ukuran file backup tidak valid atau terlalu besar." }
        ZipFile(file).use { zip ->
            validateArchive(zip)
            require(zip.getEntry("[Content_Types].xml") != null && zip.getEntry("xl/workbook.xml") != null) {
                "File bukan workbook Excel LuckyPet POS yang valid."
            }
            val infoEntry = zip.getEntry("xl/worksheets/sheet1.xml")
                ?: throw IllegalArgumentException("Sheet BackupInfo tidak ditemukan.")
            val infoSheet = zip.getInputStream(infoEntry).use { parseSheet(it) }
            val info = infoSheet.rows.firstOrNull()
                ?: throw IllegalArgumentException("Metadata backup tidak ditemukan.")
            val formatVersion = info["formatVersion"]?.toIntOrNull()
                ?: throw IllegalArgumentException("Versi format backup tidak valid.")
            val databaseVersion = info["databaseVersion"]?.toIntOrNull()
                ?: throw IllegalArgumentException("Versi database backup tidak valid.")
            require(formatVersion == 1) { "Versi format backup tidak didukung." }
            require(databaseVersion in 21..POS_DATABASE_VERSION) {
                "Versi skema database backup tidak didukung."
            }
            val order = when (databaseVersion) { 21 -> sheetOrderV21; 22 -> sheetOrderV22; else -> sheetOrderCurrent }
            val parsed = linkedMapOf<String, BackupSheet>()
            parsed["BackupInfo"] = infoSheet
            order.drop(1).forEachIndexed { index, name ->
                val entry = zip.getEntry("xl/worksheets/sheet${index + 2}.xml")
                    ?: throw IllegalArgumentException("Sheet $name tidak ditemukan.")
                zip.getInputStream(entry).use { parsed[name] = parseSheet(it) }
            }
            if (databaseVersion == 21) {
                parsed["Refunds"] = BackupSheet(
                    columns = listOf(
                        "refundId", "transactionId", "amountRupiah", "method",
                        "reference", "reason", "approvedByUserId", "occurredAtEpochMillis"
                    ),
                    rows = emptyList()
                )
            }
            if (databaseVersion < 23) {
                parsed["RefundRequests"] = BackupSheet(
                    columns = listOf(
                        "requestId", "transactionId", "requestedAmountRupiah", "method",
                        "reference", "reason", "cancelBillAfterApproval", "requestedByUserId",
                        "status", "requestedAtEpochMillis", "decidedByUserId",
                        "decidedAtEpochMillis", "decisionReason"
                    ),
                    rows = emptyList()
                )
            }
            return BackupWorkbookSnapshot(formatVersion, databaseVersion, parsed)
        }
    }

    private fun validateArchive(zip: ZipFile) {
        var totalUncompressed = 0L
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            require(!entry.isDirectory && entry.size >= 0L && entry.size <= MAX_SHEET_BYTES) {
                "Arsip backup berisi entri tidak valid atau terlalu besar."
            }
            totalUncompressed += entry.size
            require(totalUncompressed <= MAX_TOTAL_UNCOMPRESSED_BYTES) { "Ukuran data hasil ekstraksi backup terlalu besar." }
            if (entry.compressedSize > 0L) {
                require(entry.size / entry.compressedSize <= MAX_COMPRESSION_RATIO) {
                    "Rasio kompresi arsip backup tidak aman."
                }
            }
        }
    }

    private fun parseSheet(input: java.io.InputStream): BackupSheet {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        parser.setInput(input, "UTF-8")
        val rows = mutableListOf<List<String?>>()
        var currentRow: MutableMap<Int, String?>? = null
        var currentColumn = -1
        var currentValue = StringBuilder()
        var captureValue = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        currentColumn = columnIndex(parser.getAttributeValue(null, "r").orEmpty())
                        currentValue = StringBuilder()
                    }
                    "v", "t" -> captureValue = true
                }
                XmlPullParser.TEXT -> if (captureValue) currentValue.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> captureValue = false
                    "c" -> {
                        require(currentColumn >= 0 && currentRow?.containsKey(currentColumn) != true) { "Sel workbook duplikat atau tidak valid." }
                        currentRow?.set(currentColumn, currentValue.toString())
                        currentColumn = -1
                    }
                    "row" -> {
                        val row = currentRow.orEmpty()
                        val maxColumn = row.keys.maxOrNull() ?: -1
                        rows += (0..maxColumn).map { row[it] }
                        require(rows.size <= MAX_ROWS_PER_SHEET) { "Jumlah baris pada sheet backup melebihi batas." }
                        currentRow = null
                    }
                }
            }
            event = parser.next()
        }
        require(rows.isNotEmpty()) { "Sheet backup tidak memiliki header." }
        val columns = rows.first().map { it.orEmpty() }
        require(columns.isNotEmpty() && columns.all { it.isNotBlank() } && columns.distinct().size == columns.size) { "Header kolom backup tidak valid." }
        val dataRows = rows.drop(1).map { values ->
            require(values.size <= columns.size) { "Jumlah kolom data melebihi header workbook." }
            columns.mapIndexedNotNull { index, column ->
                values.getOrNull(index)?.let { column to it }
            }.toMap()
        }
        return BackupSheet(columns, dataRows)
    }

    companion object {
        private const val MAX_ARCHIVE_BYTES = 100L * 1024L * 1024L
        private const val MAX_SHEET_BYTES = 40L * 1024L * 1024L
        private const val MAX_TOTAL_UNCOMPRESSED_BYTES = 150L * 1024L * 1024L
        private const val MAX_COMPRESSION_RATIO = 100L
        private const val MAX_ROWS_PER_SHEET = 250_000
    }

    private fun columnIndex(reference: String): Int {
        val letters = reference.takeWhile(Char::isLetter)
        require(letters.isNotBlank()) { "Referensi sel workbook tidak valid." }
        var value = 0
        letters.forEach { char -> value = value * 26 + (char.uppercaseChar().code - 'A'.code + 1) }
        return value - 1
    }
}
