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
- Grooming: Admin mengatur persentase HPP satu kali melalui menu Pengaturan HPP. Sistem menghitung HPP otomatis pada jasa grooming di transaksi baru (bukan add-on). Perubahan persentase oleh Admin hanya berlaku untuk transaksi setelah perubahan; transaksi lama mempertahankan snapshot HPP. Angka 30%/70% dari workbook hanya referensi historis, bukan nilai aktif otomatis.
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
- **Kasir:** masuk menggunakan akun individual dengan nama pengguna masing-masing. Kasir boleh membuat/menjalankan transaksi, memilih item grooming/penitipan/lainnya, menerima dan mencatat pembayaran, melihat/mencetak nota, serta menambahkan data customer dan kucing. Kasir tidak boleh mengubah pengaturan admin, master data/harga, laporan pendapatan/laba-rugi dan laporan bulanan/tahunan, backup/restore, atau akun/hak akses pengguna lain. Kasir boleh membuka serta menginput catatan pengeluaran harian untuk diperiksa Admin.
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


## Pedoman operasional dan aturan harga (keputusan pemilik)
### Customer dan kucing
- Data customer dan kucing saling terhubung dengan relasi satu-ke-banyak: satu customer dapat memiliki beberapa kucing; setiap cat record terhubung ke satu customer.
- Kasir boleh menambahkan data customer dan kucing. Saat customer dipilih, aplikasi menampilkan kucing-kucing milik customer tersebut; transaksi dapat memilih satu atau beberapa kucing.
- Riwayat grooming dan penitipan ditautkan ke customer serta kucing yang relevan. Item umum/produk boleh tidak memiliki cat_id.

### Hak akses kasir
- Kasir memakai akun individual dengan username masing-masing.
- Kasir boleh membuat/menjalankan transaksi gabungan, memilih item grooming/penitipan/lainnya, menerima dan mencatat pembayaran, melihat/mencetak nota, serta menambahkan customer dan kucing.
- Kasir tidak boleh mengubah pengaturan admin, master data atau harga, laporan administratif, backup/restore, maupun akun/hak akses pengguna lain.
- Identitas kasir dicatat pada transaksi dan setiap catatan pembayaran. Hak akses wajib diperiksa pada lapisan domain, bukan hanya menyembunyikan menu.

### Harga dan konfigurasi Admin
- Admin menetapkan dan mengelola seluruh tarif/harga: grooming, persentase HPP melalui menu Pengaturan HPP, penitipan VIP/Normal, ongkos kirim/biaya tambahan, produk lainnya, serta layanan lainnya. Persentase HPP aktif diterapkan otomatis oleh sistem pada transaksi grooming baru.
- Admin menentukan kode item, nama/deskripsi, satuan, harga, dan status aktif/nonaktif.
- Kasir hanya memilih item aktif dari daftar; kasir tidak menentukan atau mengubah harga master.
- Transaksi menyimpan snapshot item, kode, satuan, kuantitas, harga satuan, persentase dan nominal HPP yang berlaku, diskon/biaya, dan jumlah saat transaksi dibuat. Perubahan master atau Pengaturan HPP tidak boleh mengubah transaksi atau nota historis.

### Kalender penitipan, pembayaran, dan penyesuaian
- Durasi penitipan dimulai dari timestamp check-in yang dicatat. Setiap 24 jam penuh dihitung satu hari tagihan; sisa durasi 6 jam atau lebih (termasuk tepat 6 jam) menambah satu hari tagihan, sedangkan sisa kurang dari 6 jam tidak menambah hari.
- Jumlah kamar dan kapasitas per tipe kamar dapat dikonfigurasi Admin.
- Admin mengatur metode pembayaran yang tersedia: cash, transfer bank, dan QRIS, termasuk detail tujuan transfer dan konfigurasi QRIS yang diperlukan.
- Satu transaksi mendukung DP, pembayaran lanjutan/pelunasan, dan kombinasi beberapa metode pembayaran. Sistem menghitung total dibayar, sisa, dan status secara otomatis.
- DP dan pelunasan dicatat sebagai entri pembayaran terpisah. Kasir hanya boleh memproses pembatalan/refund setelah persetujuan Admin; catat pemohon/pelaksana, approver, alasan, nominal, waktu, metode/referensi, dan jangan menghapus jejak pembayaran.
- Jika tanggal penitipan berubah setelah DP/pembayaran, sistem menghitung ulang biaya; seluruh perlakuan atas kelebihan pembayaran ditentukan Admin berdasarkan kondisi transaksi. Tidak ada kredit/refund otomatis; keputusan dan alasan wajib diaudit.
- Admin dapat mengatur tarif upah dan aturan alokasi pekerja serta profil usaha (nama, alamat, telepon, email, nomor rekening bank). Nilai privat disimpan lokal dan tidak dimasukkan ke repository.


