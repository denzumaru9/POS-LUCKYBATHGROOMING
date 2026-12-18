package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.luckybathgrooming.pos.data.local.BoardingStayEntity
import com.luckybathgrooming.pos.data.repository.BoardingClass
import com.luckybathgrooming.pos.data.repository.BoardingStayRepository
import com.luckybathgrooming.pos.data.repository.BoardingRoomRepository
import com.luckybathgrooming.pos.data.repository.TransactionRepository
import com.luckybathgrooming.pos.data.repository.CustomerCatRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardingStayScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    customerRepository: CustomerCatRepository,
    boardingRepository: BoardingStayRepository,
    transactionRepository: TransactionRepository,
    roomRepository: BoardingRoomRepository,
    onBack: () -> Unit
) {
    val customers by customerRepository.observeCustomers().collectAsState(initial = emptyList())
    val stays by boardingRepository.observeStays().collectAsState(initial = emptyList())
    val transactions by transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val rooms by roomRepository.observeRooms().collectAsState(initial = emptyList())
    val activeRooms = rooms.filter { it.active }
    val selectedBills = remember { mutableStateMapOf<Long, Long>() }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    val selectedCustomer = customers.firstOrNull { it.customerId == selectedCustomerId }
    val cats by customerRepository.observeCatsForCustomer(selectedCustomerId ?: -1L).collectAsState(initial = emptyList())
    var selectedCatId by remember { mutableStateOf<Long?>(null) }
    var selectedClass by remember { mutableStateOf(BoardingClass.NORMAL) }
    var customerMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    var roomMenu by remember { mutableStateOf(false) }
    var selectedRoomId by remember { mutableStateOf<Long?>(null) }
    val selectedRoom = activeRooms.firstOrNull { it.roomId == selectedRoomId }
    val selectedRoomAvailable = selectedRoom != null && stays.count { it.status == "ACTIVE" && it.roomId == selectedRoom.roomId } < selectedRoom.capacity
    var roomCode by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var roomCapacity by remember { mutableStateOf("1") }
    var editingRoomId by remember { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf("") }
    var busyStayId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Penitipan / Boarding", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onBack) { Text("Kembali") }
        }
        Text("Check-in menyimpan tarif snapshot; checkout otomatis membuat bill POS status belum dibayar.")
        if (actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            Text("Master kamar penitipan", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(roomCode, { roomCode = it }, label = { Text("Kode kamar *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(roomName, { roomName = it }, label = { Text("Nama kamar *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(roomCapacity, { roomCapacity = it.filter(Char::isDigit).take(3) }, label = { Text("Kapasitas kucing *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    scope.launch {
                        message = try {
                            roomRepository.saveRoom(actor, editingRoomId ?: 0L, roomCode, roomName, roomCapacity.toIntOrNull() ?: 0, System.currentTimeMillis())
                            roomCode = ""; roomName = ""; roomCapacity = "1"; editingRoomId = null
                            "Master kamar berhasil disimpan."
                        } catch (error: Exception) { error.message ?: "Simpan kamar gagal." }
                    }
                }, enabled = roomCode.isNotBlank() && roomName.isNotBlank()) { Text(if (editingRoomId == null) "Tambah kamar" else "Simpan perubahan") }
                if (editingRoomId != null) OutlinedButton(onClick = {
                    editingRoomId = null; roomCode = ""; roomName = ""; roomCapacity = "1"
                }) { Text("Batal edit") }
            }
            rooms.forEach { room ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${room.roomCode} • ${room.name} • kapasitas ${room.capacity}")
                        Text(if (room.active) "Aktif" else "Nonaktif", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingRoomId = room.roomId; roomCode = room.roomCode; roomName = room.name; roomCapacity = room.capacity.toString()
                            }) { Text("Ubah") }
                            if (room.active) TextButton(onClick = {
                                scope.launch {
                                    message = try { roomRepository.deactivateRoom(actor, room.roomId, System.currentTimeMillis()); "Kamar ${room.roomCode} dinonaktifkan." }
                                    catch (error: Exception) { error.message ?: "Nonaktifkan kamar gagal." }
                                }
                            }) { Text("Nonaktifkan") }
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = { customerMenu = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selectedCustomer?.name ?: "Pilih customer")
        }
        DropdownMenu(expanded = customerMenu, onDismissRequest = { customerMenu = false }) {
            customers.forEach { customer ->
                DropdownMenuItem(text = { Text(customer.name) }, onClick = {
                    selectedCustomerId = customer.customerId
                    selectedCatId = null
                    customerMenu = false
                })
            }
        }
        OutlinedButton(onClick = { catMenu = true }, modifier = Modifier.fillMaxWidth(), enabled = selectedCustomer != null) {
            Text(cats.firstOrNull { it.catId == selectedCatId }?.name ?: "Pilih kucing")
        }
        DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
            cats.forEach { cat ->
                DropdownMenuItem(text = { Text(cat.name) }, onClick = {
                    selectedCatId = cat.catId
                    catMenu = false
                })
            }
        }
        if (activeRooms.isNotEmpty()) {
            OutlinedButton(onClick = { roomMenu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(activeRooms.firstOrNull { it.roomId == selectedRoomId }?.let { "Kamar: ${it.roomCode} • ${it.name}" } ?: "Pilih kamar penitipan *")
            }
            DropdownMenu(expanded = roomMenu, onDismissRequest = { roomMenu = false }) {
                activeRooms.forEach { room ->
                    val occupied = stays.count { it.status == "ACTIVE" && it.roomId == room.roomId }
                    DropdownMenuItem(
                        text = { Text("${room.roomCode} • ${room.name} • ${occupied}/${room.capacity}") },
                        enabled = occupied < room.capacity,
                        onClick = { selectedRoomId = room.roomId; roomMenu = false }
                    )
                }
            }
        } else {
            Text("Belum ada kamar aktif. Admin/Creator perlu menambahkan kamar sebelum check-in.")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row { RadioButton(selected = selectedClass == BoardingClass.NORMAL, onClick = { selectedClass = BoardingClass.NORMAL }); Text("Normal") }
            Row { RadioButton(selected = selectedClass == BoardingClass.VIP, onClick = { selectedClass = BoardingClass.VIP }); Text("VIP") }
        }
        Button(
            enabled = selectedCustomerId != null && selectedCatId != null && selectedRoomAvailable,
            onClick = {
                scope.launch {
                    message = try {
                        val id = boardingRepository.checkIn(actor, selectedCustomerId!!, selectedCatId!!, selectedClass, System.currentTimeMillis(), selectedRoomId)
                        "Check-in berhasil (#$id). Tarif harian tersimpan sebagai snapshot."
                    } catch (error: Exception) {
                        error.message ?: "Check-in gagal."
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Check-in") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Text("Stay aktif", style = MaterialTheme.typography.titleLarge)
        val activeStays = stays.filter { it.status == "ACTIVE" }
        if (activeStays.isEmpty()) Text("Belum ada penitipan aktif.")
        activeStays.forEach { stay ->
            BoardingStayCard(stay, customerRepository, rupiah, dateFormat, rooms.firstOrNull { it.roomId == stay.roomId }?.let { "${it.roomCode} • ${it.name}" }, onCheckout = null)
            val availableBills = transactions.filter {
                it.customerId == stay.customerId && it.status != "PAID"
            }
            val selectedBillId = selectedBills[stay.stayId]
            val selectedBill = availableBills.firstOrNull { it.transactionId == selectedBillId }
            var billMenuExpanded by remember(stay.stayId) { mutableStateOf(false) }
            OutlinedButton(
                onClick = { billMenuExpanded = true },
                enabled = availableBills.isNotEmpty() && busyStayId != stay.stayId,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(selectedBill?.let { "${it.transactionCode} • ${rupiah.format(it.totalAmount)}" } ?: "Pilih bill customer untuk digabung")
            }
            DropdownMenu(expanded = billMenuExpanded, onDismissRequest = { billMenuExpanded = false }) {
                availableBills.forEach { bill ->
                    DropdownMenuItem(
                        text = { Text("${bill.transactionCode} • ${bill.status} • ${rupiah.format(bill.totalAmount)}") },
                        onClick = {
                            selectedBills[stay.stayId] = bill.transactionId
                            billMenuExpanded = false
                        }
                    )
                }
            }
            Button(
                enabled = selectedBill != null && busyStayId != stay.stayId,
                onClick = {
                    scope.launch {
                        busyStayId = stay.stayId
                        message = try {
                            val quote = boardingRepository.checkoutAndAppendToBill(
                                actor, stay.stayId, selectedBill!!.transactionId, System.currentTimeMillis()
                            )
                            "Checkout digabung ke bill ${selectedBill.transactionCode}: ${quote.billableDays} hari, ${rupiah.format(quote.totalAmountRupiah)}."
                        } catch (error: Exception) {
                            error.message ?: "Checkout gagal."
                        }
                        busyStayId = null
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Gabungkan ke bill terpilih & checkout") }
            OutlinedButton(
                enabled = busyStayId != stay.stayId,
                onClick = {
                    scope.launch {
                        busyStayId = stay.stayId
                        message = try {
                            val (quote, billId) = boardingRepository.checkoutAndCreateBill(actor, stay.stayId, System.currentTimeMillis())
                            "Checkout selesai: ${quote.billableDays} hari, ${rupiah.format(quote.totalAmountRupiah)}. Bill #$billId dibuat."
                        } catch (error: Exception) {
                            error.message ?: "Checkout gagal."
                        }
                        busyStayId = null
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Checkout & buat bill baru") }
            if (busyStayId == stay.stayId) Text("Memproses checkout…")
        }
        Text("Riwayat stay", style = MaterialTheme.typography.titleLarge)
        stays.filter { it.status != "ACTIVE" }.forEach { stay ->
            BoardingStayCard(stay, customerRepository, rupiah, dateFormat, rooms.firstOrNull { it.roomId == stay.roomId }?.let { "${it.roomCode} • ${it.name}" }, onCheckout = null)
        }
    }
}

@Composable
private fun BoardingStayCard(
    stay: BoardingStayEntity,
    customerRepository: CustomerCatRepository,
    rupiah: NumberFormat,
    dateFormat: SimpleDateFormat,
    roomLabel: String?,
    onCheckout: (() -> Unit)?
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Stay #${stay.stayId} • ${stay.boardingClass} • ${stay.status}", style = MaterialTheme.typography.titleMedium)
            Text("Customer #${stay.customerId} • Kucing #${stay.catId}")
            Text("Kamar: ${roomLabel ?: "Belum ditetapkan / data lama"}")
            Text("Check-in: ${dateFormat.format(Date(stay.checkInEpochMillis))}")
            Text("Tarif snapshot: ${rupiah.format(stay.dailyRateSnapshotRupiah)} / hari")
            stay.checkOutEpochMillis?.let { Text("Checkout: ${dateFormat.format(Date(it))}") }
            stay.billableDaysSnapshot?.let { Text("Durasi tagih: $it hari") }
            stay.totalAmountSnapshotRupiah?.let { Text("Total snapshot: ${rupiah.format(it)}") }
            stay.transactionId?.let { Text("Bill POS: #$it") }
            if (onCheckout != null) Button(onClick = onCheckout, modifier = Modifier.fillMaxWidth()) { Text("Checkout & buat bill") }
        }
    }
}
