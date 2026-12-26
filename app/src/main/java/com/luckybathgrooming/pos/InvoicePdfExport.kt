package com.luckybathgrooming.pos

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckybathgrooming.pos.data.local.BusinessProfileEntity
import com.luckybathgrooming.pos.data.printer.AndroidPrintFrameworkPrinter
import com.luckybathgrooming.pos.data.printer.InvoicePrinter
import com.luckybathgrooming.pos.data.local.PosTransactionEntity
import com.luckybathgrooming.pos.data.local.TransactionLineEntity
import com.luckybathgrooming.pos.data.local.TransactionPaymentEntity
import com.luckybathgrooming.pos.data.local.TransactionRefundEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InvoicePdfExportButton(
    transaction: PosTransactionEntity,
    lines: List<TransactionLineEntity>,
    payments: List<TransactionPaymentEntity>,
    refunds: List<TransactionRefundEntity> = emptyList(),
    profile: BusinessProfileEntity? = null,
    printer: InvoicePrinter = AndroidPrintFrameworkPrinter()
) {
    val context = LocalContext.current
    var message by remember(transaction.transactionId) { mutableStateOf("") }
    var showPreview by remember(transaction.transactionId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }
    val totalRefund = refunds.sumOf { it.amountRupiah }
    val netPaid = (payments.sumOf { it.amount } - totalRefund).coerceAtLeast(0L)
    val balance = (transaction.totalAmount - netPaid).coerceAtLeast(0L)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri == null) {
            message = "Penyimpanan PDF dibatalkan."
        } else {
            scope.launch {
                message = "Menyimpan faktur PDF…"
                val result = withContext(Dispatchers.IO) {
                    runCatching { InvoicePdfWriter.write(context, uri, transaction, lines, payments, refunds, profile) }
                }
                message = result.fold(
                    onSuccess = { "Faktur PDF berhasil disimpan." },
                    onFailure = { it.message ?: "Faktur PDF gagal disimpan." }
                )
            }
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { launcher.launch("${transaction.transactionCode}.pdf") },
            modifier = Modifier.weight(1f),
            enabled = lines.isNotEmpty()
        ) { Text("Simpan PDF") }
        OutlinedButton(
            onClick = { showPreview = true },
            modifier = Modifier.weight(1f),
            enabled = lines.isNotEmpty()
        ) { Text("Pratinjau & Cetak") }
    }
    if (showPreview) {
        AlertDialog(
            onDismissRequest = { showPreview = false },
            title = { Text("Pratinjau faktur ${transaction.transactionCode}") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(profile?.businessName?.takeIf { it.isNotBlank() } ?: "Lucky Cat Care", fontWeight = FontWeight.Bold)
                    profile?.address?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    profile?.phone?.takeIf { it.isNotBlank() }?.let { Text("Telepon: $it") }
                    profile?.email?.takeIf { it.isNotBlank() }?.let { Text("Email: $it") }
                    Text("Pelanggan: ${transaction.customerNameSnapshot}")
                    Text("Tanggal: ${SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date(transaction.createdAtEpochMillis))}")
                    Text("Nomor faktur: ${transaction.transactionCode}")
                    Text("Rincian item", fontWeight = FontWeight.Bold)
                    lines.forEachIndexed { index, line ->
                        Text("${index + 1}. ${line.itemCodeSnapshot} • ${line.itemNameSnapshot}")
                        Text("Qty ${line.quantity} ${line.unitSnapshot} × ${rupiah.format(line.unitPriceSnapshot)} = ${rupiah.format(line.lineTotalSnapshot)}")
                        line.catNameSnapshot?.takeIf { it.isNotBlank() }?.let { Text("Kucing: $it") }
                    }
                    Text("Total tagihan: ${rupiah.format(transaction.totalAmount)}")
                    Text("Pembayaran masuk: ${rupiah.format(payments.sumOf { it.amount })}")
                    refunds.forEach { Text("Refund ${it.method}: ${rupiah.format(it.amountRupiah)}") }
                    Text("Pembayaran bersih: ${rupiah.format(netPaid)}")
                    Text("Sisa tagihan: ${rupiah.format(balance)}")
                    Text("Status: ${transaction.status}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPreview = false
                    runCatching {
                        printer.print(
                            context = context,
                            jobName = "LuckyPet-${transaction.transactionCode}",
                            adapter = InvoicePrintAdapter(context, transaction, lines, payments, refunds, profile)
                        )
                    }.onFailure { message = it.message ?: "Dialog cetak gagal dibuka." }
                }) { Text("Lanjut cetak") }
            },
            dismissButton = {
                TextButton(onClick = { showPreview = false }) { Text("Tutup") }
            }
        )
    }
    Text("Faktur dapat ditinjau sebelum dicetak. Cetak memakai layanan cetak Android. Printer Bluetooth/thermal memerlukan driver atau print service yang kompatibel; koneksi ESC/POS langsung belum diaktifkan.", modifier = Modifier.fillMaxWidth())
    if (message.isNotBlank()) Text(message)
}

