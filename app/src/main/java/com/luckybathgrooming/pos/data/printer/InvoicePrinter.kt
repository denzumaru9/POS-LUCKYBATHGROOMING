package com.luckybathgrooming.pos.data.printer

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintManager

/**
 * Printer boundary for invoice output. Transaction screens depend on this contract,
 * not on a printer brand or a direct Bluetooth implementation.
 */
interface InvoicePrinter {
    fun print(context: Context, jobName: String, adapter: PrintDocumentAdapter)
}

/** Uses Android's installed print services; device selection happens in the system print UI. */
class AndroidPrintFrameworkPrinter : InvoicePrinter {
    override fun print(context: Context, jobName: String, adapter: PrintDocumentAdapter) {
        val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: throw IllegalStateException("Layanan cetak Android tidak tersedia pada perangkat ini.")
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("LuckyPet", "300 dpi", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        manager.print(jobName, adapter, attributes)
    }
}
