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
private data class CustomerRecord(val id: Int, val name: String, val phone: String)
private data class CatRecord(val id: Int, val customerId: Int, val name: String, val notes: String)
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
    val customers = remember { mutableStateListOf<CustomerRecord>() }
    val cats = remember { mutableStateListOf<CatRecord>() }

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
                1 -> TransactionScreen(Modifier.padding(padding), customers, cats)
                2 -> CustomerScreen(Modifier.padding(padding), customers, cats)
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
private fun TransactionScreen(modifier: Modifier = Modifier, customers: List<CustomerRecord>, cats: List<CatRecord>) {
    val lines = remember { mutableStateListOf<DraftLine>() }
    var selectedCustomerId by remember { mutableIntStateOf(-1) }
    var selectedCatId by remember { mutableIntStateOf(-1) }
    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
    val availableCats = cats.filter { it.customerId == selectedCustomerId }
    val selectedCat = availableCats.firstOrNull { it.id == selectedCatId }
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
            if (customers.isEmpty()) {
                Text("Belum ada customer. Tambahkan melalui menu Data terlebih dahulu.", color = Muted, fontSize = 13.sp)
            } else {
                Text("Pilih customer *", color = Muted, fontSize = 12.sp)
                customers.forEach { record ->
                    FilterChip(
                        selected = selectedCustomerId == record.id,
                        onClick = {
                            selectedCustomerId = record.id
                            selectedCatId = -1
                            validationMessage = ""
                        },
                        label = { Text(record.name) }
                    )
                }
                if (selectedCustomer != null) {
                    Text("Pilih kucing (opsional untuk item umum)", color = Muted, fontSize = 12.sp)
                    if (availableCats.isEmpty()) {
                        Text("Customer ini belum memiliki data kucing.", color = Muted, fontSize = 12.sp)
                    } else {
                        availableCats.forEach { record ->
                            FilterChip(
                                selected = selectedCatId == record.id,
                                onClick = { selectedCatId = record.id },
                                label = { Text(record.name) }
                            )
                        }
                    }
                    Text("Terpilih: ${selectedCustomer.name}" + (selectedCat?.let { " • ${it.name}" } ?: ""), color = Green, fontSize = 12.sp)
                }
            }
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
                    selectedCustomer == null -> "Pilih customer terdaftar terlebih dahulu."
                    lines.any { it.category == "Grooming" || it.category == "Penitipan" } && selectedCat == null -> "Pilih kucing untuk item Grooming atau Penitipan."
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
private fun CustomerScreen(modifier: Modifier = Modifier, customers: MutableList<CustomerRecord>, cats: MutableList<CatRecord>) {
    var selectedCustomerId by remember { mutableIntStateOf(-1) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var catName by remember { mutableStateOf("") }
    var catNotes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
    val selectedCats = cats.filter { it.customerId == selectedCustomerId }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Customer & kucing", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Satu customer dapat memiliki beberapa kucing.", color = Muted, fontSize = 13.sp)
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1EC)), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Green)
                Spacer(Modifier.width(8.dp))
                Text("Data ini masih sementara di memori perangkat dan akan hilang saat aplikasi dimulai ulang.", color = Ink, fontSize = 12.sp)
            }
        }
        FormSection("Daftar customer") {
            if (customers.isEmpty()) {
                Text("Belum ada customer. Tambahkan melalui formulir di bawah.", color = Muted, fontSize = 13.sp)
            } else {
                customers.forEach { customer ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(customer.name, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(customer.phone.ifBlank { "Nomor telepon belum diisi" }, color = Muted, fontSize = 12.sp)
                        }
                        FilterChip(
                            selected = selectedCustomerId == customer.id,
                            onClick = { selectedCustomerId = customer.id; message = "" },
                            label = { Text(if (selectedCustomerId == customer.id) "Dipilih" else "Pilih") }
                        )
                    }
                    if (customer.id != customers.last().id) HorizontalDivider(color = Color(0xFFE9EDEA))
                }
            }
        }
        FormSection("Tambah customer") {
            OutlinedTextField(customerName, { customerName = it; message = "" }, label = { Text("Nama customer *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(customerPhone, { customerPhone = it }, label = { Text("Nomor telepon (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                onClick = {
                    if (customerName.isBlank()) {
                        message = "Nama customer wajib diisi."
                    } else {
                        val nextId = (customers.maxOfOrNull { it.id } ?: 0) + 1
                        customers.add(CustomerRecord(nextId, customerName.trim(), customerPhone.trim()))
                        selectedCustomerId = nextId
                        customerName = ""
                        customerPhone = ""
                        message = "Customer ditambahkan ke data sementara."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) { Icon(Icons.Default.PersonAdd, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Simpan customer sementara") }
        }
        FormSection("Kucing milik customer") {
            if (selectedCustomer == null) {
                Text("Pilih atau tambahkan customer terlebih dahulu.", color = Muted, fontSize = 13.sp)
            } else {
                Text("Customer: ${selectedCustomer.name}", color = Green, fontWeight = FontWeight.SemiBold)
                if (selectedCats.isEmpty()) {
                    Text("Belum ada kucing terdaftar untuk customer ini.", color = Muted, fontSize = 13.sp)
                } else {
                    selectedCats.forEach { cat ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Pets, contentDescription = null, tint = Green)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(cat.name, color = Ink, fontWeight = FontWeight.SemiBold)
                                if (cat.notes.isNotBlank()) Text(cat.notes, color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(catName, { catName = it; message = "" }, label = { Text("Nama kucing *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(catNotes, { catNotes = it }, label = { Text("Catatan (opsional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        if (catName.isBlank()) {
                            message = "Nama kucing wajib diisi."
                        } else {
                            val nextId = (cats.maxOfOrNull { it.id } ?: 0) + 1
                            cats.add(CatRecord(nextId, selectedCustomer.id, catName.trim(), catNotes.trim()))
                            catName = ""
                            catNotes = ""
                            message = "Kucing ditautkan ke customer terpilih."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Tambah kucing") }
            }
        }
        if (message.isNotBlank()) Text(message, color = if (message.contains("wajib")) Color(0xFFB34F48) else Green, fontSize = 12.sp)
        Text("Catatan: relasi customer_id sudah disimulasikan pada state UI; penyimpanan Room dan validasi domain belum dibuat.", color = Muted, fontSize = 11.sp)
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
