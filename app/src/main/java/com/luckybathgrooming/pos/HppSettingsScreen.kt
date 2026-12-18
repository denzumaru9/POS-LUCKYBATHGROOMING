package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckybathgrooming.pos.data.local.HppSettingsDao
import com.luckybathgrooming.pos.data.repository.HppSettingsRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.AuthRepository
import kotlinx.coroutines.launch

@Composable
fun HppSettingsScreen(
    modifier: Modifier = Modifier,
    dao: HppSettingsDao,
    actor: AuthenticatedUser,
    authRepository: AuthRepository,
    onBack: () -> Unit
) {
    val repository = remember(dao, authRepository) {
        HppSettingsRepository(dao, authRepository::isCurrentSession)
    }
    val scope = rememberCoroutineScope()
    var rate by remember { mutableStateOf("0") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { rate = repository.currentRatePercent().toString() }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Pengaturan HPP Grooming", fontSize = 21.sp, color = Color(0xFF12345A))
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Persentase HPP", color = Color(0xFF12345A))
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it.filter(Char::isDigit).take(3); message = "" },
                    label = { Text("HPP (%)") },
                    suffix = { Text("%") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Rate ini berlaku untuk transaksi baru. Transaksi lama mempertahankan snapshot rate dan basis. HPP hanya untuk item Grooming inti yang Admin tandai eligible; Penitipan, add-on, dan Lainnya dikecualikan.",
                    color = Color(0xFF60758D), fontSize = 12.sp
                )
                Text(
                    "Basis: harga item Grooming sebelum diskon. Kebijakan pembulatan nominal HPP belum ditetapkan; sistem menyimpan nilai kalkulasi persis (basis × persen) agar tidak mengubah histori dengan pembulatan asumsi.",
                    color = Color(0xFF60758D), fontSize = 12.sp
                )
                Button(
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val parsed = rate.toIntOrNull()
                        if (parsed == null || parsed !in 0..100) {
                            message = "Persentase HPP harus angka 0–100."
                        } else scope.launch {
                            loading = true
                            try {
                                repository.saveRate(actor, parsed, System.currentTimeMillis())
                                message = "Persentase HPP tersimpan. Berlaku untuk transaksi baru."
                            } catch (error: Exception) {
                                message = error.message ?: "Pengaturan HPP gagal disimpan."
                            } finally { loading = false }
                        }
                    }
                ) { Text("Simpan pengaturan HPP") }
                if (message.isNotBlank()) Text(
                    message,
                    color = if (message.contains("gagal") || message.contains("ditolak") || message.contains("harus")) Color(0xFFB34F48) else Color(0xFF0757B7),
                    fontSize = 12.sp
                )
            }
        }
    }
}