private class InvoicePrintAdapter(
    private val context: Context,
    private val transaction: PosTransactionEntity,
    private val lines: List<TransactionLineEntity>,
    private val payments: List<TransactionPaymentEntity>,
    private val refunds: List<TransactionRefundEntity>,
    private val profile: BusinessProfileEntity?
) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("${transaction.transactionCode}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onWriteCancelled()
            return
        }
        try {
            FileOutputStream(destination.fileDescriptor).use { output ->
                InvoicePdfWriter.writeTo(context, output, transaction, lines, payments, refunds, profile)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (error: Exception) {
            callback.onWriteFailed(error.message ?: "Gagal membuat dokumen untuk printer.")
        }
    }
}

private object InvoicePdfWriter {
    fun write(
        context: Context,
        uri: Uri,
        transaction: PosTransactionEntity,
        lines: List<TransactionLineEntity>,
        payments: List<TransactionPaymentEntity>,
        refunds: List<TransactionRefundEntity>,
        profile: BusinessProfileEntity?
    ) {
        val output = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Lokasi penyimpanan PDF tidak dapat dibuka.")
        output.use { writeTo(context, it, transaction, lines, payments, refunds, profile) }
    }

    fun writeTo(
        context: Context,
        output: OutputStream,
        transaction: PosTransactionEntity,
        lines: List<TransactionLineEntity>,
        payments: List<TransactionPaymentEntity>,
        refunds: List<TransactionRefundEntity>,
        profile: BusinessProfileEntity?
    ) {
        require(lines.isNotEmpty()) { "Rincian transaksi tidak tersedia." }
        val grossPaid = payments.fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
        val totalRefund = refunds.fold(0L) { total, refund -> Math.addExact(total, refund.amountRupiah) }
        val paid = Math.subtractExact(grossPaid, totalRefund)
        val balance = (transaction.totalAmount - paid).coerceAtLeast(0L)
        val width = 595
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
        val profileName = profile?.businessName?.takeIf { it.isNotBlank() } ?: "Lucky Cat Care"
        val profileLines = buildList {
            profile?.address?.takeIf { it.isNotBlank() }?.let { addAll(wrapText("Alamat: $it", regular, 520f)) }
            profile?.phone?.takeIf { it.isNotBlank() }?.let { addAll(wrapText("Telepon: $it", regular, 520f)) }
            profile?.email?.takeIf { it.isNotBlank() }?.let { addAll(wrapText("Email: $it", regular, 520f)) }
            profile?.bankAccount?.takeIf { it.isNotBlank() }?.let { addAll(wrapText("Rekening: $it", regular, 520f)) }
        }
        val footerLines = profile?.receiptFooter?.takeIf { it.isNotBlank() }?.let { wrapText(it, small, 520f) } ?: emptyList()
        val height = maxOf(842, 450 + profileLines.size * 14 + lines.size * 34 + payments.size * 26 + refunds.size * 26 + footerLines.size * 14)
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
            val canvas = page.canvas
            val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
            val date = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID"))
            fun drawRight(text: String, right: Float, baseline: Float, paint: Paint) {
                canvas.drawText(text, right - paint.measureText(text), baseline, paint)
            }
            drawLogo(canvas, 32f, 22f, profileName, bold, small)
            var y = 98f
            profileLines.forEach { line ->
                canvas.drawText(line, 32f, y, small)
                y += 14f
            }
            y += 8f
            canvas.drawText("FAKTUR PENJUALAN", 390f, y, bold)
            y += 22f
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
            canvas.drawText("Kode", 55f, y, bold)
            canvas.drawText("Nama item / kucing", 112f, y, bold)
            canvas.drawText("Satuan", 304f, y, bold)
            canvas.drawText("Qty", 355f, y, bold)
            canvas.drawText("Harga", 400f, y, bold)
            canvas.drawText("Jumlah", 500f, y, bold)
            y += 10f
            canvas.drawLine(32f, y, 563f, y, regular)
            y += 20f

            lines.forEachIndexed { index, line ->
                val item = (line.itemNameSnapshot + (line.catNameSnapshot?.let { " • $it" } ?: ""))
                    .let { if (it.length > 30) it.take(27) + "..." else it }
                val code = line.itemCodeSnapshot.ifBlank {
                    line.inventoryProductId?.let { "P$it" } ?: line.catalogItemId?.let { "C$it" } ?: "-"
                }
                val unit = line.unitSnapshot.ifBlank {
                    when (line.category) {
                        "Grooming" -> "ekor"
                        "Penitipan" -> "hari"
                        else -> "unit"
                    }
                }
                canvas.drawText((index + 1).toString(), 32f, y, regular)
                canvas.drawText(code.take(10), 55f, y, small)
                canvas.drawText(item, 112f, y, regular)
                canvas.drawText(unit.take(8), 304f, y, small)
                canvas.drawText(line.quantity.toString(), 355f, y, regular)
                drawRight(rupiah.format(line.unitPriceSnapshot), 490f, y, small)
                drawRight(rupiah.format(line.lineTotalSnapshot), 563f, y, small)
                y += 30f
            }

            y += 4f
            canvas.drawLine(32f, y, 563f, y, regular)
            y += 20f
            val totalQuantity = lines.fold(0L) { total, line -> Math.addExact(total, line.quantity.toLong()) }
            canvas.drawText("Total Qty: $totalQuantity", 32f, y, regular)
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
            if (refunds.isNotEmpty()) {
                y += 4f
                canvas.drawText("RIWAYAT REFUND", 32f, y, bold)
                y += 20f
                refunds.forEach { refund ->
                    val refundDate = date.format(Date(refund.occurredAtEpochMillis))
                    canvas.drawText("$refundDate • ${refund.method}", 32f, y, small)
                    drawRight("-${rupiah.format(refund.amountRupiah)}", 563f, y, regular)
                    y += 20f
                }
            }
            canvas.drawLine(32f, y, 563f, y, regular)
            y += 22f
            canvas.drawText("Total pembayaran masuk: ${rupiah.format(grossPaid)}", 32f, y, regular)
            y += 18f
            canvas.drawText("Total refund: ${rupiah.format(totalRefund)}", 32f, y, regular)
            y += 18f
            canvas.drawText("Pembayaran bersih: ${rupiah.format(paid)}", 32f, y, regular)
            y += 18f
            canvas.drawText("Sisa tagihan: ${rupiah.format(balance)}", 32f, y, bold)
            y += 26f
            canvas.drawText("Status: ${transaction.status}", 32f, y, regular)
            y += 22f
            footerLines.forEach { line ->
                canvas.drawText(line, 32f, y, small)
                y += 14f
            }

            document.finishPage(page)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun drawLogo(
        canvas: Canvas,
        left: Float,
        top: Float,
        businessName: String,
        titlePaint: Paint,
        captionPaint: Paint
    ) {
        val green = android.graphics.Color.rgb(37, 112, 84)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = green
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(stroke).apply { style = Paint.Style.FILL }
        val roof = Path().apply {
            moveTo(left + 4f, top + 32f)
            lineTo(left + 40f, top + 4f)
            lineTo(left + 76f, top + 32f)
        }
        canvas.drawPath(roof, stroke)
        canvas.drawRoundRect(RectF(left + 14f, top + 29f, left + 66f, top + 68f), 4f, 4f, stroke)

        val face = Path().apply {
            moveTo(left + 25f, top + 48f)
            lineTo(left + 23f, top + 35f)
            lineTo(left + 34f, top + 40f)
            quadTo(left + 40f, top + 37f, left + 46f, top + 40f)
            lineTo(left + 57f, top + 35f)
            lineTo(left + 55f, top + 48f)
            quadTo(left + 55f, top + 62f, left + 40f, top + 63f)
            quadTo(left + 25f, top + 62f, left + 25f, top + 48f)
            close()
        }
        canvas.drawPath(face, fill)
        val detail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            strokeWidth = 1.4f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawCircle(left + 34f, top + 48f, 1.4f, detail)
        canvas.drawCircle(left + 46f, top + 48f, 1.4f, detail)
        canvas.drawLine(left + 38f, top + 53f, left + 42f, top + 53f, detail)
        canvas.drawLine(left + 27f, top + 53f, left + 17f, top + 50f, stroke)
        canvas.drawLine(left + 27f, top + 56f, left + 17f, top + 58f, stroke)
        canvas.drawLine(left + 53f, top + 53f, left + 63f, top + 50f, stroke)
        canvas.drawLine(left + 53f, top + 56f, left + 63f, top + 58f, stroke)

        val brandPaint = Paint(titlePaint).apply {
            color = green
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val taglinePaint = Paint(captionPaint).apply {
            color = android.graphics.Color.DKGRAY
            textSize = 8f
        }
        canvas.drawText(businessName.take(34), left + 86f, top + 37f, brandPaint)
        canvas.drawText("Grooming & Pet Care", left + 87f, top + 52f, taglinePaint)
    }

    private fun wrapText(value: String, paint: Paint, maxWidth: Float): List<String> {
        if (value.isBlank()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        value.trim().split(Regex("\\s+")).forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth || current.isEmpty()) {
                current = candidate
            } else {
                lines += current
                current = word
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines
    }
}
