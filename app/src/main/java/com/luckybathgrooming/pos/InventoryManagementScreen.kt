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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckybathgrooming.pos.data.repository.InventoryRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun InventoryManagementScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    inventoryRepository: InventoryRepository,
    onBack: () -> Unit
) {
    val products by inventoryRepository.observeProducts(actor).collectAsState(initial = emptyList())
    val movements by inventoryRepository.observeRecentMovements(actor).collectAsState(initial = emptyList())
    val fundingTransactions by inventoryRepository.observeFundingTransactions(actor).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }
    val manager = actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)

    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("pcs") }
    var unitCost by remember { mutableStateOf("") }
    var salePrice by remember { mutableStateOf("") }
    var selectedProductId by remember { mutableStateOf<Long?>(null) }
    var productMenu by remember { mutableStateOf(false) }
    var adjustmentProductId by remember { mutableStateOf<Long?>(null) }
    var adjustmentProductMenu by remember { mutableStateOf(false) }
    var adjustmentDirection by remember { mutableStateOf("IN") }
    var adjustmentQuantity by remember { mutableStateOf("1") }
    var adjustmentReason by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var sourceType by remember { mutableStateOf("CASH") }
    var paymentMethod by remember { mutableStateOf("TUNAI") }
    var sourceTransactionId by remember { mutableStateOf<Long?>(null) }
    var transactionMenuExpanded by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val selectedProduct = products.firstOrNull { it.productId == selectedProductId }
    val adjustmentProduct = products.firstOrNull { it.productId == adjustmentProductId }
    val selectedSourceTransaction = fundingTransactions.firstOrNull { it.transactionId == sourceTransactionId }

    fun runAction(action: suspend () -> Unit) {
        scope.launch {
            busy = true
            try {
                action()
            } catch (error: Exception) {
                message = error.message ?: "Perubahan stok gagal."
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text("Stok & Persediaan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text("Setiap product ID memiliki satu harga modal tetap. Nama + satuan + modal yang sama memakai ID lama untuk penambahan stok; jika modal berbeda, buat product ID baru. Stok tidak digabung lintas ID.")
        if (!manager) {
            Text("Hanya Admin/Creator yang dapat mengelola master dan penerimaan stok.")
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Buat product lot baru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(name, { name = it }, label = { Text("Nama barang") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(unit, { unit = it }, label = { Text("Satuan (pcs/botol/kg)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(unitCost, { unitCost = it.filter(Char::isDigit) }, label = { Text("Harga modal per satuan (Rp)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(salePrice, { salePrice = it.filter(Char::isDigit) }, label = { Text("Harga jual per satuan (Rp)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        enabled = !busy && name.isNotBlank() && unit.isNotBlank() && (unitCost.toLongOrNull() ?: 0L) > 0L && (salePrice.toLongOrNull() ?: 0L) > 0L,
                        onClick = {
                            runAction {
                                val id = inventoryRepository.createProductLot(
                                    actor, name, unit, unitCost.toLong(), salePrice.toLong(), System.currentTimeMillis()
                                )
                                selectedProductId = id
                                name = ""
                                unitCost = ""
                                salePrice = ""
                                message = "Product lot #$id dibuat. Masukkan stok melalui penerimaan stok."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Buat product ID baru") }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Penerimaan stok / pembelian", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { productMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedProduct?.let { "#${it.productId} • ${it.displayName} • modal ${rupiah.format(it.unitCostRupiah)}" } ?: "Pilih product lot")
                    }
                    DropdownMenu(expanded = productMenu, onDismissRequest = { productMenu = false }) {
                        products.filter { it.active }.forEach { product ->
                            DropdownMenuItem(
                                text = { Text("#${product.productId} • ${product.displayName} • ${product.unitCostRupiah} • stok ${product.stockQuantity}") },
                                onClick = { selectedProductId = product.productId; productMenu = false }
                            )
                        }
                    }
                    OutlinedTextField(quantity, { quantity = it.filter(Char::isDigit) }, label = { Text("Jumlah masuk") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("Sumber dana")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = sourceType == "CASH", onClick = { sourceType = "CASH"; sourceTransactionId = null }, label = { Text("Kas / rekening") })
                        FilterChip(selected = sourceType == "TRANSACTION_PROCEEDS", onClick = { sourceType = "TRANSACTION_PROCEEDS" }, label = { Text("Hasil transaksi") })
                    }
                    if (sourceType == "CASH") {
                        Text("Metode pembayaran")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("TUNAI", "TRANSFER", "QRIS").forEach { method ->
                                FilterChip(selected = paymentMethod == method, onClick = { paymentMethod = method }, label = { Text(method) })
                            }
                        }
                    } else {
                        if (fundingTransactions.isEmpty()) Text("Belum ada penerimaan transaksi yang belum dialokasikan sebagai sumber pembelian.")
                        OutlinedButton(onClick = { transactionMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedSourceTransaction?.transactionCode ?: "Pilih transaksi sumber")
                        }
                        DropdownMenu(expanded = transactionMenuExpanded, onDismissRequest = { transactionMenuExpanded = false }) {
                            fundingTransactions.forEach { transaction ->
                                DropdownMenuItem(
                                    text = { Text("${transaction.transactionCode} • dana tersedia ${rupiah.format(transaction.unallocatedAmount)}") },
                                    onClick = { sourceTransactionId = transaction.transactionId; transactionMenuExpanded = false }
                                )
                            }
                        }
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("Catatan / nomor nota (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        enabled = !busy && selectedProduct != null && (quantity.toLongOrNull() ?: 0L) > 0L &&
                            (sourceType != "TRANSACTION_PROCEEDS" || sourceTransactionId != null),
                        onClick = {
                            runAction {
                                val movementId = inventoryRepository.receiveStock(
                                    actor = actor,
                                    productId = selectedProduct!!.productId,
                                    quantity = quantity.toLong(),
                                    sourceType = sourceType,
                                    paymentMethod = if (sourceType == "TRANSACTION_PROCEEDS") "HASIL_TRANSAKSI" else paymentMethod,
                                    sourceTransactionId = sourceTransactionId,
                                    notes = notes,
                                    nowEpochMillis = System.currentTimeMillis()
                                )
                                message = "Stok berhasil ditambahkan. Referensi mutasi #$movementId."
                                quantity = "1"
                                notes = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Simpan penerimaan stok") }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Penyesuaian stok / stok opname", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Penyesuaian biasa untuk koreksi stok opname. Pilih Write-off khusus barang rusak/hilang; nilai modalnya dicatat sebagai beban non-kas dan stok dikurangi secara atomik.")
                    OutlinedButton(onClick = { adjustmentProductMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(adjustmentProduct?.let { "#${it.productId} • ${it.displayName} • stok ${it.stockQuantity} ${it.unit}" } ?: "Pilih product lot untuk penyesuaian")
                    }
                    DropdownMenu(expanded = adjustmentProductMenu, onDismissRequest = { adjustmentProductMenu = false }) {
                        products.filter { it.active }.forEach { product ->
                            DropdownMenuItem(
                                text = { Text("#${product.productId} • ${product.displayName} • stok ${product.stockQuantity} ${product.unit}") },
                                onClick = { adjustmentProductId = product.productId; adjustmentProductMenu = false }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = adjustmentDirection == "IN", onClick = { adjustmentDirection = "IN" }, label = { Text("Tambah stok") })
                        FilterChip(selected = adjustmentDirection == "OUT", onClick = { adjustmentDirection = "OUT" }, label = { Text("Kurangi stok") })
                        FilterChip(selected = adjustmentDirection == "WRITEOFF", onClick = { adjustmentDirection = "WRITEOFF" }, label = { Text("Write-off") })
                    }
                    OutlinedTextField(
                        value = adjustmentQuantity,
                        onValueChange = { adjustmentQuantity = it.filter(Char::isDigit) },
                        label = { Text("Jumlah satuan") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = adjustmentReason,
                        onValueChange = { adjustmentReason = it },
                        label = { Text("Alasan penyesuaian (wajib)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false
                    )
                    Button(
                        enabled = !busy && adjustmentProduct?.active == true &&
                            (adjustmentQuantity.toLongOrNull() ?: 0L) > 0L && adjustmentReason.isNotBlank(),
                        onClick = {
                            runAction {
                                val quantityValue = adjustmentQuantity.toLong()
                                val delta = if (adjustmentDirection == "IN") quantityValue else -quantityValue
                                val movementId = inventoryRepository.adjustStock(
                                    actor = actor,
                                    productId = adjustmentProduct!!.productId,
                                    quantityDelta = delta,
                                    reason = adjustmentReason,
                                    nowEpochMillis = System.currentTimeMillis(),
                                    writeOff = adjustmentDirection == "WRITEOFF"
                                )
                                message = "Penyesuaian stok berhasil. Mutasi #$movementId."
                                adjustmentQuantity = "1"
                                adjustmentReason = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(when (adjustmentDirection) { "IN" -> "Simpan penambahan stok"; "WRITEOFF" -> "Catat write-off"; else -> "Simpan pengurangan stok" }) }
                }
            }
        }

        Text("Daftar product lot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (products.isEmpty()) Text("Belum ada product lot.")
        products.forEach { product ->
            InventoryProductCard(
                product = product,
                manager = manager,
                rupiah = rupiah,
                enabled = !busy,
                onUpdateSalePrice = { price ->
                    runAction {
                        inventoryRepository.updateSalePrice(actor, product.productId, price, System.currentTimeMillis())
                        message = "Harga jual product lot #${product.productId} diperbarui."
                    }
                },
                onToggleActive = {
                    runAction {
                        inventoryRepository.setActive(actor, product.productId, !product.active, System.currentTimeMillis())
                        message = "Status product lot #${product.productId} diperbarui."
                    }
                }
            )
        }

        Text("Riwayat mutasi stok", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (movements.isEmpty()) Text("Belum ada mutasi stok.")
        movements.forEach { movement ->
            val product = products.firstOrNull { it.productId == movement.productId }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val movementLabel = when (movement.movementType) {
                        "PURCHASE_IN" -> "Penerimaan stok"
                        "SALE_OUT" -> "Penjualan"
                        "SALE_REVERSAL_IN" -> "Pemulihan stok pembatalan"
                        "ADJUSTMENT_IN" -> "Penyesuaian tambah"
                        "ADJUSTMENT_OUT" -> "Penyesuaian kurang"
                        "WRITEOFF_OUT" -> "Write-off stok (rusak/hilang)"
                        else -> movement.movementType
                    }
                    Text("$movementLabel • ${product?.displayName ?: "Product #${movement.productId}"}", fontWeight = FontWeight.SemiBold)
                    Text("Qty: ${movement.quantityDelta} • Modal snapshot: ${rupiah.format(movement.unitCostSnapshotRupiah)}")
                    Text("Total modal: ${rupiah.format(movement.totalCostSnapshotRupiah)} • ${movement.sourceType}")
                    if (movement.sourceTransactionId != null) Text("Sumber transaksi: #${movement.sourceTransactionId}")
                    if (movement.transactionId != null) Text("Bill penjualan: #${movement.transactionId}")
                }
            }
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun InventoryProductCard(
    product: com.luckybathgrooming.pos.data.local.InventoryProductEntity,
    manager: Boolean,
    rupiah: NumberFormat,
    enabled: Boolean,
    onUpdateSalePrice: (Long) -> Unit,
    onToggleActive: () -> Unit
) {
    var editedSalePrice by remember(product.productId, product.salePriceRupiah) {
        mutableStateOf(product.salePriceRupiah.toString())
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("#${product.productId} • ${product.displayName}", fontWeight = FontWeight.SemiBold)
            Text("Satuan: ${product.unit} • Status: ${if (product.active) "Aktif" else "Nonaktif"}")
            Text("Modal tetap: ${rupiah.format(product.unitCostRupiah)} • Harga jual: ${rupiah.format(product.salePriceRupiah)}")
            Text("Stok: ${product.stockQuantity}")
            if (manager) {
                OutlinedTextField(
                    value = editedSalePrice,
                    onValueChange = { editedSalePrice = it.filter(Char::isDigit) },
                    label = { Text("Ubah harga jual (Rp)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = enabled && product.active
                )
                Button(
                    enabled = enabled && product.active && (editedSalePrice.toLongOrNull() ?: 0L) > 0L &&
                        editedSalePrice.toLongOrNull() != product.salePriceRupiah,
                    onClick = { editedSalePrice.toLongOrNull()?.let(onUpdateSalePrice) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Simpan harga jual") }
                TextButton(onClick = onToggleActive, enabled = enabled) {
                    Text(if (product.active) "Nonaktifkan product lot" else "Aktifkan product lot")
                }
            }
        }
    }
}