## Laporan keuangan dan pengeluaran Admin
- Admin memiliki laporan harian, bulanan, dan tahunan yang memuat pendapatan, HPP/biaya langsung, beban operasional, laba/rugi, penerimaan pembayaran, pengeluaran kas, dan rincian sumber.
- Kasir dapat menginput pengeluaran harian dengan bukti/referensi; catatan menunggu pemeriksaan Admin. Admin memeriksa keabsahan dan menyetujui/menolak dengan alasan. Hanya catatan disetujui masuk laporan final.
- Admin dapat memasukkan pengeluaran/penggunaan dana dengan tanggal, kategori, uraian, nominal, sumber/metode dana, dan identitas pencatat.
- Modal awal/tambahan serta penggunaan/alokasi/penarikan modal dicatat terpisah dari pendapatan dan beban. Setoran modal bukan pendapatan; penggunaan dana tidak otomatis menjadi beban.
- Pengeluaran diklasifikasikan sebagai biaya operasional, biaya langsung/HPP, persediaan, aset/peralatan, atau perpindahan dana untuk mencegah laba-rugi keliru dan pencatatan ganda.
- Laporan laba-rugi, pendapatan, saldo keuangan menyeluruh, serta laporan bulanan/tahunan hanya tersedia untuk Admin. Kasir hanya dapat membuka dan menginput pengeluaran harian yang menunggu pemeriksaan Admin. Data disimpan lokal dan offline.
- Dasar pengakuan pendapatan/biaya untuk DP, pembayaran bertahap, dan penitipan lintas periode masih memerlukan keputusan sebelum akuntansi final diterapkan.

## Dasar pendapatan, modal, dan bukti pengeluaran
- Pendapatan diakui saat uang diterima (basis kas). DP, pembayaran sebagian, dan pelunasan dicatat pada tanggal penerimaan masing-masing; tagihan yang belum dibayar ditampilkan terpisah.
- Refund yang benar-benar dibayar dicatat sebagai pengurang penerimaan dan arus kas keluar, tertaut ke pembayaran asal.
- Admin mencatat modal awal, tambahan, dan penarikan. Saldo modal berjalan dihitung dari modal awal + tambahan - penarikan; modal bukan pendapatan atau beban usaha.
- Bukti pengeluaran Kasir wajib dilampirkan sebelum pengajuan dapat dikirim ke Admin. Lampiran disimpan lokal, terkait dengan catatan, dan disertakan dalam backup/restore.
- Laporan penerimaan, tagihan, arus kas, modal, dan laba/rugi ditampilkan terpisah. Perlakuan HPP/biaya langsung serta persediaan/aset harus konsisten dan ditetapkan sebelum implementasi laporan final.

## Alokasi dana dan kendali penggunaan Kasir
- Setiap penerimaan langsung dicatat. Admin menetapkan alokasi dana berdasarkan tujuan, batas nominal, sumber, periode, dan petugas.
- Kasir hanya boleh menggunakan dana yang telah dialokasikan dan disetujui Admin. Sistem membatasi penggunaan hingga sisa alokasi dan menolak penggunaan tanpa alokasi aktif.
- Setiap realisasi wajib dicatat serta dilengkapi bukti sebelum dikirim untuk pemeriksaan. Persetujuan alokasi bukan pengesahan otomatis; Admin tetap memeriksa dan menyetujui/menolak realisasi.
- Nilai alokasi, realisasi, sisa dana, perubahan, dan keputusan Admin harus dapat ditelusuri melalui audit trail.


## Pengaturan Admin, QRIS, autentikasi, dan laporan
- Admin dapat mengubah tarif grooming, penitipan VIP/Normal, sumber dana alokasi Kasir, serta kebijakan DP hangus/pembatalan/penalti kapan saja. Perubahan berlaku untuk transaksi/reservasi baru; data lama menyimpan snapshot konfigurasi.
- Admin mengunggah gambar QRIS yang disimpan lokal. Kasir dapat menampilkannya tanpa internet; pembayaran hanya dicatat setelah ada konfirmasi pembayaran.
- Login lokal menggunakan ID dan password. Password disimpan dalam bentuk hash aman, bukan teks biasa.
- Laporan harian, bulanan, dan tahunan dapat diekspor ke PDF secara offline. Laporan keuangan lengkap hanya dapat diakses/diekspor Admin.
- Uji printer Bluetooth 58/80 mm dan acceptance testing end-to-end ditunda ke tahap pengujian yang ditetapkan roadmap; tetap wajib sebelum rilis.
