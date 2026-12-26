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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.net.Uri
import com.luckybathgrooming.pos.data.backup.BackupWorkbookRepository
import com.luckybathgrooming.pos.data.backup.BackupWorkbookRestorer
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupManagementScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    repository: BackupWorkbookRepository,
    restorer: BackupWorkbookRestorer,
    onBack: () -> Unit,
    onRestoreCompleted: () -> Unit = onBack
) {
    val scope = rememberCoroutineScope()
    val jobs by repository.observeRecent().collectAsState(initial = emptyList())
    var destinationName by remember { mutableStateOf(repository.destinationName()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var restoreSource by remember { mutableStateOf<Uri?>(null) }
    var preRestoreDestination by remember { mutableStateOf<Uri?>(null) }
    var restorePassword by remember { mutableStateOf("") }
    var confirmRestore by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val formatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")) }
    val manager = actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)

    val restoreSourcePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val previousSource = restoreSource
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                val persisted = context.contentResolver.persistedUriPermissions.any {
                    it.uri == uri && it.isReadPermission
                }
                require(persisted) {
                    "Izin baca permanen untuk workbook sumber tidak tersedia. Pilih file dari penyimpanan lain."
                }
                restoreSource = uri
                if (previousSource != null && previousSource != uri) {
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            previousSource,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                message = ""
            } catch (error: Exception) {
                restoreSource = null
                if (previousSource != null) {
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            previousSource,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                message = error.message ?: "Izin baca workbook sumber tidak dapat disimpan."
            }
        }
    }
    val preRestorePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) preRestoreDestination = uri
    }

    val destinationPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            try {
                repository.setDestination(actor, uri)
                destinationName = repository.destinationName()
                scope.launch {
                    busy = true
                    try {
                        val complete = repository.retryPending()
                        message = if (complete) "Workbook tujuan disimpan. Antrean backup diproses."
                            else "Sebagian ekspor gagal. Retry otomatis telah dijadwalkan."
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        message = error.message ?: "Gagal memproses antrean backup."
                    } finally {
                        busy = false
                    }
                }
            } catch (error: Exception) {
                destinationName = repository.destinationName()
                message = error.message ?: "Izin akses workbook tidak dapat disimpan."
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
            } catch (cancelled: CancellationException) {
                throw cancelled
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
        Text("Batas workbook untuk menjaga memori perangkat: maksimal 50.000 baris gabungan termasuk header, 64 kolom per sheet, 8 MiB per sheet, dan 31 MiB total data sheet. File arsip maksimal 100 MiB.")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dokumen tujuan", style = MaterialTheme.typography.titleMedium)
                Text(destinationName)
                Button(
                    enabled = manager && !busy,
                    onClick = { destinationPicker.launch("LuckyPet_POS_Backup.xlsx") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Pilih / buat workbook Excel") }
                Text("Workbook menyimpan customer, kucing, transaksi, rincian item, pembayaran, buku kas, audit, master layanan, penitipan, dan pengupahan. Kredensial akun tidak diekspor. Restore tersedia dengan validasi format, backup-before-restore, pemetaan akun, dan rollback transaksi; wajib diuji sebelum digunakan.")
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
        Text("Pemulihan workbook", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Restore mengganti data bisnis lokal. Akun login perangkat tetap dipertahankan; akun historis yang menjadi pencatat wajib tersedia dengan username yang sama.")
        OutlinedButton(
            enabled = manager && !busy,
            onClick = { restoreSourcePicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (restoreSource == null) "Pilih workbook sumber" else "Workbook sumber dipilih") }
        if (restoreSource != null) Text("Sumber: ${restoreSource?.lastPathSegment}")
        OutlinedButton(
            enabled = manager && !busy,
            onClick = { preRestorePicker.launch("LuckyPet_POS_PreRestore_Backup.xlsx") },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (preRestoreDestination == null) "Pilih lokasi backup sebelum restore" else "Backup sebelum restore dipilih") }
        if (preRestoreDestination != null) Text("Salinan kondisi database saat ini akan disimpan sebelum pemulihan.")
        OutlinedTextField(
            value = restorePassword,
            onValueChange = { restorePassword = it },
            label = { Text("Kata sandi Admin/Creator untuk autentikasi ulang") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            enabled = manager && !busy && restoreSource != null && preRestoreDestination != null && restorePassword.isNotBlank(),
            onClick = { confirmRestore = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Pulihkan database dari workbook") }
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
    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmRestore = false },
            title = { Text("Konfirmasi pemulihan data") },
            text = { Text("Data bisnis lokal akan diganti dengan isi workbook. Backup kondisi saat ini dibuat lebih dahulu; audit lama dipertahankan dan riwayat dari workbook digabung tanpa menggandakan event identik. Akun dan kata sandi perangkat tidak diganti. Lanjutkan?") },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        val source = restoreSource
                        val preRestore = preRestoreDestination
                        if (source != null && preRestore != null) {
                            confirmRestore = false
                            scope.launch {
                                busy = true
                                try {
                                    val restoredRows = restorer.restore(
                                        actor, source, preRestore, restorePassword.toCharArray(),
                                        System.currentTimeMillis()
                                    )
                                    restoreSource = null
                                    runCatching {
                                        context.contentResolver.releasePersistableUriPermission(
                                            source,
                                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        )
                                    }
                                    var backupQueued = true
                                    try {
                                        repository.enqueueAfterMutation("RESTORE", restoredRows.toLong())
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        backupQueued = false
                                    }
                                    message = if (backupQueued) {
                                        "Restore selesai. $restoredRows baris data dipulihkan."
                                    } else {
                                        "Restore selesai, tetapi antrean backup setelah restore belum tersimpan."
                                    }
                                    restorePassword = ""
                                    onRestoreCompleted()
                                } catch (cancelled: CancellationException) {
                                    restorePassword = ""
                                    throw cancelled
                                } catch (error: Exception) {
                                    message = error.message ?: "Restore gagal; transaksi pemulihan dibatalkan."
                                    restorePassword = ""
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    }
                ) { Text("Pulihkan") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { confirmRestore = false }) { Text("Batal") }
            }
        )
    }
    }
}
