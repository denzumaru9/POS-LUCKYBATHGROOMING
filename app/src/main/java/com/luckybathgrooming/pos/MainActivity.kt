package com.luckybathgrooming.pos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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

private val Ink = Color(0xFF24312D)
private val Green = Color(0xFF527A68)
private val CanvasColor = Color(0xFFF5F7F4)
private val Muted = Color(0xFF77827C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PosApp() }
    }
}

private data class MainTab(val label: String, val icon: ImageVector)
private data class Module(val title: String, val subtitle: String, val icon: ImageVector)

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
                1 -> PlaceholderScreen("Transaksi", "Buat satu bill gabungan untuk grooming, penitipan, dan item lainnya.")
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

        Card(
            colors = CardDefaults.cardColors(containerColor = Green),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STATUS APLIKASI", color = Color.White.copy(alpha = .8f), fontSize = 11.sp, letterSpacing = 1.2.sp)
                Text("Mode offline", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Data operasional akan disimpan di perangkat.", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
            }
        }

        Text("Menu utama", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().height(330.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(modules) { module -> ModuleCard(module) }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).background(Color(0xFFE8F0EB), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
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
private fun ModuleCard(module: Module) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                Modifier.size(38.dp).background(Color(0xFFE8F0EB), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(module.icon, contentDescription = null, tint = Green)
            }
            Text(module.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(module.subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = CircleShape, color = Color(0xFFE8F0EB)) {
            Icon(
                Icons.Default.PointOfSale,
                contentDescription = null,
                tint = Green,
                modifier = Modifier.padding(20.dp).size(34.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Text("Kerangka layar — tahap implementasi berikutnya.", color = Green, fontSize = 12.sp)
    }
}
