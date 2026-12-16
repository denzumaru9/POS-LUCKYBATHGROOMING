# Aturan Kerja — POS Luckybathgrooming

## 1. Sumber kebenaran
1. Workbook `RINCIAN LAPORAN JUNI.xlsx` adalah sumber proses bisnis awal.
2. Enam lembar: ORDER GROOMING, ORDER PENITIPAN, RINCIAN KEUANGAN, HARIAN, KALENDER JADWAL, UPAH KERJA PENITIPAN.
3. Bedakan fakta workbook, keputusan pemilik, rekomendasi teknis, dan hal yang belum diketahui.
4. Jangan mengarang tarif atau menganggap angka historis masih berlaku.
5. Jika formula/angka bertentangan, catat konflik dan minta keputusan.

## 2. Ketentuan bisnis yang diputuskan
- Grooming: HPP 30%, income 70%.
- Penitipan: tarif berbeda menurut tipe kamar VIP/Normal.
- Satu transaksi dapat memuat gabungan item grooming, penitipan, dan transaksi lainnya.
- Operasional aplikasi: offline-only.
- Harga layanan workbook hanya referensi historis dan harus dapat dikonfigurasi.
- Tarif pekerja Rp5.000/ekor adalah referensi workbook, belum dianggap tarif aktif.

## 3. Pengguna dan hak akses
1. Aplikasi memiliki minimal dua peran: Admin dan Kasir.
2. Admin memiliki hak akses penuh untuk mengatur seluruh aplikasi, termasuk master data, layanan/harga, akun pengguna, laporan, keuangan, pengaturan, printer, serta backup/restore.
3. Setiap kasir menggunakan akun bernama masing-masing; akun kasir tidak boleh dipakai bersama jika aktivitas perlu ditelusuri per orang.
4. Kasir hanya dapat mengakses fungsi operasional transaksi: membuat/mengelola transaksi sesuai alur kasir, menerima/mencatat pembayaran, serta melihat dan mencetak nota transaksi.
5. Kasir tidak boleh mengakses atau mengubah pengaturan admin, master data sistem, manajemen pengguna, konfigurasi aplikasi, laporan/keuangan administratif, atau backup/restore.
6. Setiap transaksi dan pembayaran harus menyimpan identitas akun kasir yang menjalankannya.
7. Admin mengelola pembuatan, perubahan akses, penonaktifan, dan pemulihan akses akun kasir.
8. Hak akses diperiksa pada lapisan aplikasi/domain, bukan hanya dengan menyembunyikan tombol di UI.

## 4. Arsitektur
1. Fungsi utama harus berjalan tanpa internet.
2. Jangan menambah server/cloud/sinkronisasi online tanpa persetujuan.
3. Database utama lokal menggunakan Room/SQLite.
4. Backup lokal dan restore wajib tersedia.
5. Jangan menyimpan transaksi hanya di memori.
6. Nilai uang disimpan sebagai integer rupiah.
7. Tanggal/waktu ditangani konsisten.
8. Perhitungan bisnis berada di domain layer, bukan tersebar di UI.
9. Modul cetak harus terpisah dari logika transaksi melalui abstraksi printer.
10. Koneksi printer tidak boleh menjadi syarat menyimpan transaksi atau pembayaran.
11. Cetak nota/bill harus tetap tersedia secara offline untuk printer yang terhubung secara lokal.
12. Sediakan jalur alternatif PDF/simpan/bagikan jika printer tidak tersedia.

## 5. Model transaksi gabungan
1. Gunakan satu transaksi induk dengan nomor transaksi unik; transaksi dapat memuat satu atau lebih item.
2. Item dalam transaksi dapat berasal dari kategori grooming, penitipan, dan lainnya, termasuk kombinasi beberapa kategori sekaligus.
3. Setiap item menyimpan kategori, deskripsi/rincian, kuantitas, harga satuan, subtotal, diskon bila ada, dan snapshot nilainya.
4. Satu transaksi induk memiliki satu ringkasan total tagihan dan satu riwayat pembayaran; nota/bill menampilkan seluruh item secara terperinci.
5. Item penitipan tetap memiliki relasi operasional sendiri untuk reservasi, jadwal, check-in, checkout, tipe kamar, dan okupansi; penggabungan tagihan tidak menghapus alur tersebut.
6. Item grooming tetap menyimpan rincian kucing, layanan/treatment, serta dasar perhitungan HPP/income.
7. Item kategori lainnya dapat berupa produk atau jasa di luar grooming/penitipan; catat nama/deskripsi, kuantitas, dan harga yang diberikan pengguna. Jangan mengasumsikan tarif atau perlakuan HPP yang belum disepakati.
8. Laporan keuangan harus dapat mengelompokkan nilai berdasarkan kategori item tanpa menggandakan pembayaran atau pendapatan.

