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
import com.luckybathgrooming.pos.data.repository.BoardingRateSettingsRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun BoardingRateSettingsScreen(
    modifier: Modifier = Modifier,
    repository: BoardingRateSettingsRepository,
    actor: AuthenticatedUser,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val rupiah = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }
    var vip by remember { mutableStateOf("0") }
    var normal by remember { mutableStateOf("0") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(repository) {
        val rates = repository.currentRates()
        vip = rates.vipRateRupiahPerDay.toString()
        normal = rates.normalRateRupiahPerDay.toString()
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tarif Penitipan", fontSize = 21.sp, color = Color(0xFF12345A))
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Master tarif per hari", color = Color(0xFF12345A))
                OutlinedTextField(
                    value = vip,
                    onValueChange = { vip = it.filter(Char::isDigit).take(12); message = "" },
                    label = { Text("Tarif VIP (Rp/hari) ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = normal,
                    onValueChange = { normal = it.filter(Char::isDigit).take(12); message = "" },
                    label = { Text("Tarif Normal (Rp/hari)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Nilai 0 berarti belum dikonfigurasi. Tarif ini hanya master lokal; belum diterapkan otomatis ke check-in, durasi, checkout, atau bill. Perubahan tidak mengubah transaksi historis.",
                    color = Color(0xFF60758D), fontSize = 12.sp
                )
                Button(
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val vipValue = vip.toLongOrNull()
                        val normalValue = normal.toLongOrNull()
                        if (vipValue == null || normalValue == null || vipValue < 0L || normalValue < 0L) {
                            message = "Tarif harus berupa nominal Rupiah non-negatif."
                        } else scope.launch {
                            loading = true
                            try {
                                repository.saveRates(actor, vipValue, normalValue, System.currentTimeMillis())
                                message = "Tarif VIP Rp${rupiah.format(vipValue)} dan Normal Rp${rupiah.format(normalValue)} tersimpan secara lokal."
                            } catch (error: Exception) {
                                message = error.message ?: "Pengaturan tarif gagal disimpan."
                            } finally { loading = false }
                        }
                    }
                ) { Text("Simpan tarif") }
                if (message.isNotBlank()) Text(
                    message,
                    color = if (message.contains("gagal") || message.contains("ditolak") || message.contains("harus")) Color(0xFFB34F48) else Color(0xFF0757B7),
                    fontSize = 12.sp
                )
            }
        }
    }
}
