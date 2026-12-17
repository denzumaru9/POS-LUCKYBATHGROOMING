# Spesifikasi UI/UX LuckyPet POS Android POS — Acuan Implementasi

Status: spesifikasi resmi UI/UX, 22 halaman, navigasi 4 menu, 3 role, Compact POS UI.
Branch acuan: `feature/android-ui-foundation`
Mode aplikasi: Android native, offline-only.
Tujuan: UI sederhana, ringkas, profesional, hemat ruang layar HP, mengurangi halaman/langkah, menyesuaikan role, dan mempertahankan aturan bisnis/database.

## Prinsip desain
- Mobile-first; form satu kolom; navigasi utama Bottom Navigation; header ringkas.
- Header 48–56 dp, Text Field 48–56 dp, tombol utama sekitar 48 dp, spacing 8–12 dp, font isi 14–16 sp.
- Warna utama biru, putih, abu-abu; aksesibel dan terbaca.
- Minim card besar/dekorasi/grafik; info penting lebih dahulu; fungsi tambahan di Lainnya.
- Gunakan ikon konsisten dan gabungkan halaman berulang jika alur tetap jelas.
- Dropdown konsisten: pilihan sedikit/static memakai dropdown biasa; data panjang memakai searchable AutoComplete; nilai pilihan dari data/config valid; tetap divalidasi.

## Navigasi utama
1. Dashboard
2. Transaksi
3. Customer
4. Lainnya

Lainnya: Kalender Penitipan, Riwayat Transaksi, Kas dan Keuangan, Pengupahan, Laporan, Pengaturan, Backup dan Restore, Profil dan Logout. Menu/aksi harus role-aware dan otorisasi harus ditegakkan pada fungsi/repository/domain, bukan hanya menyembunyikan UI.

## Spesifikasi layar
1. **Splash** — logo/nama LuckyPet POS, pemeriksaan database lokal dan sesi, arah otomatis ke Login atau Dashboard.
2. **Login** — username, password, tampil/sembunyikan password, Masuk, versi aplikasi; autentikasi lokal.
3. **Dashboard** — ringkas: omzet sesuai role, jumlah transaksi/grooming/kucing penitipan, piutang, Transaksi Baru, Check-in. Dashboard Karyawan hanya kehadiran.
4. **Customer & Kucing** — search, tambah customer, daftar customer, telepon, jumlah kucing, detail; gabungkan alur customer/kucing.
5. **Tambah/Edit Customer** — nama, telepon, alamat, catatan; Simpan/Batal.
6. **Tambah/Edit Kucing** — customer pemilik, nama, ras, jenis kelamin, usia/tanggal lahir, catatan kondisi/perawatan; Simpan Kucing/Batal. Customer harus ada lebih dulu.
7. **Transaksi Baru** — pilih customer, pilih kucing, tambah Grooming, Penitipan, Produk/Item Lain, ringkasan, pembayaran. Satu bill dapat menggabungkan semuanya.
8. **Tambah Grooming** — kucing, jenis layanan, harga, jumlah, catatan. HPP Admin-configured; Kasir tidak dapat mengubah HPP.
9. **Tambah Penitipan** — kucing, kamar VIP/Normal, waktu check-in, tarif, catatan. Durasi dimulai dari waktu check-in yang tercatat; aturan 24 jam mengikuti business rules.
10. **Tambah Produk/Item Lain** — nama/item, harga, jumlah, subtotal; jika stok aktif, validasi stok sebelum simpan.
11. **Ringkasan Bill** — customer, kucing, item/layanan, harga, jumlah, subtotal, total, pembayaran sebelumnya, sisa; Edit Item/Lanjut Bayar.
12. **Pembayaran** — total, dibayar, sisa, nominal, Tunai/Transfer, catatan; Bayar/Simpan DP/Batal. Tidak boleh melebihi sisa.
13. **Struk** — logo, nomor, tanggal, customer/kucing, item, total, pembayaran, sisa, metode; Cetak/Bagikan/Selesai.
14. **Riwayat Transaksi** — search, filter tanggal/status/jenis layanan, nomor bill, customer, total, status; detail item, pembayaran, perubahan.
15. **Kalender Penitipan** — check-in/out, kamar VIP/Normal terisi; sediakan tampilan daftar operasional.
16. **Check-in/Check-out** — customer, kucing, kamar, timestamp check-in/out, durasi, tarif, total; Check-in/Check-out/Perpanjang.
17. **Kas & Keuangan** — kas masuk/keluar, pembayaran transaksi, pengeluaran operasional, saldo, riwayat; Kas Masuk/Kas Keluar.
18. **Pengupahan** — karyawan, tanggal kerja, jumlah grooming, hak upah harian, total upah, pembayaran, saldo kekurangan carry-forward. Kekurangan tidak reset pergantian hari; nominal upah Admin.
19. **Laporan** — omzet, grooming, penitipan, produk, pembayaran, kas, upah, piutang, laba/rugi; filter hari/minggu/bulan/rentang; ringkas dengan detail.
20. **Pengaturan Admin** — data usaha, user/role, tarif grooming, HPP, tarif VIP/Normal, produk/stok, karyawan, kas, backup, keamanan.
21. **Backup/Restore** — backup database, waktu terakhir, lokasi file, restore, verifikasi. Restore wajib konfirmasi dan perlindungan data.
22. **Profil/Logout** — nama, role, versi, logout.

