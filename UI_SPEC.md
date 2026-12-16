# Kerangka UI POS Luckybathgrooming

Status: fondasi UI dan layar draft transaksi gabungan sedang dibangun pada branch `feature/android-ui-foundation`.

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
- Transaksi gabungan: input customer/kucing, kategori Grooming/Penitipan/Produk/Lainnya, item dan kuantitas, subtotal, metode pembayaran draft, DP/pembayaran sebagian, sisa/kelebihan tagihan.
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
- Fondasi Room untuk customer/kucing sudah dibuat dan dihubungkan ke Compose UI: entity, foreign key, DAO, database singleton, repository, observasi Flow, serta operasi tambah customer/kucing melalui coroutine. Data customer/kucing kini dimaksudkan persisten di database lokal. Build dan pengujian tetap belum diverifikasi.

## Hak akses
- Admin: pengaturan, master data/harga, laporan finansial, approval pengeluaran, backup/restore, akun.
- Kasir: transaksi, pembayaran, customer/kucing, nota, pengajuan pengeluaran dengan bukti. Tidak boleh menyetujui pengeluaran atau melihat laporan keuangan Admin.

## Status
- Project Gradle Android dan Activity Compose tersedia.
- Dashboard dan layar draft transaksi gabungan telah dibuat. Layar Customer & Kucing menggunakan Room untuk tambah/pilih customer, tambah kucing, dan relasi customer_id. Tab Transaksi membaca customer/kucing yang sama dari database lokal. Draft transaksi dan pembayaran masih sementara di memori. Validasi draft mencakup customer, kucing untuk Grooming/Penitipan, item, kuantitas, harga, subtotal, pembayaran, sisa dan kelebihan bayar.
- Draft transaksi dan pembayaran belum disimpan ke database. Data customer/kucing sudah memakai Room, tetapi integrasi ini belum diverifikasi melalui build dan pengujian perangkat.
- Database Room untuk customer/kucing sudah dihubungkan ke UI, tetapi belum diverifikasi melalui build. Autentikasi, transaksi nyata, role enforcement, printer, PDF, backup dan laporan belum diimplementasikan.
- Build Android dan uji perangkat masih wajib dilakukan.


## Implementasi penyimpanan transaksi — tahap awal
- Database Room dinaikkan ke versi 2 dengan migrasi 1→2 yang membuat tabel transaksi, detail item, dan pembayaran.
- Header transaksi menyimpan kode transaksi unik, customer_id, snapshot nama/telepon customer, waktu, subtotal, total, dan status pembayaran.
- Detail item menyimpan kategori, snapshot nama item, kuantitas, snapshot harga satuan/total baris, serta relasi kucing opsional dan snapshot nama kucing.
- Pembayaran disimpan sebagai baris terpisah per penerimaan, dengan nominal, metode, waktu, referensi, dan pencatat opsional.
- Penyimpanan header + seluruh detail + pembayaran awal dilakukan dalam satu transaksi Room atomik.
- Pembayaran lanjutan memiliki operasi ledger terpisah yang memperbarui status UNPAID/PARTIAL/PAID secara atomik dan menolak pembayaran yang melebihi sisa tagihan.
- Tombol Transaksi Baru kini menyimpan bill dan pembayaran awal (jika nominal lebih dari nol) ke database lokal. Draft dibersihkan setelah penyimpanan berhasil.
- Belum ada layar riwayat/detail transaksi, refund, edit/cancel dengan persetujuan Admin, otorisasi pengguna, snapshot tarif/HPP, atau integrasi inventory.
- Migrasi dan build masih harus diverifikasi melalui Gradle/KSP dan pengujian database sebelum dianggap aman untuk data produksi.


### Verifikasi build
Workflow GitHub Actions untuk assemble debug telah ditambahkan. Belum ada workflow run yang dapat diverifikasi untuk branch ini; build, KSP, dan migrasi Room tetap berstatus belum teruji.


### Riwayat transaksi — tampilan awal
- Layar Transaksi menampilkan hingga 10 transaksi terbaru dari Flow Room, termasuk kode transaksi, snapshot nama customer, waktu, total, dan status pembayaran.
- Layar detail transaksi, rincian pembayaran, pencatatan pembayaran lanjutan dari UI, refund, dan pembatalan belum tersedia.
- Pemilihan kucing pada form saat ini masih satu kucing aktif untuk seluruh item layanan terkait; pemilihan beberapa kucing per bill masih perlu diselesaikan.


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
