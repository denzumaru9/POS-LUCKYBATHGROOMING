package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckybathgrooming.pos.data.local.AuditEventDao
import com.luckybathgrooming.pos.security.AuthRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffAccountSummary
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StaffManagementScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    authRepository: AuthRepository,
    auditDao: AuditEventDao,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var staff by remember { mutableStateOf<List<StaffAccountSummary>>(emptyList()) }
    var audit by remember { mutableStateOf(emptyList<com.luckybathgrooming.pos.data.local.AuditEventEntity>()) }
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(StaffRole.KASIR) }
    var roleMenu by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var selectedForStatus by remember { mutableStateOf<StaffAccountSummary?>(null) }
    var selectedForPasswordReset by remember { mutableStateOf<StaffAccountSummary?>(null) }
    var adminCurrentPassword by remember { mutableStateOf("") }
    var targetNewPassword by remember { mutableStateOf("") }

    fun refresh() {
        scope.launch {
            loading = true
            try {
                staff = authRepository.listStaff(actor)
                audit = auditDao.latest(100)
                message = ""
            } catch (error: Exception) {
                message = error.message ?: "Data gagal dimuat."
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(actor.userId) { refresh() }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = null)
                Text(" Kembali")
            }
            IconButton(onClick = { refresh() }, enabled = !loading) {
                Icon(Icons.Default.Refresh, contentDescription = "Muat ulang")
            }
        }
        Text("Pengelolaan staf", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Buat akun Kasir/Karyawan, aktifkan atau nonaktifkan akses, dan tinjau jejak aktivitas.", fontSize = 13.sp)
        Card(colors = CardDefaults.cardColors()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tambah akun staf", fontWeight = FontWeight.Bold)
                OutlinedTextField(name, { name = it }, label = { Text("Nama lengkap") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(password, { password = it }, label = { Text("Kata sandi (min. 10 karakter)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
                Column {
                    OutlinedButton(onClick = { roleMenu = true }) { Text("Role: ${role.name}") }
                    DropdownMenu(expanded = roleMenu, onDismissRequest = { roleMenu = false }) {
                        listOf(StaffRole.KASIR, StaffRole.KARYAWAN).forEach { option ->
                            DropdownMenuItem(text = { Text(option.name) }, onClick = { role = option; roleMenu = false })
                        }
                    }
                }
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                authRepository.createStaff(actor, name, username, password.toCharArray(), role, System.currentTimeMillis())
                                name = ""; username = ""; password = ""
                                message = "Akun staf berhasil dibuat."
                                refresh()
                            } catch (error: Exception) {
                                message = error.message ?: "Akun gagal dibuat."
                            } finally {
                                // Do not keep a failed or successful account password in screen state.
                                password = ""
                            }
                        }
                    },
                    enabled = !loading && name.isNotBlank() && username.isNotBlank() && password.length >= 10,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Simpan akun staf") }
            }
        }
        if (message.isNotBlank()) Text(message, fontSize = 12.sp)
        Text("Daftar akun", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (staff.isEmpty()) Text("Belum ada akun staf tambahan.")
        staff.forEach { user ->
            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(user.displayName, fontWeight = FontWeight.SemiBold)
                    Text("@${user.username} • ${user.role.name} • ${if (user.active) "Aktif" else "Nonaktif"}", fontSize = 12.sp)
                    if (user.role == StaffRole.KASIR || user.role == StaffRole.KARYAWAN) {
                        OutlinedButton(onClick = { selectedForStatus = user }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (user.active) "Nonaktifkan akun" else "Aktifkan akun")
                        }
                    }
                    if (actor.role == StaffRole.CREATOR || user.role != StaffRole.CREATOR) {
                        OutlinedButton(
                            onClick = { selectedForPasswordReset = user; adminCurrentPassword = ""; targetNewPassword = "" },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Ganti / reset kata sandi") }
                    }
                }
            }
        }
        Text("Riwayat audit (100 terbaru)", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (audit.isEmpty()) Text("Belum ada aktivitas tercatat.")
        audit.forEach { event ->
            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(event.eventType, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale("id", "ID")).format(Date(event.occurredAtEpochMillis)), fontSize = 11.sp)
                    if (event.details.isNotBlank()) Text(event.details, fontSize = 12.sp)
                    Text("Pelaku: ${event.actorUserId ?: "sistem"} • Subjek: ${event.subjectUserId ?: "-"}", fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    selectedForStatus?.let { target ->
        AlertDialog(
            onDismissRequest = { selectedForStatus = null },
            title = { Text(if (target.active) "Nonaktifkan akun?" else "Aktifkan akun?") },
            text = { Text("Akun ${target.displayName} (${target.username}) akan ${if (target.active) "tidak dapat login" else "dapat login kembali"}.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            authRepository.setUserActive(actor, target.userId, !target.active, System.currentTimeMillis())
                            selectedForStatus = null
                            refresh()
                        } catch (error: Exception) {
                            message = error.message ?: "Status akun gagal diubah."
                            selectedForStatus = null
                        }
                    }
                }) { Text("Konfirmasi") }
            },
            dismissButton = { TextButton(onClick = { selectedForStatus = null }) { Text("Batal") } }
        )
    }

    selectedForPasswordReset?.let { target ->
        AlertDialog(
            onDismissRequest = {
                selectedForPasswordReset = null
                adminCurrentPassword = ""
                targetNewPassword = ""
            },
            title = { Text("Ganti kata sandi akun") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Target: ${target.displayName} (@${target.username})")
                    Text("Masukkan kata sandi akun pengelola saat ini untuk verifikasi ulang, lalu kata sandi baru target.")
                    OutlinedTextField(
                        value = adminCurrentPassword,
                        onValueChange = { adminCurrentPassword = it },
                        label = { Text("Kata sandi Anda saat ini") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetNewPassword,
                        onValueChange = { targetNewPassword = it },
                        label = { Text("Kata sandi baru target (min. 10)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Kata sandi baru harus berisi huruf dan angka. Perubahan dicatat dalam audit.")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = adminCurrentPassword.isNotBlank() && targetNewPassword.length >= 10,
                    onClick = {
                        scope.launch {
                            try {
                                authRepository.changePassword(
                                    actor,
                                    target.userId,
                                    adminCurrentPassword.toCharArray(),
                                    targetNewPassword.toCharArray(),
                                    System.currentTimeMillis()
                                )
                                message = "Kata sandi akun ${target.username} berhasil diperbarui."
                                selectedForPasswordReset = null
                                adminCurrentPassword = ""
                                targetNewPassword = ""
                                refresh()
                            } catch (error: Exception) {
                                message = error.message ?: "Perubahan kata sandi gagal."
                                adminCurrentPassword = ""
                            }
                        }
                    }
                ) { Text("Simpan kata sandi baru") }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedForPasswordReset = null
                    adminCurrentPassword = ""
                    targetNewPassword = ""
                }) { Text("Batal") }
            }
        )
    }
}
