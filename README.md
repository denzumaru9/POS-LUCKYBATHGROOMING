# POS Luckybathgrooming

Aplikasi POS Android offline untuk operasional grooming, penitipan kucing, dan transaksi lainnya.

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
- Transaksi: satu transaksi dapat memuat gabungan item grooming, penitipan, dan item/transaksi lainnya dalam satu nomor transaksi dan satu tagihan.
- Standar nota: mengikuti contoh `nota vanilla.pdf` yang diberikan pemilik. Faktur menampilkan identitas/logo usaha, alamat, telepon, email, customer, nama kucing (mendukung lebih dari satu), judul faktur, tabel item (No, Kode, Nama, Satuan, Qty, Harga, Jumlah), subtotal, biaya tambahan seperti ongkos kirim bila ada, dan total.
- Nota/bill gabungan merinci seluruh item dalam satu transaksi, dapat dipratinjau, dicetak, dicetak ulang, atau disimpan sebagai PDF. Target utama printer thermal Bluetooth. Rincian pembayaran dan status pembayaran ditambahkan bila relevan dengan transaksi.

Setiap item tetap memiliki rincian, kategori, harga, dan perlakuan operasional masing-masing. Pembayaran dan total tagihan dikelola pada transaksi induk; detail layanan penitipan tetap memiliki jadwal/check-in/checkout tersendiri.

Harga dalam workbook adalah referensi historis, bukan otomatis harga aktif.

## Pengguna dan hak akses
- **Admin:** memiliki akses penuh untuk mengatur seluruh aplikasi, data master, layanan dan harga, pengguna/kasir, pengaturan, laporan, keuangan, backup/restore, serta konfigurasi printer.
- **Kasir:** masuk menggunakan akun dengan nama pengguna masing-masing dan hanya menggunakan fitur operasional transaksi: membuat/mengelola transaksi sesuai alur kasir, menerima pembayaran, serta melihat/mencetak nota transaksi. Kasir tidak memiliki akses ke pengaturan admin atau pengelolaan data sistem.
- Aktivitas transaksi dicatat bersama identitas akun kasir yang menjalankannya.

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
