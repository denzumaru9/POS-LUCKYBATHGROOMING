package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.luckybathgrooming.pos.data.local.DailyBillingSummary
import com.luckybathgrooming.pos.data.local.DailyExpenseSummary
import com.luckybathgrooming.pos.data.local.DailyReceiptSummary
import com.luckybathgrooming.pos.data.local.DailyRefundSummary
import com.luckybathgrooming.pos.data.local.ProfitLossSummary
import com.luckybathgrooming.pos.data.local.FinanceReportDao
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun FinanceReportScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    dao: FinanceReportDao,
    onBack: () -> Unit
) {
    var period by remember { mutableStateOf("HARIAN") }
    var receipts by remember { mutableStateOf<List<DailyReceiptSummary>>(emptyList()) }
    var refunds by remember { mutableStateOf<List<DailyRefundSummary>>(emptyList()) }
    var wagePayoutsPaid by remember { mutableStateOf(0L) }
    var advancesIssued by remember { mutableStateOf(0L) }
    var advanceRepaymentsReceived by remember { mutableStateOf(0L) }
    var billing by remember { mutableStateOf(DailyBillingSummary(0L, 0, 0L)) }
    var profitLoss by remember { mutableStateOf(ProfitLossSummary(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0)) }
    var entries by remember { mutableStateOf<List<DailyExpenseSummary>>(emptyList()) }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var rangeLabel by remember { mutableStateOf("") }
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }

    suspend fun refresh() {
        loading = true
        try {
            val calendar = Calendar.getInstance()
            when (period) {
                "BULANAN" -> calendar.set(Calendar.DAY_OF_MONTH, 1)
                "TAHUNAN" -> { calendar.set(Calendar.DAY_OF_YEAR, 1); calendar.set(Calendar.MONTH, Calendar.JANUARY); calendar.set(Calendar.DAY_OF_MONTH, 1) }
            }
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val start = calendar.timeInMillis
            val endCalendar = calendar.clone() as Calendar
            when (period) {
                "HARIAN" -> endCalendar.add(Calendar.DAY_OF_MONTH, 1)
                "BULANAN" -> endCalendar.add(Calendar.MONTH, 1)
                else -> endCalendar.add(Calendar.YEAR, 1)
            }
            receipts = dao.paymentsReceived(start, endCalendar.timeInMillis)
            refunds = dao.refundsIssued(start, endCalendar.timeInMillis)
            wagePayoutsPaid = dao.wagePayoutsPaid(start, endCalendar.timeInMillis)
            advancesIssued = dao.advancesIssued(start, endCalendar.timeInMillis)
            advanceRepaymentsReceived = dao.advanceRepaymentsReceived(start, endCalendar.timeInMillis)
            billing = dao.billingSummary(start, endCalendar.timeInMillis)
            profitLoss = dao.revenueAndHpp(start, endCalendar.timeInMillis)
            entries = dao.financeEntries(start, endCalendar.timeInMillis)
            rangeLabel = when (period) {
                "HARIAN" -> SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date(start))
                "BULANAN" -> SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(Date(start))
                else -> SimpleDateFormat("yyyy", Locale.ROOT).format(Date(start))
            }
            message = ""
        } catch (error: Exception) {
            message = error.message ?: "Laporan gagal dimuat."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(actor.userId, period) {
        if (actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) refresh()
        else message = "Akses laporan hanya untuk Admin/Creator."
    }

    val totalReceipt = receipts.sumOf { it.receivedAmount }
    val totalRefund = refunds.sumOf { it.refundedAmount }
    val postedExpense = entries.filter { it.entryType == "EXPENSE" && it.status == "POSTED" }.sumOf { it.amount }
    val pendingExpense = entries.filter { it.entryType == "EXPENSE" && it.status == "PENDING" }.sumOf { it.amount }
    val capitalIn = entries.filter { it.entryType == "CAPITAL_IN" && it.status == "POSTED" }.sumOf { it.amount }
    val capitalOut = entries.filter { it.entryType == "CAPITAL_OUT" && it.status == "POSTED" }.sumOf { it.amount }
    val netCashMovement = totalReceipt - totalRefund + capitalIn + advanceRepaymentsReceived - postedExpense - capitalOut - wagePayoutsPaid - advancesIssued

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text("Laporan kas", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("HARIAN", "BULANAN", "TAHUNAN").forEach { option ->
                OutlinedButton(onClick = { period = option }, modifier = Modifier.weight(1f)) { Text(option) }
            }
        }
        Text(rangeLabel, fontWeight = FontWeight.SemiBold)
        if (loading) Text("Memuat laporan…")
        if (message.isNotBlank()) Text(message)
        SummaryCard("Tagihan dibuat pada periode", rupiah.format(billing.billedAmount))
        SummaryCard("Jumlah transaksi dibuat", billing.transactionCount.toString())
        SummaryCard("Sisa tagihan dari transaksi periode", rupiah.format(billing.outstandingAmount))
        SummaryCard("Penerimaan pembayaran POS", rupiah.format(totalReceipt))
        SummaryCard("Refund transaksi", rupiah.format(totalRefund))
        SummaryCard("Upah dibayar (arus kas)", rupiah.format(wagePayoutsPaid))
        SummaryCard("Kasbon dicairkan", rupiah.format(advancesIssued))
        SummaryCard("Cicilan kasbon diterima", rupiah.format(advanceRepaymentsReceived))
        SummaryCard("Pengeluaran disetujui", rupiah.format(postedExpense))
        SummaryCard("Pengajuan pengeluaran menunggu", rupiah.format(pendingExpense))
        SummaryCard("Modal masuk", rupiah.format(capitalIn))
        SummaryCard("Modal keluar", rupiah.format(capitalOut))
        SummaryCard("Perubahan kas bersih periode", rupiah.format(netCashMovement))
        Text("Rincian nilai bill dan snapshot biaya", fontWeight = FontWeight.Bold)
        SummaryCard("Nilai bill Grooming dibuat pada periode", rupiah.format(profitLoss.groomingRevenue))
        SummaryCard("Nilai bill Penitipan dibuat pada periode", rupiah.format(profitLoss.boardingRevenue))
        SummaryCard("Nilai bill item lainnya dibuat pada periode", rupiah.format(profitLoss.otherRevenue))
        SummaryCard("Total nilai item pada bill periode", rupiah.format(profitLoss.totalRevenue))
        SummaryCard("HPP Grooming (snapshot transaksi)", rupiah.format(profitLoss.groomingHpp))
        SummaryCard("HPP Penitipan (snapshot transaksi)", rupiah.format(profitLoss.boardingHpp))
        SummaryCard("HPP barang dagang (snapshot product ID)", rupiah.format(profitLoss.inventoryHppSnapshot))
        SummaryCard("Total HPP terukur", rupiah.format(profitLoss.totalHpp))
        SummaryCard("Beban operasional + write-off terposting", rupiah.format(profitLoss.postedOperatingExpense))
        SummaryCard("Upah harian, ongkos jemput + penyesuaian", rupiah.format(profitLoss.wageAccrual))
        SummaryCard("Komponen HPP payroll manual (belum dihitung)", rupiah.format(profitLoss.manualHppPayroll))
        
        Text("Catatan penting: rincian kategori di atas adalah nilai item pada bill menurut tanggal bill dibuat, bukan pendapatan yang sudah diterima. Pendapatan diakui berdasarkan kas saat pembayaran benar-benar diterima dan ditampilkan terpisah menurut tanggal penerimaan. Karena pembayaran satu bill dapat mencakup beberapa kategori dan aturan alokasi penerimaan per kategori belum ditetapkan, layar ini tidak menghitung laba-rugi. HPP Grooming/Penitipan dan modal barang ditampilkan sebagai snapshot transaksi untuk penelusuran, bukan hasil laba-rugi final. Refund ditampilkan menurut tanggal refund; beban terposting menurut tanggal pencatatan. Write-off stok merupakan beban non-kas. Upah harian, ongkos jemput, dan penyesuaian upah terakru dicatat terpisah dari pembayaran/pengambilan upah. HPP barang belum memiliki pembalikan untuk retur fisik; pajak, penyusutan, dan biaya lain yang belum dicatat juga belum tercakup.", fontSize = 12.sp)
        Text("Refund berdasarkan metode", fontWeight = FontWeight.Bold)
        if (refunds.isEmpty()) Text("Belum ada refund pada periode ini.")
        refunds.forEach { Text("${it.method}: ${rupiah.format(it.refundedAmount)} • ${it.refundCount} refund") }
        Text("Penerimaan berdasarkan metode", fontWeight = FontWeight.Bold)
        if (receipts.isEmpty()) Text("Belum ada penerimaan pada periode ini.")
        receipts.forEach { Text("${it.method}: ${rupiah.format(it.receivedAmount)} • ${it.paymentCount} pembayaran") }
        Text("Catatan keuangan berdasarkan jenis dan status", fontWeight = FontWeight.Bold)
        if (entries.isEmpty()) Text("Belum ada catatan keuangan pada periode ini.")
        entries.forEach { Text("${it.entryType} • ${it.status}: ${rupiah.format(it.amount)} • ${it.entryCount} catatan") }
        Text("Catatan: tagihan dikelompokkan menurut tanggal transaksi dibuat, sedangkan penerimaan dikelompokkan menurut tanggal pembayaran diterima. Perubahan kas bersih = penerimaan POS − refund + modal masuk + cicilan kasbon diterima − pengeluaran tunai terposting − modal keluar − upah dibayar − kasbon dicairkan. Write-off dan potongan kasbon bukan arus kas. Ini bukan saldo kas akhir atau laporan laba-rugi; pengajuan pending belum dihitung sebagai pengeluaran final.", fontSize = 12.sp)
        FinanceCsvExportButton(
            periodLabel = rangeLabel,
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
            netCashMovement = netCashMovement,
            enabled = !loading && rangeLabel.isNotBlank()
        )
        FinanceReportPdfExportButton(
            periodLabel = rangeLabel,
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
            netCashMovement = netCashMovement,
            enabled = !loading && rangeLabel.isNotBlank()
        )
    }
}

