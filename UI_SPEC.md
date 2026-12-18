# Kerangka UI POS Luckybathgrooming

Status: fondasi UI, database lokal, transaksi gabungan, detail transaksi, dan pembayaran awal sedang dibangun pada branch `feature/android-ui-foundation`.

## Prinsip
- Android native Kotlin + Jetpack Compose, dioptimalkan untuk ponsel Android.
- Offline-only; tidak ada ketergantungan cloud/server/internet.
- UI dipisah dari domain/use case dan repository.
- Dashboard awal menggunakan placeholder, bukan angka transaksi nyata.
- Form dan daftar harus mendukung scroll, validasi, empty/loading/error state.

## Navigasi utama
1. Beranda — ringkasan operasional sesuai role.
2. Transaksi — bill gabungan grooming, penitipan, produk, dan biaya lain.
3. Data — customer, kucing, produk, stok.
4. Lainnya — kalender penitipan, upah/absensi, pengeluaran, laporan, pengaturan.

## Layar bertahap
- Login dan sesi Admin/Kasir.
- Dashboard role-aware.
- Transaksi gabungan: input customer, pemilihan kucing per baris Grooming/Penitipan, kategori Produk/Lainnya, item dan kuantitas, subtotal, DP/pembayaran sebagian, sisa tagihan, penyimpanan lokal dan pembayaran lanjutan.
- Riwayat/detail transaksi dan nota.
- Customer/kucing dan riwayat layanan. Layar awal menyediakan daftar customer, pemilihan customer, tambah customer, tambah kucing, dan tampilan kucing yang difilter berdasarkan customer terpilih. State customer/kucing dibagikan dengan layar Transaksi Baru; transaksi dapat memilih customer dan kucing terdaftar, dan draft Grooming/Penitipan meminta pilihan kucing.
- Kalender check-in/check-out VIP/Normal.
- Produk/stok dengan product_id berbeda meskipun nama sama.
- Absensi, upah tetap harian, alokasi pickup, pengambilan upah, saldo kekurangan.
- Pengeluaran dengan bukti dan persetujuan Admin.
- Laporan harian/bulanan/tahunan, arus kas, laba-rugi dan modal.
- Pengaturan tarif, HPP, pembayaran, profil, pengguna, backup/restore.

## Arsitektur target
- `presentation/`: Compose screens, components, navigation, UI state.
- `domain/`: entities, rules, use cases, validation.
- `data/`: Room entities/DAO, repositories, local files, backup.
- Perhitungan HPP, hari tagihan, saldo upah, dan hak akses wajib berada di domain/use case, bukan composable.
- Fondasi Room untuk customer/kucing dan transaksi sudah dibuat: entity, foreign key, DAO, database singleton, migrasi v1→v2, repository, observasi Flow, penyimpanan bill atomik, snapshot identitas/item, dan ledger pembayaran terpisah. Build dan pengujian perangkat masih menunggu verifikasi.

## Hak akses
- Admin: pengaturan, master data/harga, laporan finansial, approval pengeluaran, backup/restore, akun.
- Kasir: transaksi, pembayaran, customer/kucing, nota, pengajuan pengeluaran dengan bukti. Tidak boleh menyetujui pengeluaran atau melihat laporan keuangan Admin.

## Status
- Project Gradle Android dan Activity Compose tersedia. Dashboard, layar Data (customer/kucing), layar transaksi gabungan, riwayat hingga 10 transaksi, detail transaksi, dan form pembayaran lanjutan telah dibuat.
- Customer/kucing tersimpan di Room. Room v2 menyimpan header transaksi, detail item, dan pembayaran sebagai tabel terpisah. Header/detail menyimpan snapshot customer, kucing, nama item, dan harga agar histori tidak berubah ketika master data berubah.
- Bill dan pembayaran awal disimpan dalam satu transaksi database atomik. Pembayaran lanjutan dicatat terpisah dan memperbarui status UNPAID/PARTIAL/PAID.
- Satu bill mendukung beberapa kucing: setiap baris Grooming/Penitipan memiliki relasi cat_id sendiri. Mengganti customer membersihkan draft item untuk mencegah relasi silang.
- Belum diimplementasikan: login, sesi dan otorisasi Admin/Kasir, master tarif/HPP, inventori, penitipan/check-in/out, refund/pembatalan dengan approval, upah, pengeluaran, laporan, printer, PDF, backup/restore.
- Build Android sedang diverifikasi melalui GitHub Actions. Build sukses belum boleh diklaim sampai job assembleDebug selesai. Uji migrasi database dan perangkat nyata tetap wajib.


