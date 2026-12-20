package com.luckybathgrooming.pos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HubInk = Color(0xFF12345A)
private val HubBlue = Color(0xFF0757B7)
private val HubMuted = Color(0xFF60758D)
private val HubSurface = Color.White

private data class PendingUiModule(
    val stage: Int,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val sections: List<Pair<String, List<String>>>
)

private val pendingUiModules = listOf(
    PendingUiModule(4, "Master data & pengaturan", "Harga, layanan, karyawan, kamar, usaha, dan printer", Icons.Default.Settings, listOf(
        "Layanan dan harga" to listOf("Grooming dan treatment", "Penitipan VIP dan Normal", "Produk dan jasa lainnya", "Kode, satuan, harga jual, status aktif"),
        "Pengaturan operasional" to listOf("Persentase HPP khusus layanan grooming", "Identitas usaha untuk nota", "Karyawan dan tarif upah harian", "Tipe kamar dan kapasitas"),
        "Perangkat dan pembayaran" to listOf("Metode Tunai, Transfer, dan QRIS", "Pengaturan printer 58/80 mm", "Jumlah salinan dan cetak otomatis/manual")
    )),
    PendingUiModule(6, "Penitipan & reservasi", "Reservasi, check-in, kamar, pembayaran, dan checkout", Icons.Default.CalendarMonth, listOf(
        "Data reservasi" to listOf("Customer dan satu atau lebih kucing", "Tanggal/jam rencana masuk dan keluar", "Tipe kamar VIP atau Normal", "Status: reservasi, terisi, selesai, batal"),
        "Check-in dan tagihan" to listOf("Timestamp check-in menjadi awal hitung durasi", "Setiap 24 jam penuh dihitung satu hari", "Sisa minimal 6 jam menambah satu hari", "Estimasi tagihan berjalan dan DP/pembayaran"),
        "Checkout" to listOf("Rincian biaya final dan layanan tambahan", "Riwayat pembayaran dan sisa tagihan", "Pratinjau nota, cetak ulang, dan PDF")
    )),
    PendingUiModule(7, "Keuangan & kas", "Ledger pengeluaran/modal, persetujuan atau penolakan pengajuan Kasir, dan laporan penerimaan dasar sudah terhubung; rekonsiliasi lengkap masih tersisa.", Icons.Default.Payments, listOf(
        "Penerimaan dan saldo" to listOf("Penerimaan dicatat berdasarkan tanggal uang diterima", "Pisahkan tunai dan transfer", "Tagihan belum dibayar ditampilkan terpisah"),
        "Pengeluaran dan modal" to listOf("Pengeluaran Kasir masuk status pending; Admin/Creator dapat menyetujui atau menolak dengan alasan dan audit", "Setoran/penarikan modal dicatat terpisah dari pendapatan/beban", "Lampiran bukti file lokal dan rekonsiliasi kas masih perlu dilengkapi"),
        "Kontrol dan rekonsiliasi" to listOf("Alokasi dana Kasir dan sisa yang dapat digunakan", "Realisasi wajib memiliki bukti", "Koreksi menggunakan reversal dan audit trail")
    )),
    PendingUiModule(8, "Kalender & okupansi", "Kalender bulanan dan okupansi aktif sudah membaca data stay/kamar dari Room; reservasi terjadwal dan deteksi bentrok lintas tanggal masih perlu dilengkapi.", Icons.Default.CalendarMonth, listOf(
        "Kalender bulanan" to listOf("Navigasi bulan dan daftar stay yang beririsan dengan periode sudah tersedia", "Nama customer, kucing, kelas, kamar, tanggal masuk/keluar, dan tarif snapshot ditampilkan"),
        "Ketersediaan kamar" to listOf("Okupansi kamar aktif dan kapasitas dibaca dari Room", "Reservasi masa depan, peringatan bentrok, dan pembatalan masih belum tersedia")
    )),
    PendingUiModule(9, "Penyempurnaan upah & saldo kekurangan", "Dasar data karyawan, upah harian, ledger, pembayaran, dan kasbon sudah tersedia; tahap ini menyisakan absensi, alokasi transport, dan saldo defisit omzet.", Icons.Default.Payments, listOf(
        "Data pekerja" to listOf("Dasar profil, status, tarif upah harian, dan pencatatan harian sudah tersedia", "Riwayat absensi dan rekap periode masih perlu diimplementasikan"),
        "Komponen upah" to listOf("Ledger komponen, pembayaran/pengambilan, dan kasbon sudah tersedia", "Alokasi HPP per pekerja dan pembagian ongkos antar-jemput Rp15.000 per kejadian masih perlu diintegrasikan"),
        "Saldo kekurangan" to listOf("Model saldo defisit omzet per pekerja masih perlu diselesaikan tanpa mengarang rumus alokasi", "Kekurangan dibawa sebagai saldo berjalan dan ditutup surplus berikutnya", "Riwayat perubahan saldo harus tetap dapat ditelusuri")
    )),
    PendingUiModule(10, "Laporan lanjutan & analitik", "Dashboard harian, laporan tagihan/piutang, penerimaan, dan buku kas per periode sudah terhubung; laba-rugi dan ekspor laporan masih perlu diselesaikan.", Icons.Default.Assessment, listOf(
        "Ringkasan operasional" to listOf("Omzet/tagihan, jumlah transaksi, dan sisa tagihan per periode sudah tersedia", "Dashboard harian serta okupansi kamar membaca data lokal Room"),
        "Laporan keuangan Admin" to listOf("Ringkasan tagihan dan piutang, penerimaan POS, pengeluaran, pengajuan pending, modal, serta perubahan kas bersih per periode sudah tersedia", "Laba-rugi dengan rincian pendapatan, HPP, dan beban masih perlu diimplementasikan", "Arus kas dan modal harus tetap terpisah dari laba-rugi"),
        "Ekspor dan penelusuran" to listOf("Telusuri angka ke transaksi sumber", "Ekspor PDF dan spreadsheet secara offline", "Akses laporan penuh khusus Admin")
    )),
    PendingUiModule(11, "Backup, restore & offline", "Cadangan Excel lokal, pemulihan tervalidasi, dan status backup", Icons.Default.Backup, listOf(
        "Status pencadangan" to listOf("Room tetap menjadi sumber data utama", "Lokasi workbook dipilih pengguna melalui dokumen Android", "Waktu backup terakhir dan jumlah antrean tertunda"),
        "Keandalan ekspor" to listOf("Ekspor transaksi dan pembayaran setelah tersimpan", "Kegagalan ekspor tidak membatalkan transaksi", "Retry dan anti-duplikasi menggunakan ID stabil"),
        "Pemulihan" to listOf("Validasi versi, relasi, dan nilai sebelum restore", "Konfirmasi Admin dan backup sebelum pemulihan", "Izin folder mungkin perlu dipilih ulang setelah instalasi ulang")
    )),
    PendingUiModule(12, "Pengujian & rilis", "Checklist penerimaan, build APK, dan bukti uji perangkat", Icons.Default.CheckCircle, listOf(
        "Uji fungsional" to listOf("Transaksi gabungan dan transaksi satu kategori", "Pembayaran parsial, refund, dan pembatalan berizin", "Konsistensi database, migrasi, dan relasi customer-kucing"),
        "Uji perangkat dan offline" to listOf("Instalasi dan first launch pada vivo Y16", "Operasi tanpa internet dan data tetap ada setelah restart", "Printer gagal tidak boleh menggagalkan penyimpanan transaksi"),
        "Paket rilis" to listOf("Backup dan restore lulus", "Build release APK dan checksum", "Catat versi, commit, hasil uji, dan panduan instalasi")
    ))
)

