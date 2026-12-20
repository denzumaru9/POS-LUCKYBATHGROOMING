package com.luckybathgrooming.pos

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.luckybathgrooming.pos.data.local.PosTransactionEntity
import com.luckybathgrooming.pos.data.local.TransactionLineEntity
import com.luckybathgrooming.pos.data.local.TransactionPaymentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InvoicePdfExportButton(
    transaction: PosTransactionEntity,
    lines: List<TransactionLineEntity>,
    payments: List<TransactionPaymentEntity>
) {
    val context = LocalContext.current
    var message by remember(transaction.transactionId) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri == null) {
            message = "Penyimpanan PDF dibatalkan."
        } else {
            scope.launch {
                message = "Menyimpan faktur PDF…"
                val result = withContext(Dispatchers.IO) {
                    runCatching { InvoicePdfWriter.write(context, uri, transaction, lines, payments) }
                }
                message = result.fold(
                    onSuccess = { "Faktur PDF berhasil disimpan." },
                    onFailure = { it.message ?: "Faktur PDF gagal disimpan." }
                )
            }
        }
    }
    OutlinedButton(
        onClick = { launcher.launch("${transaction.transactionCode}.pdf") },
        modifier = Modifier.fillMaxWidth(),
        enabled = lines.isNotEmpty()
    ) { Text("Simpan faktur PDF") }
    if (message.isNotBlank()) Text(message)
}

private object InvoicePdfWriter {
    fun write(
        context: Context,
        uri: Uri,
        transaction: PosTransactionEntity,
        lines: List<TransactionLineEntity>,
        payments: List<TransactionPaymentEntity>
    ) {
        require(lines.isNotEmpty()) { "Rincian transaksi tidak tersedia." }
        val paid = payments.fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
        val balance = (transaction.totalAmount - paid).coerceAtLeast(0L)
        val width = 595
        val height = maxOf(842, 430 + lines.size * 34 + payments.size * 26)
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
            val canvas = page.canvas
            val regular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val bold = Paint(regular).apply {
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val small = Paint(regular).apply { textSize = 9f }
            val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
            val date = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID"))
            fun drawRight(text: String, right: Float, baseline: Float, paint: Paint) {
                canvas.drawText(text, right - paint.measureText(text), baseline, paint)
            }
            var y = 42f

            canvas.drawText("LuckyPet POS", 32f, y, bold)
            canvas.drawText("FAKTUR PENJUALAN", 380f, y, bold)
            y += 24f
            canvas.drawText("No. Faktur: ${transaction.transactionCode}", 32f, y, regular)
            canvas.drawText("Tanggal: ${date.format(Date(transaction.createdAtEpochMillis))}", 320f, y, regular)
            y += 20f
            canvas.drawText("Customer: ${transaction.customerNameSnapshot}", 32f, y, regular)
            y += 16f
            if (transaction.customerPhoneSnapshot.isNotBlank()) {
                canvas.drawText("Telepon: ${transaction.customerPhoneSnapshot}", 32f, y, regular)
                y += 16f
            }
            canvas.drawLine(32f, y, 563f, y, regular)
            y += 22f

            canvas.drawText("No", 32f, y, bold)
            canvas.drawText("Kode", 58f, y, bold)
            canvas.drawText("Nama item / kucing", 118f, y, bold)
            canvas.drawText("Qty", 354f, y, bold)
            canvas.drawText("Harga", 394f, y, bold)
            canvas.drawText("Jumlah", 495f, y, bold)
            y += 10f
            canvas.drawLine(32f, y, 563f, y, regular)
            y += 20f

            lines.forEachIndexed { index, line ->
                val item = (line.itemNameSnapshot + (line.catNameSnapshot?.let { " • $it" } ?: ""))
                    .let { if (it.length > 34) it.take(31) + "..." else it }
                canvas.drawText((index + 1).toString(), 32f, y, regular)
                canvas.drawText(line.catalogItemId?.toString() ?: "-", 58f, y, small)
                canvas.drawText(item, 118f, y, regular)
                canvas.drawText(line.quantity.toString(), 354f, y, regular)
                drawRight(rupiah.format(line.unitPriceSnapshot), 480f, y, small)
                drawRight(rupiah.format(line.lineTotalSnapshot), 563f, y, small)
                y += 30f
            }

            y += 4f
            canvas.drawLine(32f, y, 563f, y, regular)
            y += 22f
            canvas.drawText("Subtotal", 370f, y, regular)
            drawRight(rupiah.format(transaction.subtotal), 563f, y, bold)
            y += 20f
            canvas.drawText("Total tagihan", 370f, y, bold)
            drawRight(rupiah.format(transaction.totalAmount), 563f, y, bold)
            y += 28f
            canvas.drawText("RIWAYAT PEMBAYARAN", 32f, y, bold)
            y += 20f
            if (payments.isEmpty()) {
                canvas.drawText("Belum ada pembayaran.", 32f, y, regular)
                y += 18f
            } else {
                payments.forEach { payment ->
                    val paymentDate = date.format(Date(payment.receivedAtEpochMillis))
                    canvas.drawText("$paymentDate • ${payment.method}", 32f, y, small)
                    drawRight(rupiah.format(payment.amount), 563f, y, regular)
                    y += 20f
                }
            }
            canvas.drawLine(32f, y, 563f, y, regular)
            y += 22f
            canvas.drawText("Sudah dibayar: ${rupiah.format(paid)}", 32f, y, regular)
            y += 18f
            canvas.drawText("Sisa tagihan: ${rupiah.format(balance)}", 32f, y, bold)
            y += 26f
            canvas.drawText("Status: ${transaction.status}", 32f, y, regular)
            canvas.drawText("Terima kasih.", 420f, y, regular)

            document.finishPage(page)
            val output = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Lokasi penyimpanan PDF tidak dapat dibuka.")
            output.use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }
}