## Implementasi penyimpanan transaksi — tahap awal
- Database Room dinaikkan ke versi 2 dengan migrasi 1→2 yang membuat tabel transaksi, detail item, dan pembayaran.
- Header transaksi menyimpan kode transaksi unik, customer_id, snapshot nama/telepon customer, waktu, subtotal, total, dan status pembayaran.
- Detail item menyimpan kategori, snapshot nama item, kuantitas, snapshot harga satuan/total baris, serta relasi kucing opsional dan snapshot nama kucing.
- Pembayaran disimpan sebagai baris terpisah per penerimaan, dengan nominal, metode, waktu, referensi, dan pencatat opsional.
- Penyimpanan header + seluruh detail + pembayaran awal dilakukan dalam satu transaksi Room atomik.
- Pembayaran lanjutan memiliki operasi ledger terpisah yang memperbarui status UNPAID/PARTIAL/PAID secara atomik dan menolak pembayaran yang melebihi sisa tagihan.
- Tombol Transaksi Baru kini menyimpan bill dan pembayaran awal (jika nominal lebih dari nol) ke database lokal. Draft dibersihkan setelah penyimpanan berhasil.
- Refund, edit/cancel dengan persetujuan Admin, otorisasi pengguna, snapshot tarif/HPP, dan integrasi inventory belum tersedia.
- Migrasi dan build masih harus diverifikasi melalui Gradle/KSP dan pengujian database sebelum dianggap aman untuk data produksi.


### Verifikasi build
Workflow GitHub Actions telah diperbaiki agar memakai Android SDK Manager dari lokasi SDK yang tersedia dan menginstal platform Android 36/build-tools 36.0.0. Run terbaru masih berjalan; hasil assembleDebug, KSP, dan migrasi Room belum boleh dinyatakan lulus.


### Riwayat transaksi — tampilan awal
- Layar Transaksi menampilkan hingga 10 transaksi terbaru dari Flow Room, termasuk kode transaksi, snapshot nama customer, waktu, total, dan status pembayaran.
- Layar detail, rincian pembayaran, dan pencatatan pembayaran lanjutan sudah tersedia. Refund dan pembatalan dengan persetujuan Admin belum tersedia.
- Pemilihan kucing dilakukan per baris Grooming/Penitipan sehingga satu bill dapat memuat beberapa kucing milik customer yang sama.


### Detail transaksi dan pembayaran lanjutan — UI awal
- Setiap baris riwayat transaksi memiliki akses ke detail bill.
- Detail menampilkan snapshot customer, item, kategori, kuantitas, harga, jumlah, snapshot kucing, riwayat penerimaan pembayaran, total diterima, dan sisa tagihan.
- Pembayaran lanjutan dapat dicatat dari detail transaksi dengan metode Tunai/Transfer/QRIS. Repository memvalidasi nominal terhadap sisa tagihan dan menyimpan pembayaran sebagai catatan terpisah.
- Refund, pembatalan, approval Admin, bukti transfer, referensi pembayaran wajib, dan identitas kasir masih belum diimplementasikan.


### Dukungan beberapa kucing dalam satu bill
- Setiap baris Grooming/Penitipan kini menyimpan pilihan cat_id masing-masing, bukan memakai satu kucing global untuk seluruh bill.
- Satu bill dapat memuat layanan untuk beberapa kucing milik customer yang sama.
- Customer harus dipilih sebelum item layanan; mengganti customer akan membersihkan draft item agar relasi kucing dari customer sebelumnya tidak terbawa.
- Repository tetap memvalidasi bahwa setiap cat_id benar-benar milik customer transaksi.


### Referensi pembayaran
- Form pembayaran awal dan pembayaran lanjutan menyediakan kolom referensi opsional.
- Referensi tersimpan pada baris pembayaran dan ditampilkan pada detail transaksi bila terisi.
- Kolom ini belum menggantikan bukti transfer atau verifikasi QRIS. Identitas pencatat akan diisi setelah autentikasi pengguna tersedia.
