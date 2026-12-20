package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckybathgrooming.pos.data.local.CalendarOccupancyDao
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun BoardingCalendarScreen(
    modifier: Modifier = Modifier,
    dao: CalendarOccupancyDao,
    onBack: () -> Unit
) {
    var monthOffset by remember { mutableIntStateOf(0) }
    val monthRange = remember(monthOffset) {
        val start = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, monthOffset)
        }
        val startMillis = start.timeInMillis
        val end = (start.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        Triple(startMillis, end.timeInMillis, start)
    }
    val stays by remember(monthRange.first, monthRange.second) {
        dao.observeCalendarStays(monthRange.first, monthRange.second)
    }.collectAsState(initial = emptyList())
    val reservations by remember(monthRange.first, monthRange.second) {
        dao.observeCalendarReservations(monthRange.first, monthRange.second)
    }.collectAsState(initial = emptyList())
    val occupancy by dao.observeCurrentRoomOccupancy().collectAsState(initial = emptyList())
    val titleFormat = remember { SimpleDateFormat("MMMM yyyy", Locale("id", "ID")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID")) }
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text("Kalender Penitipan", fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = { monthOffset-- }) { Text("‹ Bulan") }
            Text(titleFormat.format(Date(monthRange.first)), fontWeight = FontWeight.SemiBold)
            OutlinedButton(onClick = { monthOffset++ }) { Text("Bulan ›") }
        }
        Text("Okupansi kamar saat ini", fontWeight = FontWeight.Bold)
        if (occupancy.isEmpty()) Text("Belum ada kamar aktif.")
        occupancy.forEach { room ->
            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Text("${room.roomCode} • ${room.roomName}", fontWeight = FontWeight.SemiBold)
                    Text("${room.occupiedCount} / ${room.capacity} terisi")
                }
            }
        }
        Text("Jadwal reservasi mendatang", fontWeight = FontWeight.Bold)
        if (reservations.isEmpty()) Text("Tidak ada reservasi aktif pada periode ini.")
        reservations.forEach { reservation ->
            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${reservation.catName} • ${reservation.customerName}", fontWeight = FontWeight.SemiBold)
                    Text("${reservation.boardingClass} • Kamar ${reservation.roomCode} • Reservasi")
                    Text("Mulai: ${dateFormat.format(Date(reservation.startAtEpochMillis))}", fontSize = 12.sp)
                    Text("Selesai: ${dateFormat.format(Date(reservation.endAtEpochMillis))}", fontSize = 12.sp)
                    Text("Tarif snapshot: ${rupiah.format(reservation.dailyRateSnapshotRupiah)} / hari", fontSize = 12.sp)
                }
            }
        }
        Text("Jadwal stay pada bulan ini", fontWeight = FontWeight.Bold)
        if (stays.isEmpty()) Text("Tidak ada stay yang beririsan dengan periode ini.")
        stays.forEach { stay ->
            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${stay.catName} • ${stay.customerName}", fontWeight = FontWeight.SemiBold)
                    Text("${stay.boardingClass} • ${stay.roomCode ?: "Belum ditentukan"} • ${stay.status}")
                    Text("Masuk: ${dateFormat.format(Date(stay.checkInEpochMillis))}", fontSize = 12.sp)
                    Text("Keluar: ${stay.checkOutEpochMillis?.let { dateFormat.format(Date(it)) } ?: "Masih menginap"}", fontSize = 12.sp)
                    Text("Tarif snapshot: ${rupiah.format(stay.dailyRateSnapshotRupiah)} / hari", fontSize = 12.sp)
                    stay.totalAmountSnapshotRupiah?.let { Text("Total checkout: ${rupiah.format(it)}", fontSize = 12.sp) }
                }
            }
        }
    }
}