## 6. Integritas data dan keuangan
1. Nomor transaksi unik.
2. Penyimpanan transaksi, detail, dan pembayaran harus atomik.
3. Pembayaran parsial memiliki riwayat.
4. Hindari pencatatan ganda antara transaksi dan buku kas.
5. Jangan menghapus transaksi keuangan terposting tanpa jejak; gunakan reversal dan audit log.
6. Rumus diuji dengan nilai normal, batas, dan kosong.
7. Tampilkan total, sudah dibayar, dan sisa secara terpisah.
8. Nota lama harus mempertahankan snapshot rincian, harga, dan total saat transaksi dibuat; perubahan harga master tidak boleh mengubah nota historis.
9. Cetak ulang nota harus mengambil data transaksi tersimpan, bukan menghitung ulang menggunakan harga master terbaru.

## 7. Nota dan bill
1. Satu nota/bill gabungan diterbitkan untuk transaksi induk dan memuat seluruh item grooming, penitipan, serta lainnya. Untuk penitipan, tagihan berjalan dan tagihan final saat checkout tetap didukung.
2. `nota vanilla.pdf` yang diberikan pemilik menjadi referensi standar tata letak faktur. Header memuat logo/nama usaha, alamat, telepon, dan email; bagian pelanggan memuat nama customer dan nama kucing (mendukung lebih dari satu kucing); judul dokumen berupa faktur penjualan.
3. Tabel item mengikuti kolom: No, Kode, Nama, Satuan, Qty, Harga, Jumlah. Bagian ringkasan memuat subtotal, biaya tambahan seperti ongkos kirim bila ada, dan total.
4. Nomor/tanggal transaksi, diskon bila ada, rincian pembayaran, metode, sisa tagihan, dan status pembayaran ditampilkan bila tersedia/relevan. Jangan mengarang data yang tidak dimiliki.
5. Sediakan pratinjau sebelum cetak dan opsi cetak ulang.
6. Isi minimal mengikuti format faktur standar dan tetap memuat rincian transaksi serta informasi pembayaran yang tersedia.
7. Informasi yang belum tersedia tidak boleh direkayasa; tampilkan hanya data yang valid.
8. Sediakan format thermal 58/80 mm sesuai kemampuan printer dan PDF sebagai alternatif.
9. Printer thermal Bluetooth menjadi target dukungan utama; dukungan USB OTG atau Wi-Fi hanya ditambahkan setelah kompatibilitas perangkat/printer ditentukan.
10. Pengaturan printer harus memungkinkan pemilihan perangkat dan uji cetak.
11. Kegagalan cetak harus menampilkan alasan dan opsi mencoba lagi; jangan membuat transaksi atau pembayaran baru hanya karena cetak ulang.
12. Nota pembayaran berikutnya dapat diterbitkan sebagai bukti pembayaran tambahan tanpa mengubah nota transaksi awal.

## 8. Keamanan dan privasi
1. Terapkan autentikasi lokal dan hak akses sesuai peran Admin/Kasir.
2. Akun setiap kasir harus dapat diidentifikasi secara individual.
3. Jangan menaruh kredensial/token/data sensitif di repository.
4. Jangan mengumpulkan data pribadi berlebihan.
5. Backup dapat dipulihkan.
6. Penghapusan, pembatalan, restore, dan koreksi keuangan meminta konfirmasi.

## 9. Aturan pengerjaan asisten
1. Dahulukan blocker, dependensi, integritas database, rumus keuangan, dan acceptance criteria.
2. Kerjakan tugas independen paralel bila aman.
3. Jangan mengulang pemeriksaan yang masih valid.
4. Setelah satu tugas selesai, evaluasi pekerjaan aman berikutnya.
5. Jangan klaim implementasi, pengujian, commit, atau push berhasil tanpa bukti.
6. Laporkan blocker, dampak, dan langkah yang diperlukan.
7. Hindari perluasan scope dan kosmetik yang tidak mendukung tahap aktif.
8. Perubahan kode disertai pengujian relevan.
9. Jangan ubah aturan bisnis tanpa persetujuan pemilik.
10. Jangan lakukan tindakan berbayar, publikasi, distribusi APK, atau penghapusan data tanpa persetujuan eksplisit.

## 10. Definition of Done
Implementasi sesuai spesifikasi, pengujian relevan lulus, blocker kritis dilaporkan, dokumentasi diperbarui, perubahan tercatat di Git, dan status verifikasi dilaporkan.

## 11. Kebijakan offline
Offline-only berarti operasional tidak mengandalkan internet. Backup lokal bukan backup cloud; backup pada perangkat yang sama tetap berisiko jika perangkat hilang/rusak.