@Composable
fun PendingStagesScreen() {
    var selectedStage by remember { mutableStateOf<Int?>(null) }
    var showDraftForm by remember { mutableStateOf(false) }
    val selected = pendingUiModules.firstOrNull { it.stage == selectedStage }

    if (showDraftForm && selectedStage != null) {
        PendingStageDraftScreen(stage = selectedStage!!, onBack = { showDraftForm = false })
        return
    }

    Column(
        Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selected == null) {
            Text("Modul operasional", color = HubInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Kerangka UI untuk tahap roadmap yang masih menunggu. Pilih modul untuk melihat rancangan layarnya.", color = HubMuted, fontSize = 13.sp)
            Surface(color = Color(0xFFEAF3FF), shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PointOfSale, contentDescription = null, tint = HubBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("Mode rancangan UI: data dan tombol proses belum terhubung ke database/domain.", color = HubInk, fontSize = 12.sp)
                }
            }
            pendingUiModules.forEach { module ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedStage = module.stage },
                    colors = CardDefaults.cardColors(containerColor = HubSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(module.icon, contentDescription = null, tint = HubBlue, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Tahap ${module.stage} • ${module.title}", color = HubInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(module.summary, color = HubMuted, fontSize = 12.sp)
                        }
                        Text("›", color = HubBlue, fontSize = 24.sp)
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { selectedStage = null; showDraftForm = false }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = null)
                    Text("Semua modul")
                }
            }
            Text("Tahap ${selected.stage}", color = HubBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(selected.title, color = HubInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(selected.summary, color = HubMuted, fontSize = 13.sp)
            selected.sections.forEach { section ->
                Card(colors = CardDefaults.cardColors(containerColor = HubSurface), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(section.first, color = HubInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        section.second.forEach { item ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = HubBlue, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(item, color = HubInk, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            if (selected.stage == 4 || selected.stage in 6..12) {
                Button(onClick = { showDraftForm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = HubBlue)) {
                    Text("Buka rancangan form UI tahap ${selected.stage}")
                }
            }
            HorizontalDivider(color = Color(0xFFE3EAF2))
            Surface(color = Color(0xFFFFF5E5), shape = RoundedCornerShape(12.dp)) {
                Text(
                    "Belum aktif: formulir, simpan, persetujuan, perhitungan, ekspor, dan cetak baru diaktifkan setelah repository, aturan domain, hak akses, serta pengujian tahap terkait selesai.",
                    Modifier.padding(12.dp),
                    color = Color(0xFF79521A),
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = { selectedStage = null },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = HubBlue)
            ) { Text("Kembali ke daftar modul") }
        }
        Spacer(Modifier.size(8.dp))
    }
}
