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
import com.luckybathgrooming.pos.data.local.ServiceCatalogEntity
import com.luckybathgrooming.pos.data.local.ServiceCatalogCategory
import com.luckybathgrooming.pos.data.local.ServiceCatalogDao
import com.luckybathgrooming.pos.data.repository.ServiceCatalogRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.AuthRepository
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val CatalogRupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

@Composable
fun ServiceCatalogScreen(modifier: Modifier = Modifier, dao: ServiceCatalogDao, actor: AuthenticatedUser, authRepository: AuthRepository, onBack: () -> Unit) {
    val items by dao.observeAll().collectAsState(initial = emptyList())
    val repository = remember(dao, authRepository) { ServiceCatalogRepository(dao, authRepository::isCurrentSession) }
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<ServiceCatalogEntity?>(null) }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Grooming") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var unit by remember { mutableStateOf("ekor") }
    var price by remember { mutableStateOf("") }
    var hppEligible by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun resetForm() {
        selected = null; code = ""; name = ""; category = "Grooming"; unit = "ekor"; price = ""; hppEligible = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Master layanan & item", fontSize = 21.sp, color = Color(0xFF12345A))
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali") }
        }
        Text("Katalog lokal. Perubahan harga hanya berlaku untuk transaksi baru; transaksi lama memakai snapshot.", color = Color(0xFF60758D), fontSize = 12.sp)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (selected == null) "Tambah item katalog" else "Edit item: ${selected?.itemCode}", color = Color(0xFF12345A))
                OutlinedTextField(code, { code = it; message = "" }, label = { Text("Kode item *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(name, { name = it; message = "" }, label = { Text("Nama layanan/item *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Box {
                    OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Kategori: $category")
                    }
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        ServiceCatalogCategory.options.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { category = option; if (option != "Grooming") hppEligible = false; categoryExpanded = false; message = "" }
                            )
                        }
                    }
                }
                OutlinedTextField(unit, { unit = it; message = "" }, label = { Text("Satuan *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(price, { price = it.filter(Char::isDigit); message = "" }, label = { Text("Harga (Rp, boleh 0) *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (category == "Grooming") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Termasuk HPP Grooming", color = Color(0xFF12345A), fontSize = 13.sp)
                            Text("Aktifkan hanya untuk layanan grooming inti; add-on tetap tidak dihitung.", color = Color(0xFF60758D), fontSize = 11.sp)
                        }
                        Switch(checked = hppEligible, onCheckedChange = { hppEligible = it })
                    }
                } else {
                    Text("Item Penitipan/Lainnya otomatis tidak termasuk HPP Grooming.", color = Color(0xFF60758D), fontSize = 11.sp)
                }
                Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    val parsed = price.toLongOrNull()
                    if (parsed == null) message = "Masukkan harga Rupiah berupa angka, termasuk 0 jika gratis."
                    else scope.launch {
                        busy = true
                        try {
                            if (selected == null) {
                                repository.add(actor, code, name, category, unit, parsed, System.currentTimeMillis(), hppEligible)
                                message = "Item katalog berhasil ditambahkan."
                            } else {
                                repository.update(actor, selected!!.copy(itemCode = code, name = name, category = category, unit = unit, priceRupiah = parsed, hppEligible = hppEligible), System.currentTimeMillis())
                                message = "Item katalog berhasil diperbarui."
                            }
                            resetForm()
                        } catch (error: Exception) {
                            message = error.message ?: "Penyimpanan katalog gagal."
                        } finally { busy = false }
                    }
                }) { Text(if (selected == null) "Simpan item" else "Simpan perubahan") }
                if (selected != null) OutlinedButton(onClick = { resetForm() }, modifier = Modifier.fillMaxWidth()) { Text("Batal edit") }
                if (message.isNotBlank()) Text(message, color = if (message.contains("gagal") || message.contains("wajib") || message.contains("digunakan") || message.contains("Masukkan")) Color(0xFFB34F48) else Color(0xFF0757B7), fontSize = 12.sp)
            }
        }
        Text("Daftar katalog (${items.size})", color = Color(0xFF12345A))
        if (items.isEmpty()) Text("Belum ada item. Tambahkan lewat formulir di atas.", color = Color(0xFF60758D))
        items.forEach { item ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.name, color = Color(0xFF12345A))
                    Text("${item.itemCode} • ${item.category} • ${item.unit} • ${CatalogRupiah.format(item.priceRupiah)}", color = Color(0xFF60758D), fontSize = 11.sp)
                    Text(if (item.hppEligible) "HPP Grooming: ya (eligible)" else "HPP Grooming: tidak", color = Color(0xFF60758D), fontSize = 11.sp)
                    Text(if (item.active) "Aktif" else "Nonaktif", color = if (item.active) Color(0xFF0757B7) else Color.Gray, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            selected = item; code = item.itemCode; name = item.name; category = item.category; unit = item.unit; price = item.priceRupiah.toString(); hppEligible = item.hppEligible; message = ""
                        }) { Text("Edit") }
                        TextButton(enabled = !busy, onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    repository.setActive(actor, item.itemId, !item.active, System.currentTimeMillis())
                                    message = if (item.active) "Item dinonaktifkan; riwayat katalog dipertahankan." else "Item diaktifkan kembali."
                                } catch (error: Exception) { message = error.message ?: "Status item gagal diubah." }
                                finally { busy = false }
                            }
                        }) { Text(if (item.active) "Nonaktifkan" else "Aktifkan") }
                    }
                }
            }
        }
    }
}
