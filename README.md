# POS Luckybathgrooming

Aplikasi POS Android offline untuk operasional grooming dan penitipan kucing.

## Dasar bisnis
Dokumen acuan awal: `RINCIAN LAPORAN JUNI.xlsx`, dengan enam lembar:
- ORDER GROOMING
- ORDER PENITIPAN
- RINCIAN KEUANGAN
- HARIAN
- KALENDER JADWAL
- UPAH KERJA PENITIPAN

## Keputusan awal
- Grooming: HPP 30%, income 70%.
- Penitipan: tarif berbeda berdasarkan tipe kamar (VIP dan Normal).
- Operasional: offline-only, tanpa ketergantungan internet/server cloud.
- Backup: ekspor dan pemulihan data lokal wajib tersedia.
- Nota/bill: dapat dicetak dari transaksi grooming dan penitipan; dukungan utama printer thermal Bluetooth, dengan opsi membuat PDF untuk dicetak/dibagikan.

Harga dalam workbook adalah referensi historis, bukan otomatis harga aktif.

## Teknologi yang direncanakan
- Android native: Kotlin
- UI: Jetpack Compose
- Database lokal: Room / SQLite
- Arsitektur: offline-first tanpa sinkronisasi cloud
- Ekspor: PDF dan XLSX/CSV sesuai kebutuhan
- Printing: lapisan printer terpisah dari logika transaksi; koneksi printer tidak boleh menjadi syarat penyimpanan transaksi.

## Status
Tahap: 0 — Inisialisasi dan spesifikasi
Status: dokumentasi dasar disusun; implementasi belum dimulai.
