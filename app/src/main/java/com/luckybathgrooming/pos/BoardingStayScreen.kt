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
import com.luckybathgrooming.pos.data.repository.TransactionRepository
import com.luckybathgrooming.pos.data.repository.CustomerCatRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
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
    onBack: () -> Unit
) {
    val customers by customerRepository.observeCustomers().collectAsState(initial = emptyList())
    val stays by boardingRepository.observeStays().collectAsState(initial = emptyList())
    val transactions by transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val selectedBills = remember { mutableStateMapOf<Long, Long>() }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    val selectedCustomer = customers.firstOrNull { it.customerId == selectedCustomerId }
    val cats by customerRepository.observeCatsForCustomer(selectedCustomerId ?: -1L).collectAsState(initial = emptyList())
    var selectedCatId by remember { mutableStateOf<Long?>(null) }
    var selectedClass by remember { mutableStateOf(BoardingClass.NORMAL) }
    var customerMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row { RadioButton(selected = selectedClass == BoardingClass.NORMAL, onClick = { selectedClass = BoardingClass.NORMAL }); Text("Normal") }
            Row { RadioButton(selected = selectedClass == BoardingClass.VIP, onClick = { selectedClass = BoardingClass.VIP }); Text("VIP") }
        }
        Button(
            enabled = selectedCustomerId != null && selectedCatId != null,
            onClick = {
                scope.launch {
                    message = try {
                        val id = boardingRepository.checkIn(actor, selectedCustomerId!!, selectedCatId!!, selectedClass, System.currentTimeMillis())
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
            BoardingStayCard(stay, customerRepository, rupiah, dateFormat, onCheckout = null)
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
            BoardingStayCard(stay, customerRepository, rupiah, dateFormat, onCheckout = null)
        }
    }
}

@Composable
private fun BoardingStayCard(
    stay: BoardingStayEntity,
    customerRepository: CustomerCatRepository,
    rupiah: NumberFormat,
    dateFormat: SimpleDateFormat,
    onCheckout: (() -> Unit)?
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Stay #${stay.stayId} • ${stay.boardingClass} • ${stay.status}", style = MaterialTheme.typography.titleMedium)
            Text("Customer #${stay.customerId} • Kucing #${stay.catId}")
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
