package com.luckybathgrooming.pos

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.luckybathgrooming.pos.data.backup.BackupWorkbookRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupManagementScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    repository: BackupWorkbookRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val jobs by repository.observeRecent().collectAsState(initial = emptyList())
    var destinationName by remember { mutableStateOf(repository.destinationName()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val formatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")) }
    val manager = actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)

    val destinationPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            repository.setDestination(actor, uri)
            destinationName = repository.destinationName()
            scope.launch {
                busy = true
                try {
                    val complete = repository.retryPending()
                    message = if (complete) "Workbook tujuan disimpan. Antrean backup diproses."
                        else "Sebagian ekspor gagal. Retry otomatis telah dijadwalkan."
                } catch (error: Exception) {
                    message = error.message ?: "Gagal memproses antrean backup."
                } finally {
                    busy = false
                }
            }
        }
    }

    fun runBackup(action: suspend () -> Unit) {
        scope.launch {
            busy = true
            try {
                action()
                message = "Permintaan backup selesai diproses."
                destinationName = repository.destinationName()
            } catch (error: Exception) {
                message = error.message ?: "Backup gagal."
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text("Backup Workbook", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text("Backup workbook Excel lokal. Data operasional tetap tersimpan di Room; kegagalan ekspor tidak membatalkan transaksi.")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dokumen tujuan", style = MaterialTheme.typography.titleMedium)
                Text(destinationName)
                Button(
                    enabled = manager && !busy,
                    onClick = { destinationPicker.launch("LuckyPet_POS_Backup.xlsx") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Pilih / buat workbook Excel") }
                Text("Workbook menyimpan customer, kucing, transaksi, rincian item, pembayaran, buku kas, audit, master layanan, penitipan, dan pengupahan. Kredensial akun tidak diekspor. Fitur restore tervalidasi masih dalam pengerjaan.")
            }
        }
        Button(
            enabled = manager && !busy && repository.destinationUri() != null,
            onClick = { runBackup { repository.exportNow(actor) } },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "Memproses…" else "Ekspor workbook sekarang") }
        OutlinedButton(
            enabled = manager && !busy,
            onClick = { runBackup { if (!repository.retryPending()) throw IllegalStateException("Sebagian ekspor gagal. Retry otomatis telah dijadwalkan.") } },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Coba ulang antrean tertunda") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Text("Riwayat backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (jobs.isEmpty()) Text("Belum ada aktivitas backup.")
        jobs.forEach { job ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(job.status, fontWeight = FontWeight.Bold)
                    Text("Dibuat: ${formatter.format(Date(job.createdAtEpochMillis))}")
                    Text("Percobaan: ${job.attemptCount}")
                    if (job.lastError.isNotBlank()) Text(job.lastError, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
