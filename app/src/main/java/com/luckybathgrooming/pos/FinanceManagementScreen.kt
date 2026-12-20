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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckybathgrooming.pos.data.repository.FinanceEntryRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FinanceManagementScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    repository: FinanceEntryRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val entries by repository.observeEntries(actor).collectAsState(initial = emptyList())
    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("TUNAI") }
    var type by remember { mutableStateOf("EXPENSE") }
    var menu by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val rejectionReasons = remember { mutableStateMapOf<Long, String>() }
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }
    val manager = actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)

    fun submit(action: suspend () -> Unit) {
        scope.launch {
            busy = true
            try {
                action()
                message = "Catatan berhasil disimpan."
                amount = ""; description = ""; source = ""
            } catch (error: Exception) {
                message = error.message ?: "Catatan gagal disimpan."
            } finally {
                busy = false
            }
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text("Keuangan & Pengeluaran", fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Text(if (manager) "Catatan Admin/Creator langsung dibukukan. Pengajuan Kasir harus disetujui Admin/Creator." else "Pengeluaran Kasir akan masuk status menunggu persetujuan.")
        if (message.isNotBlank()) Text(message)
        if (manager) {
            OutlinedButton(onClick = { menu = "type" }) { Text("Jenis: $type") }
            DropdownMenu(expanded = menu == "type", onDismissRequest = { menu = "" }) {
                listOf("EXPENSE", "CAPITAL_IN", "CAPITAL_OUT").forEach { value ->
                    DropdownMenuItem(text = { Text(value) }, onClick = { type = value; menu = "" })
                }
            }
        }
        OutlinedTextField(category, { category = it }, label = { Text("Kategori") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Nominal (Rp)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedButton(onClick = { menu = "method" }) { Text("Metode: $method") }
        DropdownMenu(expanded = menu == "method", onDismissRequest = { menu = "" }) {
            listOf("TUNAI", "TRANSFER", "QRIS").forEach { value ->
                DropdownMenuItem(text = { Text(value) }, onClick = { method = value; menu = "" })
            }
        }
        OutlinedTextField(description, { description = it }, label = { Text("Keterangan") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(source, { source = it }, label = { Text("Referensi (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(enabled = !busy && category.isNotBlank() && amount.toLongOrNull()?.let { it > 0L } == true,
            onClick = {
                submit {
                    val nominal = amount.toLong()
                    when (type) {
                        "CAPITAL_IN", "CAPITAL_OUT" -> repository.recordCapital(actor, type, category, nominal, method, description, source, System.currentTimeMillis())
                        else -> repository.recordExpense(actor, category, nominal, method, description, source, System.currentTimeMillis())
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Menyimpan…" else "Simpan catatan") }

        Text("Riwayat buku kas", fontWeight = FontWeight.Bold)
        if (entries.isEmpty()) Text("Belum ada catatan keuangan.")
        entries.forEach { entry ->
            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${entry.entryType} • ${entry.category}", fontWeight = FontWeight.SemiBold)
                    Text(rupiah.format(entry.amountRupiah), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${entry.status} • ${entry.paymentMethod} • ${entry.description}", fontSize = 12.sp)
                    if (entry.sourceReference.isNotBlank()) Text("Ref: ${entry.sourceReference}", fontSize = 12.sp)
                    if (manager && entry.entryType == "EXPENSE" && entry.status == "PENDING" && entry.createdByUserId != actor.userId) {
                        Button(enabled = !busy, onClick = {
                            submit { repository.approveExpense(actor, entry.entryId, System.currentTimeMillis()) }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Setujui pengeluaran #${entry.entryId}") }
                        OutlinedTextField(
                            value = rejectionReasons[entry.entryId].orEmpty(),
                            onValueChange = { rejectionReasons[entry.entryId] = it.take(300) },
                            label = { Text("Alasan penolakan wajib diisi") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = !busy && !rejectionReasons[entry.entryId].isNullOrBlank(),
                            onClick = {
                                val reason = rejectionReasons[entry.entryId].orEmpty()
                                submit {
                                    repository.rejectExpense(actor, entry.entryId, reason, System.currentTimeMillis())
                                    rejectionReasons.remove(entry.entryId)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Tolak pengajuan #${entry.entryId}") }
                    }
                }
            }
        }
    }
}
