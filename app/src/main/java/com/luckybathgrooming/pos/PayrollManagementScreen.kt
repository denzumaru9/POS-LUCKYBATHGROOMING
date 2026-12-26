package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckybathgrooming.pos.data.repository.PayrollRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PayrollManagementScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    repository: PayrollRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val employees by repository.observeEmployees().collectAsState(initial = emptyList())
    var selectedEmployeeId by remember { mutableStateOf(0L) }
    val selectedEmployee = employees.firstOrNull { it.employeeId == selectedEmployeeId } ?: employees.firstOrNull()
    val wageLedger by (selectedEmployee?.let { repository.observeWageLedger(it.employeeId) }
        ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(initial = emptyList())
    val payouts by (selectedEmployee?.let { repository.observePayouts(it.employeeId) }
        ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(initial = emptyList())
    val advances by (selectedEmployee?.let { repository.observeAdvances(it.employeeId) }
        ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(initial = emptyList())
    val repayments by (selectedEmployee?.let { repository.observeAdvanceRepayments(it.employeeId) }
        ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(initial = emptyList())
    var message by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var newEmployeeDailyWage by remember { mutableStateOf("") }
    var updatedEmployeeDailyWage by remember { mutableStateOf("") }
    var componentType by remember { mutableStateOf("HPP_GROOMING") }
    var componentAmount by remember { mutableStateOf("") }
    var componentDescription by remember { mutableStateOf("") }
    var sourceTransactionId by remember { mutableStateOf("") }
    var payoutAmount by remember { mutableStateOf("") }
    var payoutMethod by remember { mutableStateOf("TUNAI") }
    var advanceAmount by remember { mutableStateOf("") }
    var advanceDescription by remember { mutableStateOf("") }
    var repaymentAdvanceId by remember { mutableStateOf("") }
    var repaymentAmount by remember { mutableStateOf("") }
    var repaymentMethod by remember { mutableStateOf("TUNAI") }
    var menu by remember { mutableStateOf("") }
    var periodKey by remember { mutableStateOf("BULANAN") }
    var wageBalance by remember { mutableStateOf(0L) }
    var advanceBalance by remember { mutableStateOf(0L) }
    var advanceBalances by remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }
    val periodRange = remember(periodKey) {
        val calendar = java.util.Calendar.getInstance()
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        when (periodKey) {
            "HARIAN" -> Unit
            "MINGGUAN" -> {
                val day = calendar.get(java.util.Calendar.DAY_OF_WEEK)
                val offset = (day + 5) % 7
                calendar.add(java.util.Calendar.DAY_OF_MONTH, -offset)
            }
            else -> calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        val start = calendar.timeInMillis
        when (periodKey) {
            "HARIAN" -> calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
            "MINGGUAN" -> calendar.add(java.util.Calendar.WEEK_OF_YEAR, 1)
            else -> calendar.add(java.util.Calendar.MONTH, 1)
        }
        start to calendar.timeInMillis
    }
    val periodSummary by (selectedEmployee?.let {
        repository.observePeriodSummary(it.employeeId, periodRange.first, periodRange.second)
    } ?: kotlinx.coroutines.flow.flowOf(null)).collectAsState(initial = null)

    LaunchedEffect(selectedEmployee?.employeeId, wageLedger, payouts, advances, repayments) {
        selectedEmployee?.let {
            wageBalance = repository.wageBalance(it.employeeId)
            advanceBalance = repository.outstandingAdvanceBalance(it.employeeId)
            advanceBalances = advances.associate { advance ->
                advance.advanceId to repository.outstandingForAdvance(it.employeeId, advance.advanceId)
            }
        } ?: run { wageBalance = 0L; advanceBalance = 0L }
    }

    fun submit(action: suspend () -> Unit) {
        scope.launch {
            try {
                action()
                message = "Data berhasil disimpan."
            } catch (error: Exception) {
                message = error.message ?: "Data gagal disimpan."
            }
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text("Pengupahan & Kasbon", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text("Semua pencatatan dan persetujuan dilakukan Admin/Creator serta masuk audit.", fontSize = 12.sp)
        if (message.isNotBlank()) Text(message, fontSize = 12.sp)

        Card(colors = CardDefaults.cardColors()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tambah karyawan", fontWeight = FontWeight.Bold)
                OutlinedTextField(code, { code = it }, label = { Text("Kode karyawan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(name, { name = it }, label = { Text("Nama karyawan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(newEmployeeDailyWage, { newEmployeeDailyWage = it.filter(Char::isDigit) }, label = { Text("Upah harian tetap (Rp)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(enabled = code.isNotBlank() && name.isNotBlank() && newEmployeeDailyWage.isNotBlank(), onClick = {
                    submit {
                        repository.createEmployee(actor, code, name, newEmployeeDailyWage.toLong(), System.currentTimeMillis())
                        code = ""; name = ""; newEmployeeDailyWage = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Simpan karyawan") }
            }
        }

        if (employees.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Karyawan", fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { menu = "employee" }) {
                        Text(selectedEmployee?.let { "${it.displayName} • ${it.employeeCode}" } ?: "Pilih karyawan")
                    }
                    DropdownMenu(expanded = menu == "employee", onDismissRequest = { menu = "" }) {
                        employees.forEach { employee ->
                            DropdownMenuItem(text = { Text("${employee.displayName} • ${if (employee.active) "Aktif" else "Nonaktif"}") },
                                onClick = { selectedEmployeeId = employee.employeeId; updatedEmployeeDailyWage = ""; menu = "" })
                        }
                    }
                    selectedEmployee?.let { employee ->
                        Text("Upah harian tetap: ${rupiah.format(employee.dailyWageRupiah)}")
                        Button(enabled = employee.active && employee.dailyWageRupiah > 0L, onClick = {
                            submit { repository.recordDailyWage(actor, employee.employeeId, System.currentTimeMillis()) }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Catat upah harian hari ini") }
                        Text("Saldo upah tersedia (akumulasi): ${rupiah.format(wageBalance)}", fontWeight = FontWeight.Bold)
                        Text("Rekap upah karyawan", fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("HARIAN", "MINGGUAN", "BULANAN").forEach { key ->
                                OutlinedButton(onClick = { periodKey = key }) {
                                    Text(if (periodKey == key) "• $key" else key)
                                }
                            }
                        }
                        periodSummary?.let { summary ->
                            Text("Upah harian: ${rupiah.format(summary.dailyWage)}")
                            Text("HPP Grooming: ${rupiah.format(summary.groomingHpp)}")
                            Text("HPP Penitipan: ${rupiah.format(summary.boardingHpp)}")
                            Text("Ongkos antar-jemput: ${rupiah.format(summary.transport)}")
                            Text("Penyesuaian: ${rupiah.format(summary.adjustments)}")
                            Text("Upah kotor periode: ${rupiah.format(summary.grossEarned)}", fontWeight = FontWeight.Bold)
                            Text("Pembayaran/pengambilan: ${rupiah.format(summary.paid)}")
                            Text("Sisa upah periode: ${rupiah.format(summary.remaining)}", fontWeight = FontWeight.Bold)
                        }
                        Text("Saldo kasbon: ${rupiah.format(advanceBalance)}", fontWeight = FontWeight.Bold)
                        OutlinedTextField(updatedEmployeeDailyWage, { updatedEmployeeDailyWage = it.filter(Char::isDigit) },
                            label = { Text("Ubah upah harian (Rp)") }, modifier = Modifier.fillMaxWidth())
                        Button(enabled = updatedEmployeeDailyWage.isNotBlank(), onClick = {
                            submit { repository.updateDailyWage(actor, employee.employeeId, updatedEmployeeDailyWage.toLong(), System.currentTimeMillis()); updatedEmployeeDailyWage = "" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Perbarui upah harian") }
                        OutlinedButton(onClick = {
                            submit { repository.setEmployeeActive(actor, employee.employeeId, !employee.active, System.currentTimeMillis()) }
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (employee.active) "Nonaktifkan karyawan" else "Aktifkan karyawan") }
                    }
                }
            }

            selectedEmployee?.let { employee ->
                Card(colors = CardDefaults.cardColors()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tambah komponen upah", fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { menu = "component" }) { Text("Komponen: $componentType") }
                        DropdownMenu(expanded = menu == "component", onDismissRequest = { menu = "" }) {
                            listOf("HPP_GROOMING", "HPP_PENITIPAN", "ONGKOS_ANTAR_JEMPUT", "PENYESUAIAN").forEach {
                                DropdownMenuItem(text = { Text(it) }, onClick = { componentType = it; menu = "" })
                            }
                        }
                        OutlinedTextField(componentAmount, { componentAmount = it.filter(Char::isDigit) }, label = { Text("Nominal (Rp)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            sourceTransactionId,
                            { sourceTransactionId = it.filter(Char::isDigit) },
                            label = { Text(if (componentType == "PENYESUAIAN") "ID transaksi sumber (opsional)" else "ID transaksi sumber (wajib)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            if (componentType == "HPP_GROOMING" || componentType == "HPP_PENITIPAN")
                                "Alokasi HPP dibatasi oleh snapshot HPP transaksi sumber dan total alokasi semua karyawan."
                            else if (componentType == "ONGKOS_ANTAR_JEMPUT")
                                "Tautkan ongkos ke bill/kejadian sumber agar dapat ditelusuri."
                            else "Penyesuaian manual dapat dicatat tanpa transaksi sumber."
                        )
                        OutlinedTextField(componentDescription, { componentDescription = it }, label = { Text("Keterangan") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            enabled = (componentAmount.toLongOrNull() ?: 0L) > 0L &&
                                (componentType == "PENYESUAIAN" || sourceTransactionId.toLongOrNull()?.let { it > 0L } == true),
                            onClick = {
                                submit {
                                    repository.recordWageComponent(actor, employee.employeeId,
                                        sourceTransactionId.toLongOrNull(), componentType, componentAmount.toLong(),
                                        componentDescription, System.currentTimeMillis())
                                    componentAmount = ""; sourceTransactionId = ""; componentDescription = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Catat komponen upah") }
                    }
                }

                Card(colors = CardDefaults.cardColors()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pembayaran / pengambilan upah", fontWeight = FontWeight.Bold)
                        OutlinedTextField(payoutAmount, { payoutAmount = it.filter(Char::isDigit) }, label = { Text("Nominal (Rp)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = { menu = "payout" }) { Text("Metode: $payoutMethod") }
                        DropdownMenu(expanded = menu == "payout", onDismissRequest = { menu = "" }) {
                            listOf("TUNAI", "TRANSFER", "QRIS").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { payoutMethod = it; menu = "" }) }
                        }
                        Button(enabled = payoutAmount.isNotBlank(), onClick = {
                            submit { repository.recordPayout(actor, employee.employeeId, payoutAmount.toLong(), payoutMethod, now = System.currentTimeMillis()); payoutAmount = "" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Catat pembayaran upah") }
                    }
                }

                Card(colors = CardDefaults.cardColors()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Kasbon baru (persetujuan Admin)", fontWeight = FontWeight.Bold)
                        OutlinedTextField(advanceAmount, { advanceAmount = it.filter(Char::isDigit) }, label = { Text("Nominal kasbon (Rp)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(advanceDescription, { advanceDescription = it }, label = { Text("Keterangan") }, modifier = Modifier.fillMaxWidth())
                        Button(enabled = advanceAmount.isNotBlank(), onClick = {
                            submit { repository.recordAdvance(actor, employee.employeeId, advanceAmount.toLong(), advanceDescription, System.currentTimeMillis()); advanceAmount = ""; advanceDescription = "" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Setujui & catat kasbon") }
                    }
                }

                Card(colors = CardDefaults.cardColors()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Cicilan / pelunasan kasbon", fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { menu = "repaymentAdvance" }, modifier = Modifier.fillMaxWidth()) {
                            val selectedAdvance = advances.firstOrNull { it.advanceId.toString() == repaymentAdvanceId }
                            Text(selectedAdvance?.let { "Kasbon #${it.advanceId} • sisa ${rupiah.format(advanceBalances[it.advanceId] ?: 0L)}" }
                                ?: "Pilih kasbon yang akan dicicil")
                        }
                        DropdownMenu(expanded = menu == "repaymentAdvance", onDismissRequest = { menu = "" }) {
                            advances.filter { (advanceBalances[it.advanceId] ?: 0L) > 0L }.forEach { advance ->
                                DropdownMenuItem(
                                    text = { Text("Kasbon #${advance.advanceId} • sisa ${rupiah.format(advanceBalances[advance.advanceId] ?: 0L)}") },
                                    onClick = { repaymentAdvanceId = advance.advanceId.toString(); menu = "" }
                                )
                            }
                        }
                        if (advances.none { (advanceBalances[it.advanceId] ?: 0L) > 0L }) {
                            Text("Tidak ada kasbon dengan saldo tersisa.")
                        }
                        OutlinedTextField(repaymentAmount, { repaymentAmount = it.filter(Char::isDigit) }, label = { Text("Nominal cicilan (Rp)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = { menu = "repayment" }) { Text("Metode: $repaymentMethod") }
                        DropdownMenu(expanded = menu == "repayment", onDismissRequest = { menu = "" }) {
                            listOf("TUNAI", "TRANSFER", "POTONGAN_UPAH").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { repaymentMethod = it; menu = "" }) }
                        }
                        Button(enabled = repaymentAdvanceId.isNotBlank() && repaymentAmount.isNotBlank() && (advanceBalances[repaymentAdvanceId.toLongOrNull()] ?: 0L) > 0L, onClick = {
                            submit {
                                repository.recordAdvanceRepayment(actor, repaymentAdvanceId.toLong(), employee.employeeId,
                                    repaymentAmount.toLong(), repaymentMethod,
                                    availableWageRupiah = if (repaymentMethod == "POTONGAN_UPAH") wageBalance else null,
                                    now = System.currentTimeMillis())
                                repaymentAdvanceId = ""; repaymentAmount = ""
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Catat cicilan") }
                    }
                }

                Text("Riwayat komponen upah", fontWeight = FontWeight.Bold)
                wageLedger.forEach { Text("${it.componentType} • ${rupiah.format(it.amountRupiah)} • ${it.description}", fontSize = 12.sp) }
                Text("Riwayat pembayaran upah", fontWeight = FontWeight.Bold)
                payouts.forEach { Text("${rupiah.format(it.amountRupiah)} • ${it.paymentMethod} • ${it.reference}", fontSize = 12.sp) }
                Text("Riwayat kasbon", fontWeight = FontWeight.Bold)
                advances.forEach { advance -> Text("ID ${advance.advanceId} • ${rupiah.format(advance.amountRupiah)} • sisa ${rupiah.format(advanceBalances[advance.advanceId] ?: 0L)} • ${advance.description}", fontSize = 12.sp) }
                repayments.forEach { Text("Cicilan kasbon #${it.advanceId} • ${rupiah.format(it.amountRupiah)} • ${it.paymentMethod}", fontSize = 12.sp) }
            }
        } else {
            Text("Belum ada data karyawan. Tambahkan karyawan terlebih dahulu.")
        }
    }
}
