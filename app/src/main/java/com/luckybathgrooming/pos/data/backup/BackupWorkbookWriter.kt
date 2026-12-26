package com.luckybathgrooming.pos.data.backup

import android.content.Context
import android.net.Uri
import android.database.Cursor
import android.util.Base64
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.local.POS_DATABASE_VERSION
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a standards-compliant XLSX workbook directly from a consistent local SQLite snapshot.
 * Authentication hashes/salts are intentionally excluded from exported business workbooks.
 */
class BackupWorkbookWriter(
    private val context: Context,
    private val database: PosDatabase
) {
    private val sheets = linkedMapOf(
        "BackupInfo" to "SELECT 1 AS formatVersion, __DB_VERSION__ AS databaseVersion, __NOW__ AS createdAtEpochMillis",
        "StaffDirectory" to "SELECT userId, username, displayName, role, active, createdAtEpochMillis, updatedAtEpochMillis FROM staff_users",
        "BusinessProfile" to "SELECT * FROM business_profile",
        "Customers" to "SELECT * FROM customers",
        "Cats" to "SELECT * FROM cats",
        "Transactions" to "SELECT * FROM pos_transactions",
        "TransactionItems" to "SELECT * FROM transaction_lines",
        "Payments" to "SELECT * FROM transaction_payments",
        "Refunds" to "SELECT * FROM transaction_refunds",
        "RefundRequests" to "SELECT * FROM transaction_refund_requests",
        "FinanceEntries" to "SELECT * FROM finance_entries",
        "AuditTrail" to "SELECT * FROM audit_events",
        "Services" to "SELECT * FROM service_catalog",
        "HppSettings" to "SELECT * FROM hpp_settings",
        "BoardingRates" to "SELECT * FROM boarding_rate_settings",
        "BoardingRooms" to "SELECT * FROM boarding_rooms",
        "BoardingStays" to "SELECT * FROM boarding_stays",
        "Reservations" to "SELECT * FROM boarding_reservations",
        "InventoryProducts" to "SELECT * FROM inventory_products",
        "InventoryMovements" to "SELECT * FROM inventory_movements",
        "Employees" to "SELECT * FROM employees",
        "Advances" to "SELECT * FROM employee_advances",
        "AdvanceRepayments" to "SELECT * FROM employee_advance_repayments",
        "WageLedger" to "SELECT * FROM wage_ledger",
        "WagePayouts" to "SELECT * FROM wage_payouts"
    )

    suspend fun write(destination: Uri) = withContext(Dispatchers.IO) {
        val tableRows = sheets.entries.toList()
        val snapshotSheets = database.withTransaction {
            val sqlite = database.openHelper.readableDatabase
            tableRows.map { entry ->
                val cursor = sqlite.query(entry.value.replace("__NOW__", System.currentTimeMillis().toString()).replace("__DB_VERSION__", POS_DATABASE_VERSION.toString()))
                try {
                    sheetXml(cursor)
                } finally {
                    cursor.close()
                }
            }
        }
        val temporaryFile = File(context.cacheDir, "luckypet-backup-${System.currentTimeMillis()}.xlsx")
        try {
            FileOutputStream(temporaryFile).use { file ->
                ZipOutputStream(BufferedOutputStream(file)).use { zip ->
                    addText(zip, "[Content_Types].xml", contentTypes(tableRows.size))
                    addText(zip, "_rels/.rels", rootRelationships())
                    addText(zip, "xl/workbook.xml", workbookXml(tableRows))
                    addText(zip, "xl/_rels/workbook.xml.rels", workbookRelationships(tableRows.size))
                    addText(zip, "xl/styles.xml", stylesXml())
                    snapshotSheets.forEachIndexed { index, sheet ->
                        addText(zip, "xl/worksheets/sheet${index + 1}.xml", sheet)
                    }
                }
            }
            val output = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw IllegalStateException("Dokumen backup tidak dapat dibuka untuk ditulis.")
            output.use { target -> temporaryFile.inputStream().use { source -> source.copyTo(target) } }
        } finally {
            temporaryFile.delete()
        }
    }

    private fun sheetXml(cursor: Cursor): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        append("<row r=\"1\">")
        for (column in 0 until cursor.columnCount) {
            append(inlineCell(column, 1, cursor.getColumnName(column)))
        }
        append("</row>")
        var row = 2
        while (cursor.moveToNext()) {
            append("<row r=\"$row\">")
            for (column in 0 until cursor.columnCount) {
                val reference = "${columnName(column)}$row"
                when (cursor.getType(column)) {
                    Cursor.FIELD_TYPE_NULL -> Unit
                    Cursor.FIELD_TYPE_INTEGER -> append("<c r=\"$reference\"><v>${cursor.getLong(column)}</v></c>")
                    Cursor.FIELD_TYPE_FLOAT -> append("<c r=\"$reference\"><v>${cursor.getDouble(column)}</v></c>")
                    Cursor.FIELD_TYPE_BLOB -> append(inlineCell(column, row, Base64.encodeToString(cursor.getBlob(column), Base64.NO_WRAP)))
                    else -> append(inlineCell(column, row, cursor.getString(column).orEmpty()))
                }
            }
            append("</row>")
            row++
        }
        append("</sheetData></worksheet>")
    }

    private fun inlineCell(column: Int, row: Int, value: String): String {
        val reference = "${columnName(column)}$row"
        return "<c r=\"$reference\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${xml(value)}</t></is></c>"
    }

    private fun columnName(index: Int): String {
        var value = index + 1
        val result = StringBuilder()
        while (value > 0) {
            val remainder = (value - 1) % 26
            result.insert(0, ('A'.code + remainder).toChar())
            value = (value - 1) / 26
        }
        return result.toString()
    }

    private fun xml(value: String): String = buildString {
        value.forEach { char ->
            when (char) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (char == '\t' || char == '\n' || char == '\r' || char.code >= 0x20) append(char)
            }
        }
    }

    private fun addText(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypes(count: Int) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        repeat(count) { append("""<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""") }
        append("</Types>")
    }

    private fun rootRelationships() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

    private fun workbookXml(entries: List<Map.Entry<String, String>>) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
        entries.forEachIndexed { index, entry ->
            append("""<sheet name="${xml(entry.key)}" sheetId="${index + 1}" r:id="rId${index + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun workbookRelationships(count: Int) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        repeat(count) { index ->
            append("""<Relationship Id="rId${index + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${index + 1}.xml"/>""")
        }
        append("""<Relationship Id="rId${count + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun stylesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts><fills count="1"><fill><patternFill patternType="none"/></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""
}
