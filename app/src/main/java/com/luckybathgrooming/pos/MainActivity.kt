package com.luckybathgrooming.pos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

private val Ink = Color(0xFF24312D)
private val Green = Color(0xFF527A68)
private val CanvasColor = Color(0xFFF5F7F4)
private val Muted = Color(0xFF77827C)
private val Rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PosApp() }
    }
}

private data class MainTab(val label: String, val icon: ImageVector)
private data class Module(val title: String, val subtitle: String, val icon: ImageVector)
private data class DraftLine(val category: String, val name: String, val qty: Int, val unitPrice: Long) {
    val total: Long get() = qty * unitPrice
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosApp() {
    val tabs = listOf(
        MainTab("Beranda", Icons.Default.Home),
        MainTab("Transaksi", Icons.Default.PointOfSale),
        MainTab("Data", Icons.Default.People),
        MainTab("Lainnya", Icons.Default.MoreHoriz)
    )
    var selectedTab by remember { mutableIntStateOf(0) }

    MaterialTheme {
        Scaffold(
            containerColor = CanvasColor,
            topBar = {
                TopAppBar(title = {
                    Column {
                        Text("Luckybathgrooming", fontWeight = FontWeight.Bold, color = Ink)
                        Text("POINT OF SALE", fontSize = 10.sp, letterSpacing = 1.5.sp, color = Muted)
                    }
                })
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> DashboardScreen(Modifier.padding(padding))
                1 -> TransactionScreen(Modifier.padding(padding))
                2 -> PlaceholderScreen("Data", "Kelola customer, kucing, produk, dan persediaan.")
                else -> PlaceholderScreen("Menu lainnya", "Kalender, upah, pengeluaran, laporan, dan pengaturan Admin.")
            }
        }
    }
}

@Composable
private fun DashboardScreen(modifier: Modifier = Modifier) {
    val modules = listOf(
        Module("Transaksi baru", "Grooming, penitipan, item lain", Icons.Default.PointOfSale),
        Module("Customer & kucing", "Profil dan riwayat layanan", Icons.Default.Pets),
        Module("Kalender penitipan", "Check-in, checkout, kamar", Icons.Default.CalendarMonth),
        Module("Produk & stok", "Barang masuk dan penjualan", Icons.Default.Inventory2),
        Module("Upah & absensi", "Upah harian dan penjemputan", Icons.Default.Payments),
        Module("Laporan", "Keuangan dan rekap operasional", Icons.Default.Assessment),
        Module("Pengaturan", "Tarif, HPP, pengguna", Icons.Default.Settings)
    )

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Selamat datang", color = Muted, fontSize = 14.sp)
            Text("Ringkasan operasional", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Tampilan awal — database belum dihubungkan.", color = Muted, fontSize = 12.sp)
        }
        Card(colors = CardDefaults.cardColors(containerColor = Green), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STATUS APLIKASI", color = Color.White.copy(alpha = .8f), fontSize = 11.sp, letterSpacing = 1.2.sp)
                Text("Mode offline", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Data operasional akan disimpan di perangkat.", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
            }
        }
        Text("Menu utama", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            modules.chunked(2).forEach { rowModules ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowModules.forEach { module ->
                        ModuleCard(module, Modifier.weight(1f))
                    }
                    if (rowModules.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(Color(0xFFE8F0EB), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Assessment, contentDescription = null, tint = Green)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Pembukuan terstruktur", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("Pendapatan, HPP, pengeluaran, dan saldo dipisahkan.", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(module: Module, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(38.dp).background(Color(0xFFE8F0EB), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(module.icon, contentDescription = null, tint = Green)
            }
            Text(module.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(module.subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun TransactionScreen(modifier: Modifier = Modifier) {
    val lines = remember { mutableStateListOf<DraftLine>() }
    var customer by remember { mutableStateOf("") }
    var catName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Grooming") }
    var itemName by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unitPrice by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Tunai") }
    var paymentAmount by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf("") }
    val subtotal = lines.sumOf { it.total }
    val paid = paymentAmount.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val remaining = (subtotal - paid).coerceAtLeast(0L)
    val excess = (paid - subtotal).coerceAtLeast(0L)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Transaksi baru", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Satu bill dapat berisi beberapa jenis layanan dan barang.", color = Muted, fontSize = 13.sp)
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1EC)), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Green)
                Spacer(Modifier.width(8.dp))
                Text("Mode rancangan: data hanya tersimpan sementara di layar, belum masuk database.", color = Ink, fontSize = 12.sp)
            }
        }
        FormSection("1. Customer dan kucing") {
            OutlinedTextField(value = customer, onValueChange = { customer = it; validationMessage = "" }, label = { Text("Nama customer *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Nama kucing (opsional untuk item umum)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        FormSection("2. Tambahkan item ke bill") {
            Text("Kategori", color = Muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Grooming", "Penitipan", "Produk", "Lainnya").forEach { option ->
                    FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option, fontSize = 11.sp) })
                }
            }
            OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("Nama layanan / barang *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = quantity, onValueChange = { quantity = it.filter(Char::isDigit) }, label = { Text("Qty") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = unitPrice, onValueChange = { unitPrice = it.filter(Char::isDigit) }, label = { Text("Harga satuan (Rp)") }, modifier = Modifier.weight(2f), singleLine = true)
            }
            Button(
                onClick = {
                    val qty = quantity.toIntOrNull() ?: 0
                    val price = unitPrice.toLongOrNull() ?: -1L
                    if (itemName.isBlank() || qty < 1 || price < 0L) {
                        validationMessage = "Isi nama item, qty minimal 1, dan harga yang valid."
                    } else {
                        lines.add(DraftLine(category, itemName.trim(), qty, price))
                        itemName = ""
                        quantity = "1"
                        unitPrice = ""
                        validationMessage = "Item ditambahkan ke draft bill."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Tambah item")
            }
        }
        FormSection("3. Rincian bill") {
            if (lines.isEmpty()) {
                Text("Belum ada item. Tambahkan layanan atau barang di atas.", color = Muted, fontSize = 13.sp)
            } else {
                lines.forEachIndexed { index, line ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.name, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text("${line.category} • ${line.qty} × ${Rupiah.format(line.unitPrice)}", color = Muted, fontSize = 11.sp)
                        }
                        Text(Rupiah.format(line.total), color = Ink, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { lines.removeAt(index) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus item", tint = Color(0xFFB34F48))
                        }
                    }
                    if (index != lines.lastIndex) HorizontalDivider(color = Color(0xFFE9EDEA))
                }
            }
            HorizontalDivider(color = Color(0xFFE0E6E1))
            SummaryRow("Subtotal", Rupiah.format(subtotal), true)
        }
        FormSection("4. Pembayaran") {
            Text("Metode pembayaran", color = Muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                    FilterChip(selected = paymentMethod == method, onClick = { paymentMethod = method }, label = { Text(method) })
                }
            }
            OutlinedTextField(
                value = paymentAmount,
                onValueChange = { paymentAmount = it.filter(Char::isDigit) },
                label = { Text("Nominal dibayar / DP (Rp)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            SummaryRow("Sudah dibayar", Rupiah.format(paid), false)
            SummaryRow("Sisa tagihan", Rupiah.format(remaining), true)
            if (excess > 0L) Text("Kelebihan pembayaran: ${Rupiah.format(excess)} — perlu keputusan Admin, tidak otomatis menjadi saldo customer.", color = Color(0xFF9A6426), fontSize = 12.sp)
            if (paid > 0L) Text("Metode draft: $paymentMethod. Pembayaran nyata belum dicatat.", color = Muted, fontSize = 11.sp)
        }
        if (validationMessage.isNotBlank()) {
            Text(validationMessage, color = if (validationMessage.startsWith("Item")) Green else Color(0xFFB34F48), fontSize = 12.sp)
        }
        OutlinedButton(
            onClick = {
                validationMessage = when {
                    customer.isBlank() -> "Nama customer wajib diisi."
                    lines.isEmpty() -> "Bill minimal harus memiliki satu item."
                    paid > subtotal -> "Draft valid, tetapi kelebihan pembayaran memerlukan keputusan Admin."
                    else -> "Draft bill valid untuk ditinjau. Belum disimpan sebagai transaksi."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.FactCheck, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Periksa draft bill")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            content()
        })
    }
}

@Composable
private fun SummaryRow(label: String, value: String, emphasized: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (emphasized) Ink else Muted, fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = Ink, fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = Color(0xFFE8F0EB)) {
            Icon(Icons.Default.PointOfSale, contentDescription = null, tint = Green, modifier = Modifier.padding(20.dp).size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Text("Kerangka layar — tahap implementasi berikutnya.", color = Green, fontSize = 12.sp)
    }
}
