package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DraftInk = Color(0xFF12345A)
private val DraftMuted = Color(0xFF60758D)

@Composable
fun PendingStageDraftScreen(stage: Int, onBack: () -> Unit) {
    var customer by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("VIP / Normal") }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Tunai / Transfer / QRIS") }
    var reason by remember { mutableStateOf("") }
    var employee by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("Harian") }
    var status by remember { mutableStateOf("Semua status") }
    var note by remember { mutableStateOf("Rancangan UI — belum terhubung ke database/domain") }

    val title = when(stage) {
        4 -> "Master Data & Pengaturan (Draft)"
        6 -> "Form Penitipan & Reservasi"
        7 -> "Form Keuangan & Kas"
        8 -> "Kalender & Okupansi"
        9 -> "Form Upah & Absensi"
        10 -> "Laporan & Analitik"
        11 -> "Backup & Restore"
        12 -> "Checklist Pengujian & Rilis"
        else -> "Rancangan Modul"
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onBack) { Text("← Kembali ke spesifikasi modul") }
        Text(title, color = DraftInk, fontSize = 21.sp)
        Surface(color = Color(0xFFFFF5E5), shape = MaterialTheme.shapes.medium) {
            Text("RANCANGAN UI • belum terhubung. Tidak menyimpan data operasional, menghitung tagihan, memberi approval, atau melakukan backup/restore.", Modifier.padding(12.dp), color = Color(0xFF79521A), fontSize = 12.sp)
        }
        when(stage) {
            4 -> {
                DraftField("Persentase HPP grooming (%)", amount, { amount = it })
                DraftField("Tarif penitipan VIP / Normal (Rp)", room, { room = it })
                DraftField("Nama kamar / tipe / kapasitas", customer, { customer = it })
                DraftField("Nama pekerja / ID", employee, { employee = it })
                DraftField("Hak upah harian pekerja (Rp)", date, { date = it })
                DraftField("Nama usaha / alamat / kontak nota", reason, { reason = it })
                DraftField("Metode pembayaran aktif", method, { method = it })
                DraftField("Printer 58 / 80 mm • salinan", status, { status = it })
                Text("Draft kelompok master data. Belum menyimpan konfigurasi atau mengubah harga transaksi. HPP grooming hanya berlaku pada layanan grooming, bukan add-on; tarif resmi dan skema master perlu dikonfirmasi sebelum domain diaktifkan.", color = DraftMuted, fontSize = 12.sp)
            }
            6 -> {
                DraftField("Customer ID / nama", customer, { customer = it })
                DraftField("Kucing / Cat ID", cat, { cat = it })
                DraftField("Tanggal & jam reservasi / check-in", date, { date = it })
                DraftField("Tipe kamar", room, { room = it })
                DraftField("Status reservasi", status, { status = it })
                DraftField("Catatan layanan / tambahan", reason, { reason = it })
                Text("Rancangan detail: estimasi, check-in timestamp, pembayaran bertahap, checkout dan bill final.", color = DraftMuted, fontSize = 12.sp)
            }
            7 -> {
                DraftField("Tanggal penerimaan / pengeluaran", date, { date = it })
                DraftField("Kategori / uraian", reason, { reason = it })
                DraftField("Nominal Rupiah", amount, { amount = it })
                DraftField("Metode / sumber dana", method, { method = it })
                DraftField("Status pemeriksaan Admin", status, { status = it })
                Text("Rancangan: penerimaan saat uang diterima; modal dipisah dari pendapatan; pengeluaran Kasir menunggu Admin dan wajib bukti.", color = DraftMuted, fontSize = 12.sp)
            }
            8 -> {
                DraftField("Bulan / tahun", date, { date = it })
                DraftField("Tipe kamar / kamar", room, { room = it })
                DraftField("Customer / kucing", customer, { customer = it })
                DraftField("Filter status", status, { status = it })
                Text("Rancangan kalender bulanan, kapasitas, okupansi, bentrok jadwal, serta detail reservasi.", color = DraftMuted, fontSize = 12.sp)
            }
            9 -> {
                DraftField("Employee ID / nama pekerja", employee, { employee = it })
                DraftField("Periode rekap", period, { period = it })
                DraftField("Tanggal pengambilan upah", date, { date = it })
                DraftField("Nominal pengambilan (Rp)", amount, { amount = it })
                DraftField("Catatan / referensi", reason, { reason = it })
                Text("Rancangan saldo: hak upah harian tetap, pickup Rp15.000 per bill dibagi peserta pickup, defisit carry-forward dan histori pengambilan.", color = DraftMuted, fontSize = 12.sp)
            }
            10 -> {
                DraftField("Periode laporan", period, { period = it })
                DraftField("Tanggal mulai / akhir", date, { date = it })
                DraftField("Kategori laporan", status, { status = it })
                DraftField("Filter customer / transaksi", customer, { customer = it })
                Text("Rancangan laporan operasional, laba-rugi Admin, arus kas/modal terpisah, drill-down dan ekspor offline.", color = DraftMuted, fontSize = 12.sp)
            }
            11 -> {
                DraftField("Lokasi file backup", date, { date = it })
                DraftField("Versi / status validasi", status, { status = it })
                DraftField("Catatan pemulihan", reason, { reason = it })
                Text("Rancangan status backup, pilih file/lokasi, validasi schema/relasi, backup sebelum restore dan konfirmasi Admin.", color = DraftMuted, fontSize = 12.sp)
            }
            12 -> {
                DraftField("Commit SHA / versi aplikasi", date, { date = it })
                DraftField("Skenario acceptance", reason, { reason = it })
                DraftField("Status bukti pengujian", status, { status = it })
                DraftField("Checksum APK (saat rilis)", amount, { amount = it })
                Text("Rancangan checklist unit, integrasi, migrasi, offline, transaksi gabungan, printer, backup/restore dan uji vivo Y16.", color = DraftMuted, fontSize = 12.sp)
            }
        }
        OutlinedButton(onClick = { note = "Preview form selesai. Data tetap lokal di state layar dan tidak disimpan sebagai data POS." }, modifier = Modifier.fillMaxWidth()) { Text("Preview form (UI saja)") }
        Text(note, color = DraftMuted, fontSize = 12.sp)
    }
}

@Composable
private fun DraftField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(value, onValueChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
}
