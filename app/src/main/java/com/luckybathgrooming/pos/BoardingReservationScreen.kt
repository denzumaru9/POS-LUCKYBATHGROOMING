package com.luckybathgrooming.pos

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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.luckybathgrooming.pos.data.local.BoardingReservationEntity
import com.luckybathgrooming.pos.data.repository.BoardingClass
import com.luckybathgrooming.pos.data.repository.BoardingReservationRepository
import com.luckybathgrooming.pos.data.repository.BoardingRoomRepository
import com.luckybathgrooming.pos.data.repository.CustomerCatRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

@Composable
fun BoardingReservationScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    customerRepository: CustomerCatRepository,
    roomRepository: BoardingRoomRepository,
    reservationRepository: BoardingReservationRepository,
    onBack: () -> Unit
) {
    val customers by customerRepository.observeCustomers().collectAsState(initial = emptyList())
    val rooms by roomRepository.observeActiveRooms().collectAsState(initial = emptyList())
    val reservations by reservationRepository.observeReservations().collectAsState(initial = emptyList())
    var customerId by remember { mutableStateOf<Long?>(null) }
    val cats by customerRepository.observeCatsForCustomer(customerId ?: -1L).collectAsState(initial = emptyList())
    var catId by remember { mutableStateOf<Long?>(null) }
    var roomId by remember { mutableStateOf<Long?>(null) }
    var boardingClass by remember { mutableStateOf(BoardingClass.NORMAL) }
    var startDate by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var endDate by remember { mutableStateOf(LocalDate.now().plusDays(2).toString()) }
    var customerMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    var roomMenu by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val canCancel = actor.role == StaffRole.ADMIN || actor.role == StaffRole.CREATOR
    val dateFormatter = remember { java.time.format.DateTimeFormatter.ISO_LOCAL_DATE }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Reservasi Penitipan", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onBack) { Text("Kembali") }
        }
        Text("Reservasi menyimpan tarif saat pemesanan. Tanggal selesai bersifat eksklusif; jadwal yang bersinggungan akan ditolak.")
        OutlinedButton(onClick = { customerMenu = true }, modifier = Modifier.fillMaxWidth()) {
            Text(customers.firstOrNull { it.customerId == customerId }?.name ?: "Pilih customer")
        }
        DropdownMenu(expanded = customerMenu, onDismissRequest = { customerMenu = false }) {
            customers.forEach { customer ->
                DropdownMenuItem(text = { Text(customer.name) }, onClick = {
                    customerId = customer.customerId
                    catId = null
                    customerMenu = false
                })
            }
        }
        OutlinedButton(onClick = { catMenu = true }, enabled = customerId != null, modifier = Modifier.fillMaxWidth()) {
            Text(cats.firstOrNull { it.catId == catId }?.name ?: "Pilih kucing")
        }
        DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
            cats.forEach { cat ->
                DropdownMenuItem(text = { Text(cat.name) }, onClick = { catId = cat.catId; catMenu = false })
            }
        }
        OutlinedButton(onClick = { roomMenu = true }, modifier = Modifier.fillMaxWidth()) {
            Text(rooms.firstOrNull { it.roomId == roomId }?.let { "${it.roomCode} • ${it.name} (kapasitas ${it.capacity})" } ?: "Pilih kamar")
        }
        DropdownMenu(expanded = roomMenu, onDismissRequest = { roomMenu = false }) {
            rooms.forEach { room ->
                DropdownMenuItem(text = { Text("${room.roomCode} • ${room.name} • kapasitas ${room.capacity}") },
                    onClick = { roomId = room.roomId; roomMenu = false })
            }
        }
        Text("Kelas penitipan", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row { RadioButton(selected = boardingClass == BoardingClass.NORMAL, onClick = { boardingClass = BoardingClass.NORMAL }); Text("Normal") }
            Row { RadioButton(selected = boardingClass == BoardingClass.VIP, onClick = { boardingClass = BoardingClass.VIP }); Text("VIP") }
        }
        OutlinedTextField(startDate, { startDate = it }, label = { Text("Tanggal mulai (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(endDate, { endDate = it }, label = { Text("Tanggal selesai (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(
            enabled = !busy && customerId != null && catId != null && roomId != null,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    busy = true
                    message = try {
                        val start = LocalDate.parse(startDate.trim(), dateFormatter).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val end = LocalDate.parse(endDate.trim(), dateFormatter).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val id = reservationRepository.create(
                            actor, customerId!!, catId!!, roomId!!, boardingClass, start, end, System.currentTimeMillis()
                        )
                        "Reservasi #$id berhasil disimpan."
                    } catch (_: DateTimeParseException) {
                        "Format tanggal harus YYYY-MM-DD."
                    } catch (error: Exception) {
                        error.message ?: "Reservasi gagal disimpan."
                    }
                    busy = false
                }
            }
        ) { Text(if (busy) "Menyimpan…" else "Simpan reservasi") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)

        Text("Daftar reservasi", style = MaterialTheme.typography.titleLarge)
        if (reservations.isEmpty()) Text("Belum ada reservasi.")
        reservations.forEach { reservation ->
            ReservationCard(
                reservation = reservation,
                customerName = customers.firstOrNull { it.customerId == reservation.customerId }?.name ?: "Customer #${reservation.customerId}",
                catName = customers.firstOrNull { it.customerId == reservation.customerId }?.let { owner ->
                    // Cat name is resolved from the selected owner's live cat list when available.
                    if (owner.customerId == customerId) cats.firstOrNull { it.catId == reservation.catId }?.name else null
                } ?: "Kucing #${reservation.catId}",
                roomName = rooms.firstOrNull { it.roomId == reservation.roomId }?.name ?: "Kamar #${reservation.roomId}",
                canCancel = canCancel && reservation.status == "BOOKED",
                canCheckIn = reservation.status == "BOOKED",
                onCheckIn = {
                    scope.launch {
                        message = try {
                            val stayId = reservationRepository.checkInReservation(actor, reservation.reservationId, System.currentTimeMillis())
                            "Reservasi #${reservation.reservationId} berhasil check-in menjadi stay #$stayId."
                        } catch (error: Exception) { error.message ?: "Check-in dari reservasi gagal." }
                    }
                },
                onCancel = {
                    scope.launch {
                        message = try {
                            reservationRepository.cancel(actor, reservation.reservationId, System.currentTimeMillis())
                            "Reservasi #${reservation.reservationId} dibatalkan."
                        } catch (error: Exception) { error.message ?: "Pembatalan gagal." }
                    }
                }
            )
        }
    }
}

@Composable
private fun ReservationCard(
    reservation: BoardingReservationEntity,
    customerName: String,
    catName: String,
    roomName: String,
    canCancel: Boolean,
    canCheckIn: Boolean,
    onCheckIn: () -> Unit,
    onCancel: () -> Unit
) {
    val formatter = remember { java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy") }
    fun date(value: Long) = java.time.Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("$customerName • $catName", style = MaterialTheme.typography.titleMedium)
            Text("$roomName • ${reservation.boardingClass} • ${reservation.status}")
            Text("${date(reservation.startAtEpochMillis)} sampai ${date(reservation.endAtEpochMillis)}")
            Text("Tarif snapshot: Rp${reservation.dailyRateSnapshotRupiah} / hari")
            if (canCheckIn) TextButton(onClick = onCheckIn) { Text("Check-in dari reservasi") }
            if (canCancel) TextButton(onClick = onCancel) { Text("Batalkan reservasi") }
        }
    }
}