## Role dan hak akses
### Admin
Akses penuh sesuai sistem: dashboard, customer/kucing, transaksi/pembayaran, check-in/out, riwayat, refund/cancel dengan approval/audit, tarif/HPP, upah, laporan keuangan, kas, user/role, backup/restore.
### Kasir
Operasional: dashboard, customer/kucing, transaksi, pembayaran, check-in/out, riwayat, absensi karyawan jika diizinkan. Tidak boleh mengubah HPP/tarif terkunci, pengaturan, backup/restore, atau laporan sensitif tanpa izin. Refund/cancel harus melalui persetujuan Admin.
### Karyawan
Login, dashboard kehadiran, absensi, ringkasan hadir, profil, logout. Tidak boleh mengakses transaksi, customer/kucing, pembayaran, kas, laporan keuangan, tarif/HPP, pengupahan Admin, backup/restore.

## Dashboard dan absensi Karyawan
Dashboard: nama, tanggal, status hadir, Absen Masuk, total hari hadir, status bulan ini. Bottom nav: Beranda, Absen, Profil.
Absensi: nama, tanggal, waktu, status, Absen Masuk. Timestamp menjadi dasar hak upah harian. Admin dapat melihat rekap. Tidak menambah absen pulang, aturan terlambat, atau potongan upah tanpa keputusan eksplisit. Karyawan tidak dapat mengubah nominal upah atau catatan hadir.

## Standar Dropdown
1. Customer Pemilik pada form Kucing: searchable AutoComplete.
2. Customer pada Transaksi Baru: searchable AutoComplete.
3. Kucing pada transaksi: hanya kucing milik customer terpilih.
4. Produk: searchable Dropdown bila daftar banyak.
5. Jenis Grooming: Dropdown.
6. Kamar: VIP/Normal Dropdown.
7. Metode pembayaran: Tunai/Transfer Dropdown.
8. Status pembayaran riwayat: Dropdown.
9. Jenis layanan filter riwayat: Dropdown.
10. Periode laporan: Dropdown.
11. Jenis kelamin kucing: Radio atau Dropdown ringkas/konsisten.
12. User Role Admin: Admin/Kasir/Karyawan Dropdown.
Dropdown tertutup saat idle; data pilihan valid; validasi tetap berjalan; customer/kucing menjaga relasi.

## Komponen
Text/Number/Password Field, Text Area, Dropdown/Spinner, AutoComplete, Checkbox, Radio, Switch, Date Picker, Search Bar, Segmented Button, Modal Dialog, Card seperlunya, Tab, Bottom Navigation, FAB, Icon Button, Filled/Outlined/Text Button. Pilih komponen paling sederhana yang mendukung tugas.

## Aturan implementasi
- Audit UI sebelum perubahan; gunakan komponen yang ada.
- Pertahankan database, business rules, transaksi historis, offline-only, dan fungsi yang sudah berjalan.
- Jangan membuat ulang fungsi atau menghapus fitur tanpa alasan teknis.
- Tidak mengubah aturan bisnis tanpa persetujuan eksplisit.
- Otorisasi wajib pada fungsi internal/repository/domain, bukan UI saja.
- Customer wajib terkait dengan Kucing.
- Jangan menambahkan dependensi berat tanpa kebutuhan.
- Kelompokkan perubahan UI; hindari build APK penuh setiap perubahan kecil; lakukan fast checks/unit tests saat iterasi dan build APK pada checkpoint/final.
- Jangan menyatakan fitur selesai tanpa implementasi dan test terverifikasi.

## Acceptance criteria
1. Dashboard ringkas dan efektif.
2. Navigasi mudah.
3. Form hemat ruang.
4. Transaksi terpadu.
5. Customer wajib terhubung ke Kucing.
6. Pembayaran/tagihan tervalidasi.
7. Admin punya akses sesuai izin.
8. Kasir terbatas pada operasional.
9. Karyawan hanya absen/profil/dashboard terkait.
10. Absensi dapat menjadi dasar upah harian.
11. UI nyaman pada layar Android.
12. Business rules dan database tidak berubah.
13. Fungsi yang dibuat telah diuji.
14. APK final berjalan offline.

## Status audit awal (2026-12-17)
- Bottom navigation 4 item sudah ada, tetapi item ketiga masih bernama Data.
- Dashboard saat ini memakai kartu menu besar dan status offline placeholder, belum KPI operasional.
- Customer/kucing dan transaksi gabungan sudah memiliki fondasi Room/repository; relasi customer-cat ditegakkan.
- Riwayat, detail bill, dan pembayaran lanjutan sudah ada.
- Login/session/role/authorization belum tersedia.
- Kalender, kas, upah, laporan, pengaturan, backup/restore masih placeholder atau belum ada.
- UI Compact POS final dan role-based navigation belum selesai.
- CI build bukan bukti runtime acceptance di perangkat.
