package com.luckybathgrooming.pos

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import com.luckybathgrooming.pos.data.local.DailyBillingSummary
import com.luckybathgrooming.pos.data.local.DailyExpenseSummary
import com.luckybathgrooming.pos.data.local.DailyReceiptSummary
import com.luckybathgrooming.pos.data.local.DailyRefundSummary
import com.luckybathgrooming.pos.data.local.ProfitLossSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FinanceReportPdfExportButton(
    periodLabel: String,
    billing: DailyBillingSummary,
    profitLoss: ProfitLossSummary,
    receipts: List<DailyReceiptSummary>,
    refunds: List<DailyRefundSummary>,
    wagePayoutsPaid: Long,
    advancesIssued: Long,
    advanceRepaymentsReceived: Long,
    entries: List<DailyExpenseSummary>,
    totalReceipt: Long,
    postedExpense: Long,
    pendingExpense: Long,
    capitalIn: Long,
    capitalOut: Long,
    netCashMovement: Long,
    enabled: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri == null) {
            message = "Ekspor PDF dibatalkan."
        } else {
            scope.launch {
                message = "Menyimpan laporan PDF…"
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        FinanceReportPdfWriter.write(
                            context = context,
                            uri = uri,
                            periodLabel = periodLabel,
                            billing = billing,
                            profitLoss = profitLoss,
                            receipts = receipts,
                            refunds = refunds,
                            wagePayoutsPaid = wagePayoutsPaid,
                            advancesIssued = advancesIssued,
                            advanceRepaymentsReceived = advanceRepaymentsReceived,
                            entries = entries,
                            totalReceipt = totalReceipt,
                            postedExpense = postedExpense,
                            pendingExpense = pendingExpense,
                            capitalIn = capitalIn,
                            capitalOut = capitalOut,
                            netCashMovement = netCashMovement
                        )
                    }
                }
                message = result.fold(
                    onSuccess = { "Laporan PDF berhasil disimpan." },
                    onFailure = { it.message ?: "Ekspor PDF gagal." }
                )
            }
        }
    }
    OutlinedButton(
        enabled = enabled,
        onClick = { launcher.launch("luckypet-laporan-${periodLabel.replace(' ', '-')}.pdf") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Ekspor laporan PDF") }
    if (message.isNotBlank()) Text(message)
}

private object FinanceReportPdfWriter {
    fun write(
        context: Context,
        uri: Uri,
        periodLabel: String,
        billing: DailyBillingSummary,
        profitLoss: ProfitLossSummary,
        receipts: List<DailyReceiptSummary>,
        refunds: List<DailyRefundSummary>,
        wagePayoutsPaid: Long,
        advancesIssued: Long,
        advanceRepaymentsReceived: Long,
        entries: List<DailyExpenseSummary>,
        totalReceipt: Long,
        postedExpense: Long,
        pendingExpense: Long,
        capitalIn: Long,
        capitalOut: Long,
        netCashMovement: Long
    ) {
        val output = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Lokasi penyimpanan PDF tidak dapat dibuka.")
        output.use { writeTo(it, periodLabel, billing, profitLoss, receipts, refunds,
            wagePayoutsPaid, advancesIssued, advanceRepaymentsReceived, entries,
            totalReceipt, postedExpense, pendingExpense, capitalIn, capitalOut, netCashMovement) }
    }

    private fun writeTo(
        output: OutputStream,
        periodLabel: String,
        billing: DailyBillingSummary,
        profitLoss: ProfitLossSummary,
        receipts: List<DailyReceiptSummary>,
        refunds: List<DailyRefundSummary>,
        wagePayoutsPaid: Long,
        advancesIssued: Long,
        advanceRepaymentsReceived: Long,
        entries: List<DailyExpenseSummary>,
        totalReceipt: Long,
        postedExpense: Long,
        pendingExpense: Long,
        capitalIn: Long,
        capitalOut: Long,
        netCashMovement: Long
    ) {
        val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val note = Paint(body).apply { textSize = 9f }
        val width = 595
        val height = 842
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
            var canvas = page.canvas
            var y = 48f
            fun nextPage() {
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            fun drawWrapped(value: String, paint: Paint, indent: Float = 0f) {
                val maxWidth = width - 80f - indent
                val words = value.split(Regex("\\s+")).filter { it.isNotEmpty() }
                var line = ""
                val lines = mutableListOf<String>()
                for (word in words) {
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (line.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                        lines += line
                        line = word
                    } else {
                        line = candidate
                    }
                }
                if (line.isNotEmpty()) lines += line
                if (lines.isEmpty()) lines += ""
                for (part in lines) {
                    if (y > height - 48f) nextPage()
                    canvas.drawText(part, 40f + indent, y, paint)
                    y += if (paint === title) 26f else 17f
                }
            }
            fun section(label: String) {
                y += 7f
                if (y > height - 55f) nextPage()
                drawWrapped(label, heading)
            }
            fun item(label: String, amount: Long) {
                drawWrapped("$label: ${rupiah.format(amount)}", body, 8f)
            }

            drawWrapped("LuckyPet POS — Laporan Keuangan", title)
            drawWrapped("Periode: $periodLabel", body)
            y += 8f
            section("Tagihan dan nilai bill (berdasarkan tanggal bill dibuat)")
            item("Total tagihan dibuat", billing.billedAmount)
            drawWrapped("Jumlah transaksi: ${billing.transactionCount}", body, 8f)
            item("Sisa tagihan dari transaksi periode", billing.outstandingAmount)
            item("Nilai item Grooming pada bill", profitLoss.groomingRevenue)
            item("Nilai item Penitipan pada bill", profitLoss.boardingRevenue)
            item("Nilai item lainnya pada bill", profitLoss.otherRevenue)
            section("Snapshot biaya transaksi (bukan pengakuan laba-rugi final)")
            item("HPP Grooming", profitLoss.groomingHpp)
            item("HPP Penitipan", profitLoss.boardingHpp)
            item("HPP barang dagang", profitLoss.inventoryHppSnapshot)
            item("Refund (tanggal refund)", profitLoss.refundAmount)
            item("Beban operasional + write-off terposting", profitLoss.postedOperatingExpense)
            section("Penerimaan dan pergerakan kas")
            item("Penerimaan pembayaran POS", totalReceipt)
            item("Refund dibayarkan", refunds.sumOf { it.refundedAmount })
            item("Pengeluaran tunai terposting", postedExpense)
            item("Pengajuan pengeluaran menunggu", pendingExpense)
            item("Modal masuk", capitalIn)
            item("Modal keluar", capitalOut)
            item("Kasbon dicairkan", advancesIssued)
            item("Cicilan kasbon tunai/transfer diterima", advanceRepaymentsReceived)
            item("Upah dibayar (arus kas)", wagePayoutsPaid)
            item("Perubahan kas bersih periode", netCashMovement)
            section("Akrual payroll (terpisah dari pembayaran)")
            item("Upah harian, ongkos jemput, penyesuaian", profitLoss.wageAccrual)
            item("HPP payroll manual (referensi; tidak dihitung ulang)", profitLoss.manualHppPayroll)
            section("Penerimaan berdasarkan metode")
            if (receipts.isEmpty()) drawWrapped("Tidak ada penerimaan pada periode ini.", body, 8f)
            receipts.forEach { drawWrapped("${it.method}: ${rupiah.format(it.receivedAmount)} • ${it.paymentCount} pembayaran", body, 8f) }
            section("Refund berdasarkan metode")
            if (refunds.isEmpty()) drawWrapped("Tidak ada refund pada periode ini.", body, 8f)
            refunds.forEach { drawWrapped("${it.method}: ${rupiah.format(it.refundedAmount)} • ${it.refundCount} refund", body, 8f) }
            section("Buku kas berdasarkan jenis dan status")
            if (entries.isEmpty()) drawWrapped("Tidak ada catatan keuangan pada periode ini.", body, 8f)
            entries.forEach {
                drawWrapped("${it.entryType} • ${it.status}: ${rupiah.format(it.amount)} • ${it.entryCount} catatan", body, 8f)
            }
            section("Catatan dasar pengakuan")
            drawWrapped(
                "Pendapatan diakui berdasarkan kas pada tanggal pembayaran diterima. Rincian kategori bill di atas adalah nilai item menurut tanggal bill dibuat, bukan pendapatan kas per kategori. Alokasi penerimaan untuk bill campuran belum ditetapkan; laporan ini tidak menghitung laba-rugi.",
                note
            )
            drawWrapped(
                "HPP dan modal barang adalah snapshot transaksi. Write-off stok merupakan beban non-kas. Upah harian/ongkos/penyesuaian adalah akrual yang ditampilkan terpisah dari pembayaran. HPP payroll manual hanya referensi dan tidak dijumlahkan kembali.",
                note
            )
            drawWrapped(
                "Perubahan kas bersih periode bukan saldo kas akhir. Pengajuan pending belum menjadi pengeluaran final. Pajak, penyusutan, retur barang dengan pembalikan HPP, dan komponen lain yang belum ditetapkan belum termasuk.",
                note
            )
            document.finishPage(page)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }
}
