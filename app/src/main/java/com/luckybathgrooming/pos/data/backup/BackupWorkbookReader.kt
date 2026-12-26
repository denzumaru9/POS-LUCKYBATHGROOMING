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
        require(file.isFile && file.length() in 1..MAX_ARCHIVE_BYTES) {
            "Ukuran file backup tidak valid atau terlalu besar."
        }
        ZipFile(file).use { zip ->
            val archiveNames = validateArchive(zip)
            val requiredFixedEntries = setOf(
                "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels", "xl/styles.xml"
            )
            require(archiveNames.containsAll(requiredFixedEntries)) {
                "Struktur arsip workbook tidak lengkap."
            }
            val infoEntry = zip.getEntry("xl/worksheets/sheet1.xml")
                ?: throw IllegalArgumentException("Sheet BackupInfo tidak ditemukan.")
            var totalParsedRows = 0
            val infoSheet = zip.getInputStream(infoEntry).use {
                parseSheet(it, MAX_TOTAL_ROWS - totalParsedRows)
            }
            totalParsedRows = Math.addExact(totalParsedRows, infoSheet.rows.size + 1)
            require(infoSheet.columns == listOf("formatVersion", "databaseVersion", "createdAtEpochMillis") &&
                infoSheet.rows.size == 1) {
                "Metadata BackupInfo tidak sesuai format LuckyPet POS."
            }
            val info = infoSheet.rows.single()
            val formatVersion = info["formatVersion"]?.toIntOrNull()
                ?: throw IllegalArgumentException("Versi format backup tidak valid.")
            val databaseVersion = info["databaseVersion"]?.toIntOrNull()
                ?: throw IllegalArgumentException("Versi database backup tidak valid.")
            val createdAtEpochMillis = info["createdAtEpochMillis"]?.toLongOrNull()
                ?: throw IllegalArgumentException("Waktu pembuatan backup tidak valid.")
            require(createdAtEpochMillis >= 0L) { "Waktu pembuatan backup tidak valid." }
            require(formatVersion == 1) { "Versi format backup tidak didukung." }
            require(databaseVersion in 21..POS_DATABASE_VERSION) {
                "Versi skema database backup tidak didukung."
            }
            val order = when (databaseVersion) {
                21 -> sheetOrderV21
                22 -> sheetOrderV22
                else -> sheetOrderCurrent
            }
            val expectedEntries = requiredFixedEntries +
                order.indices.map { "xl/worksheets/sheet${it + 1}.xml" }
            require(archiveNames == expectedEntries) {
                "Arsip workbook berisi entri yang hilang atau tidak dikenal."
            }

            val parsed = linkedMapOf<String, BackupSheet>()
            parsed["BackupInfo"] = infoSheet
            order.drop(1).forEachIndexed { index, name ->
                val entry = zip.getEntry("xl/worksheets/sheet${index + 2}.xml")
                    ?: throw IllegalArgumentException("Sheet $name tidak ditemukan.")
                val sheet = zip.getInputStream(entry).use {
                    parseSheet(it, minOf(MAX_ROWS_PER_SHEET, MAX_TOTAL_ROWS - totalParsedRows))
                }
                totalParsedRows = Math.addExact(totalParsedRows, sheet.rows.size + 1)
                require(totalParsedRows <= MAX_TOTAL_ROWS) {
                    "Jumlah seluruh baris workbook backup melebihi batas memori aplikasi."
                }
                parsed[name] = sheet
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

    private fun validateArchive(zip: ZipFile): Set<String> {
        var totalUncompressed = 0L
        val names = linkedSetOf<String>()
        val entries = zip.entries()
        var entryCount = 0
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            entryCount++
            require(entryCount <= MAX_ARCHIVE_ENTRIES) {
                "Arsip backup memiliki terlalu banyak entri."
            }
            require(!entry.isDirectory && entry.name.isNotBlank() &&
                !entry.name.startsWith("/") && '\\' !in entry.name &&
                entry.name.split('/').none { it == ".." } &&
                entry.name.length <= MAX_ENTRY_NAME_LENGTH &&
                entry.size >= 0L && entry.size <= MAX_SHEET_BYTES && entry.compressedSize >= 0L) {
                "Arsip backup berisi entri tidak valid atau terlalu besar."
            }
            require(names.add(entry.name)) { "Arsip backup memiliki nama entri duplikat." }
            totalUncompressed = Math.addExact(totalUncompressed, entry.size)
            require(totalUncompressed <= MAX_TOTAL_UNCOMPRESSED_BYTES) {
                "Ukuran data hasil ekstraksi backup terlalu besar."
            }
            if (entry.compressedSize == 0L) {
                require(entry.size == 0L) { "Rasio kompresi arsip backup tidak aman." }
            } else {
                require(entry.size <= Math.multiplyExact(entry.compressedSize, MAX_COMPRESSION_RATIO)) {
                    "Rasio kompresi arsip backup tidak aman."
                }
            }
        }
        return names
    }

    private fun parseSheet(input: java.io.InputStream, maxRows: Int): BackupSheet {
        require(maxRows > 0) { "Jumlah seluruh baris workbook backup melebihi batas memori aplikasi." }
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        parser.setInput(input, "UTF-8")
        var columns: List<String>? = null
        val dataRows = mutableListOf<Map<String, String>>()
        var parsedRows = 0
        var currentRow: MutableMap<Int, String?>? = null
        var currentRowNumber: Int? = null
        var previousRowNumber = 0
        var currentColumn = -1
        var currentValue = StringBuilder()
        var cellValueCount = 0
        var captureValue = false
        val elementStack = mutableListOf<String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val element = parser.name
                    val parent = elementStack.lastOrNull()
                    val validParent = when (element) {
                        "worksheet" -> parent == null
                        "sheetData" -> parent == "worksheet"
                        "row" -> parent == "sheetData"
                        "c" -> parent == "row"
                        "is", "v" -> parent == "c"
                        "t" -> parent == "is"
                        else -> false
                    }
                    require(validParent && elementStack.size < MAX_XML_DEPTH) {
                        "Struktur XML sheet backup tidak didukung."
                    }
                    elementStack += element
                    when (element) {
                    "row" -> {
                        require(currentRow == null) { "Struktur baris workbook tidak valid." }
                        val rowNumber = parser.getAttributeValue(null, "r")?.toIntOrNull()
                            ?: throw IllegalArgumentException("Nomor baris workbook tidak valid.")
                        require(rowNumber == previousRowNumber + 1 && rowNumber <= MAX_ROWS_PER_SHEET) {
                            "Nomor baris workbook tidak berurutan atau di luar batas."
                        }
                        currentRowNumber = rowNumber
                        currentRow = mutableMapOf()
                    }
                    "c" -> {
                        require(currentRow != null && currentColumn == -1) {
                            "Sel workbook berada di luar baris."
                        }
                        val cell = parseCellReference(parser.getAttributeValue(null, "r").orEmpty())
                        require(cell.second == currentRowNumber) {
                            "Referensi baris sel tidak sesuai."
                        }
                        currentColumn = cell.first
                        currentValue = StringBuilder()
                        cellValueCount = 0
                    }
                    "v", "t" -> {
                        require(currentColumn >= 0 && cellValueCount == 0) {
                            "Sel workbook memiliki nilai yang tidak valid."
                        }
                        cellValueCount++
                        captureValue = true
                    }
                }
                }
                XmlPullParser.TEXT -> if (captureValue) currentValue.append(parser.text)
                XmlPullParser.END_TAG -> {
                    require(elementStack.lastOrNull() == parser.name) {
                        "Struktur XML sheet backup tidak seimbang."
                    }
                    when (parser.name) {
                    "v", "t" -> captureValue = false
                    "c" -> {
                        require(currentColumn >= 0 && cellValueCount == 1 &&
                            currentRow?.containsKey(currentColumn) != true) {
                            "Sel workbook duplikat atau tidak valid."
                        }
                        currentRow?.set(currentColumn, currentValue.toString())
                        currentColumn = -1
                    }
                    "row" -> {
                        require(currentRow != null && currentColumn == -1) {
                            "Baris workbook tidak lengkap."
                        }
                        val row = currentRow.orEmpty()
                        val maxColumn = row.keys.maxOrNull() ?: -1
                        val values = (0..maxColumn).map { row[it] }
                        val header = columns
                        if (header == null) {
                            val parsedHeader = values.map { it.orEmpty() }
                            require(parsedHeader.isNotEmpty() &&
                                parsedHeader.size <= MAX_COLUMNS_PER_SHEET &&
                                parsedHeader.all { it.isNotBlank() } &&
                                parsedHeader.distinct().size == parsedHeader.size) {
                                "Header kolom backup tidak valid."
                            }
                            columns = parsedHeader
                        } else {
                            require(values.size <= header.size) {
                                "Jumlah kolom data melebihi header workbook."
                            }
                            dataRows += header.mapIndexedNotNull { index, column ->
                                values.getOrNull(index)?.let { column to it }
                            }.toMap()
                        }
                        parsedRows++
                        require(parsedRows <= minOf(MAX_ROWS_PER_SHEET, maxRows)) {
                            "Jumlah baris pada workbook backup melebihi batas."
                        }
                        previousRowNumber = currentRowNumber ?: previousRowNumber
                        currentRowNumber = null
                        currentRow = null
                    }
                    }
                    elementStack.removeAt(elementStack.lastIndex)
                }
            }
            event = parser.next()
        }
        require(currentRow == null && currentColumn == -1 && elementStack.isEmpty()) {
            "Workbook berakhir di tengah struktur XML."
        }
        val finalColumns = columns
            ?: throw IllegalArgumentException("Sheet backup tidak memiliki header.")
        return BackupSheet(finalColumns, dataRows)
    }

    private fun parseCellReference(reference: String): Pair<Int, Int> {
        val match = CELL_REFERENCE.matchEntire(reference.uppercase())
            ?: throw IllegalArgumentException("Referensi sel workbook tidak valid.")
        val letters = match.groupValues[1]
        val row = match.groupValues[2].toIntOrNull()
            ?: throw IllegalArgumentException("Nomor baris sel workbook tidak valid.")
        var value = 0
        letters.forEach { char ->
            value = Math.addExact(Math.multiplyExact(value, 26), char.code - 'A'.code + 1)
            require(value <= MAX_COLUMNS_PER_SHEET) { "Kolom workbook melebihi batas Excel." }
        }
        require(row in 1..MAX_ROWS_PER_SHEET) { "Nomor baris sel workbook di luar batas." }
        return (value - 1) to row
    }

    companion object {
        private const val MAX_ARCHIVE_BYTES = 100L * 1024L * 1024L
        private const val MAX_SHEET_BYTES = 8L * 1024L * 1024L
        private const val MAX_TOTAL_UNCOMPRESSED_BYTES = 32L * 1024L * 1024L
        private const val MAX_COMPRESSION_RATIO = 100L
        private const val MAX_ROWS_PER_SHEET = 50_000
        private const val MAX_TOTAL_ROWS = 50_000
        private const val MAX_COLUMNS_PER_SHEET = 64
        private const val MAX_ENTRY_NAME_LENGTH = 200
        private const val MAX_ARCHIVE_ENTRIES = 64
        private const val MAX_XML_DEPTH = 8
        private val CELL_REFERENCE = Regex("^([A-Z]{1,3})([1-9][0-9]*)$")
    }
}