@Composable
private fun SummaryCard(label: String, value: String) {
    Card(colors = CardDefaults.cardColors()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 12.sp)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}


@Composable
private fun FinanceCsvExportButton(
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
    val totalRefund = refunds.sumOf { it.refundedAmount }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                message = "Mengekspor laporan…"
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val rows = buildList {
                            add(listOf("Kategori", "Rincian", "Nominal Rupiah", "Jumlah"))
                            add(listOf("Periode", periodLabel, "", ""))
                            add(listOf("Tagihan dibuat", "Total", billing.billedAmount.toString(), billing.transactionCount.toString()))
                            add(listOf("Piutang", "Sisa tagihan dari transaksi periode", billing.outstandingAmount.toString(), ""))
                            add(listOf("Nilai bill (tanggal dibuat; bukan pendapatan kas)", "Grooming", profitLoss.groomingRevenue.toString(), ""))
                            add(listOf("Nilai bill (tanggal dibuat; bukan pendapatan kas)", "Penitipan", profitLoss.boardingRevenue.toString(), ""))
                            add(listOf("Nilai bill (tanggal dibuat; bukan pendapatan kas)", "Item lainnya", profitLoss.otherRevenue.toString(), ""))
                            add(listOf("Snapshot biaya transaksi (tanggal bill)", "HPP Grooming", profitLoss.groomingHpp.toString(), ""))
                            add(listOf("Snapshot biaya transaksi (tanggal bill)", "HPP Penitipan", profitLoss.boardingHpp.toString(), ""))
                            add(listOf("Snapshot biaya transaksi (tanggal bill)", "HPP barang dagang (snapshot product ID)", profitLoss.inventoryHppSnapshot.toString(), ""))
                            add(listOf("Refund (tanggal refund)", "Total", profitLoss.refundAmount.toString(), ""))
                            add(listOf("Beban terposting (tanggal pencatatan)", "Operasional + write-off", profitLoss.postedOperatingExpense.toString(), ""))
                            
                            add(listOf("Penerimaan POS", "Total", totalReceipt.toString(), ""))
                            add(listOf("Refund", "Total", totalRefund.toString(), ""))
                            add(listOf("Pengupahan", "Upah dibayar (tunai/transfer/QRIS)", wagePayoutsPaid.toString(), ""))
                            add(listOf("Kasbon", "Kasbon dicairkan", advancesIssued.toString(), ""))
                            add(listOf("Kasbon", "Cicilan tunai/transfer diterima", advanceRepaymentsReceived.toString(), ""))
                            add(listOf("Akrual payroll (belum dialokasikan ke laba-rugi)", "Upah harian, ongkos jemput + penyesuaian", profitLoss.wageAccrual.toString(), ""))
                            add(listOf("Referensi payroll", "HPP payroll manual (belum dihitung)", profitLoss.manualHppPayroll.toString(), ""))
                            add(listOf("Pengeluaran", "Terposting", postedExpense.toString(), ""))
                            add(listOf("Pengeluaran", "Menunggu persetujuan", pendingExpense.toString(), ""))
                            add(listOf("Modal", "Masuk", capitalIn.toString(), ""))
                            add(listOf("Modal", "Keluar", capitalOut.toString(), ""))
                            add(listOf("Kas", "Perubahan bersih periode", netCashMovement.toString(), ""))
                            receipts.forEach { add(listOf("Penerimaan per metode", it.method, it.receivedAmount.toString(), it.paymentCount.toString())) }
                            refunds.forEach { add(listOf("Refund per metode", it.method, it.refundedAmount.toString(), it.refundCount.toString())) }
                            entries.forEach { add(listOf("Buku kas", "${it.entryType} • ${it.status}", it.amount.toString(), it.entryCount.toString())) }
                        }
                        val csv = rows.joinToString("\n") { row ->
                            row.joinToString(";") { value -> "\"${value.replace("\"", "\"\"")}\"" }
                        }
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Lokasi file CSV tidak dapat dibuka.")
                        output.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                    }
                }
                message = result.fold(
                    onSuccess = { "Laporan CSV berhasil disimpan." },
                    onFailure = { it.message ?: "Ekspor CSV gagal." }
                )
            }
        } else {
            message = "Ekspor CSV dibatalkan."
        }
    }
    Button(
        enabled = enabled,
        onClick = { launcher.launch("luckypet-laporan-${periodLabel.replace(' ', '-')}.csv") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Ekspor laporan CSV") }
    if (message.isNotBlank()) Text(message, fontSize = 12.sp)
}
