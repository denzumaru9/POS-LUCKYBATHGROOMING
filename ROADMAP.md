# Roadmap Pengerjaan — POS Luckybathgrooming

Roadmap resmi terdiri dari Tahap 0–12. Tahapan dapat berjalan paralel jika aman, tetapi acceptance gate tetap harus dipenuhi.

## Tahap 0 — Inisialisasi dan spesifikasi
- Tetapkan ruang lingkup, aturan, command, dan struktur dokumentasi.
- Catat enam lembar Excel sebagai sumber proses bisnis.
- Pisahkan fakta workbook, keputusan pemilik, dan rekomendasi teknis.
- Hasil: README, ROADMAP, RULES, COMMANDS, daftar pertanyaan bisnis.

## Tahap 1 — Analisis proses bisnis dan validasi aturan
- Petakan alur grooming, penitipan, pembayaran, kas, laporan, kalender, dan upah.
- Validasi tarif VIP/Normal, aturan durasi 24 jam sejak check-in, layanan tambahan, pembayaran parsial, dan dasar HPP.
- Tetapkan alur Pengaturan HPP: Admin memasukkan persentase satu kali; sistem menerapkan otomatis pada jasa grooming untuk transaksi baru; perubahan berikutnya hanya berlaku ke transaksi setelah perubahan; snapshot HPP historis tidak berubah. HPP tidak berlaku pada add-on. Nilai 30% dari workbook hanya referensi historis.
- Konfirmasi tarif pekerja per ekor dan kebutuhan multi-kucing per transaksi.
- Tetapkan `nota vanilla.pdf` sebagai referensi format faktur standar: identitas/logo usaha, alamat, telepon, email, customer, nama kucing (bisa lebih dari satu), judul faktur, tabel No/Kode/Nama/Satuan/Qty/Harga/Jumlah, subtotal, biaya tambahan seperti ongkos kirim, dan total.
- Rincian pembayaran, metode, sisa, serta status pembayaran ditampilkan bila relevan.
- Hasil: spesifikasi bisnis tervalidasi dan kamus data.

## Tahap 2 — Fondasi Android
- Buat proyek Android Kotlin + Jetpack Compose.
- Tetapkan arsitektur berlapis: UI, domain/use cases, data/repository.
- Siapkan dependency injection, navigasi, tema, format Rupiah, dan penanganan error.
- Perangkat acuan utama: **vivo Y16** (profil acuan Android 12 / Funtouch OS 12, layar 6,51 inci HD+; varian RAM 3 GB/4 GB perlu diperhatikan).
- Konfigurasi proyek saat ini: minSdk 26, targetSdk 36, compileSdk 36. Android 12 memenuhi minimum SDK, tetapi kecocokan final harus dibuktikan pada perangkat fisik.
- Sesuaikan layout Compose untuk layar perangkat acuan dan jaga penggunaan memori agar wajar pada varian RAM rendah.
- Navigasi root menangani tombol Back sistem: menutup modul aktif terlebih dahulu, lalu kembali dari tab sekunder ke Beranda; handler nonaktif di Beranda agar perilaku keluar aplikasi bawaan tetap berlaku. Implementasi source ada di `MainActivity.kt`; belum diverifikasi pada perangkat.
- Dashboard role KARYAWAN tidak lagi membuka Flow ringkasan transaksi/keuangan Room; role tersebut hanya menerima ringkasan nol dan label terbatas. Ini mencegah pengambilan data finansial yang tidak ditampilkan.
- Abstraksi `InvoicePrinter` dan implementasi `AndroidPrintFrameworkPrinter` telah dibuat agar layar transaksi tidak bergantung pada merek/model printer. Pemilihan printer dilakukan lewat dialog print service Android.
- Sebelum perintah cetak, dialog pratinjau faktur menampilkan profil usaha, customer, nomor/tanggal, item dan kucing terkait, pembayaran, refund, serta sisa tagihan. Pengguna harus memilih Lanjut cetak; penyimpanan PDF tetap tersedia terpisah.
- Hasil: aplikasi dapat dibangun, dipasang, dibuka, dan menjalankan alur dasar pada vivo Y16; keberhasilan build saja tidak memenuhi hasil tahap.

## Tahap 3 — Database lokal dan keamanan
- Implementasikan Room/SQLite dan skema awal.
- Entitas: users, customers, cats, services, rooms, transactions/orders, transaction_items, payments, expenses, employees, wages, settings, audit_logs.
- Satu transaksi induk dapat memuat beberapa item dengan kategori grooming, penitipan, dan lainnya; setiap item menyimpan kategori, deskripsi, kuantitas, harga, subtotal, serta relasi operasional yang diperlukan.
- Pembayaran, nomor transaksi, dan total tagihan berada pada transaksi induk; item penitipan tetap terhubung ke data reservasi/check-in/checkout dan kalender.
- Simpan snapshot nama layanan, harga, jumlah, diskon, total, dan rincian pembayaran pada transaksi agar nota lama tidak berubah ketika master harga diedit.
- Terapkan transaksi database atomik, validasi, migrasi skema, dan indeks.
- Implementasikan login lokal dengan akun bernama untuk setiap pengguna dan kontrol hak akses berbasis peran.
- Admin memiliki akses penuh untuk mengelola seluruh aplikasi, master data, pengguna/kasir, harga, laporan, keuangan, pengaturan, backup/restore, dan printer.
- Kasir memakai akun individual; boleh menjalankan transaksi, mencatat pembayaran, melihat/mencetak nota, serta menambahkan customer dan kucing. Kasir tidak boleh mengubah pengaturan admin, master data/harga, laporan laba-rugi/pendapatan dan laporan bulanan/tahunan, backup/restore, atau akun/hak akses pengguna lain. Kasir boleh mengakses serta menginput pengeluaran harian untuk pemeriksaan Admin.
- Simpan identitas akun kasir pada setiap transaksi dan catatan pembayaran agar aktivitas dapat ditelusuri.
- Hasil: database stabil, migrasi teruji, akses dasar berfungsi.

## Tahap 4 — Master data
- Customer dan kontak; profil kucing; layanan dan harga; tipe kamar dan kapasitas; karyawan dan pengaturan upah.
- Profil usaha lokal telah memiliki Room entity/DAO/repository, layar Admin/Creator, audit perubahan, backup/restore, dan dipakai pada PDF faktur. Nilai awal mengikuti referensi nota: Lucky Cat Care, alamat Jl. Situdarma No. 2, Kel. Cijagra, Kec. Lengkong, telepon 083820592907, email Luckybathgrooming@gmail.com; nomor rekening dapat diisi Admin. Nilai aktual tetap tersimpan lokal.
- Admin mengatur tarif upah dan aturan alokasi/distribusi pekerja.
- Pengaturan printer yang masih tersisa: preferensi koneksi/perangkat, lebar kertas 58/80 mm, jumlah salinan, opsi cetak otomatis/manual, dan dukungan printer thermal Bluetooth/USB. Implementasi saat ini mengirim PDF A4 ke Android Print Framework; belum ada protokol ESC/POS langsung.
- Pengelolaan akun pengguna/kasir oleh admin: nama pengguna unik dan pengaturan akses akun.
- Hasil: CRUD master data dan validasi duplikasi.

## Model transaksi gabungan (berlaku untuk Tahap 5–7)
- Kasir membuat satu transaksi induk dan menambahkan satu atau lebih item: grooming, penitipan, dan lainnya, termasuk kombinasi kategori dalam transaksi yang sama.
- Semua item tampil dalam satu ringkasan, satu nomor transaksi, satu total tagihan, satu riwayat pembayaran, dan satu nota/bill gabungan.
- Setiap item tetap mempertahankan kategori dan rincian operasionalnya agar laporan, HPP, kalender, okupansi, dan upah dapat dihitung sesuai jenisnya.
- Item lainnya dapat berupa produk atau jasa di luar grooming/penitipan; nama, kuantitas, dan harga dicatat tanpa mengarang jenis atau tarif.

## Tahap 5 — Modul item grooming
- Nomor transaksi otomatis; customer, satu atau lebih kucing, layanan, treatment, transport.
- Hitung subtotal dan total; sistem mengambil persentase HPP aktif dari Pengaturan HPP dan menghitung otomatis HPP pada jasa grooming saja (bukan add-on). Simpan snapshot persentase, dasar hitung, dan nominal HPP agar perubahan konfigurasi tidak mengubah transaksi lama.
- Riwayat pembayaran dan nota.
- PDF faktur dapat disimpan dan dikirim ke dialog cetak Android dari riwayat transaksi. Pratinjau khusus dalam aplikasi dan pengaturan cetak ulang/otomatis masih tersisa.
- PDF faktur telah menampilkan identitas usaha, header logo bergaya Lucky Cat Care, kontak/rekening, customer, nama kucing, nomor/tanggal faktur, tabel No/Kode/Nama/Satuan/Qty/Harga/Jumlah dari snapshot transaksi, subtotal, total, riwayat pembayaran, dan sisa tagihan. Logo saat ini berupa gambar vektor sederhana, belum artwork persis; biaya tambahan/ongkos kirim belum memiliki field header transaksi terpisah.
- Nomor/tanggal transaksi, diskon bila ada, rincian pembayaran, metode, sisa, dan status pembayaran ikut ditampilkan bila tersedia/relevan.
- Hasil: transaksi grooming end-to-end dan uji hitung/cetak.

## Tahap 6 — Modul item penitipan
- Reservasi masa depan telah memiliki entity Room, DAO, repository, dan layar lokal; validasi bentrok tanggal per kucing, kapasitas kamar per rentang waktu, snapshot tarif, audit, pembatalan Admin/Creator, dan konversi reservasi ke check-in telah dihubungkan.
- Reservasi aktif ditampilkan pada kalender bulanan bersama jadwal stay. Reschedule Admin/Creator mempratinjau nilai lama/baru berdasarkan tarif snapshot dan durasi 24 jam + ambang 6 jam; selisih nilai masuk audit bersama tanggal baru. Pembayaran/DP reservasi belum memiliki relasi tersimpan, sehingga tidak ada penyesuaian/refund otomatis; keputusan pembayaran setelah perubahan jadwal tetap perlu alur transaksi dan audit tersendiri. Acceptance masih ditunda.
- Check-in, perubahan jadwal, checkout, dan pembatalan stay.
- Pilih tipe kamar dan validasi kapasitas/bentrok.
- Hitung durasi sejak timestamp check-in: setiap 24 jam penuh adalah satu hari tagihan; sisa 6 jam atau lebih menambah satu hari tagihan, sedangkan sisa kurang dari 6 jam tidak menambah hari. Validasi kapasitas kamar yang dapat diatur Admin.
- Tambahan makanan, vitamin/obat, grooming, transport; pembayaran bertahap.
- Sediakan bill penitipan: estimasi/tagihan berjalan dan bill final saat checkout, dengan riwayat pembayaran serta sisa tagihan.
- Sediakan pratinjau, cetak ulang, dan PDF.
- Hasil: siklus penitipan end-to-end dan uji kalender/biaya/cetak.

## Tahap 7 — Keuangan dan kas
- Catat pendapatan grooming, penitipan, transport, dan lainnya.
- Catat HPP grooming, biaya langsung, dan pengeluaran operasional dengan klasifikasi yang benar.
- Kasir dapat menginput pengeluaran harian beserta bukti/referensi; status awal menunggu pemeriksaan Admin. Admin memeriksa, menyetujui/menolak dengan alasan, dan seluruh keputusan diaudit.
- Admin dapat memasukkan pengeluaran/penggunaan dana dengan tanggal, kategori, uraian, nominal, metode/sumber dana, dan identitas pencatat.
- Sediakan pencatatan modal awal/tambahan dan penggunaan/alokasi/penarikan modal secara terpisah dari pendapatan dan beban.
- Bedakan laporan laba-rugi dari arus kas; setoran modal bukan pendapatan dan penggunaan dana tidak otomatis menjadi beban.
- Pisahkan kas tunai dan transfer.
- Hubungkan transaksi operasional ke buku kas tanpa pencatatan ganda.
- Koreksi melalui reversal/penyesuaian dengan audit trail.
- Hasil: saldo, pengeluaran, modal, dan rekap keuangan dapat direkonsiliasi.

## Tahap 8 — Kalender dan okupansi
- Kalender bulanan menampilkan stay dan reservasi mendatang yang beririsan dengan periode; okupansi kamar aktif tetap dihitung dari stay aktif.
- Status reservasi, terisi, checkout, dan batal.
- Peringatan bentrok dan kapasitas penuh.
- Hasil: kalender konsisten dengan transaksi penitipan.

## Tahap 9 — Pengupahan dan Kasbon Karyawan
- Kelola identitas, status aktif/nonaktif, dan riwayat karyawan.
- Tetapkan upah harian tetap per karyawan melalui Admin.
- Hitung komponen upah secara terpisah: upah harian + HPP Grooming + HPP Penitipan + ongkos yang menjadi hak karyawan.
- Catat saldo kekurangan upah sebagai saldo berjalan (carry-forward) per karyawan; kekurangan dibawa ke hari berikutnya dan tidak menghapus hak upah.
- Alokasi manual HPP Grooming/Penitipan kini wajib memakai ID transaksi sumber aktif dengan kategori item yang sesuai; total alokasi seluruh karyawan dibatasi oleh snapshot HPP pada bill sumber. Alokasi ongkos antar-jemput wajib menunjuk bill sumber. Sistem tetap tidak membagi nominal otomatis ke pekerja.
- Sediakan pencatatan kasbon tanpa batas nominal maksimum; input dan persetujuan dilakukan Admin.
- Catat saldo kewajiban kasbon, cicilan/potongan, pelunasan, dan riwayat per karyawan.
- Saat upah akan dibayarkan, hitung upah kotor terlebih dahulu lalu kurangi cicilan kasbon yang ditentukan Admin. Cicilan dapat sebagian atau seluruhnya, baik upah cukup maupun tidak untuk melunasi seluruh kasbon.
- Potongan dari pembayaran upah tidak boleh melebihi upah kotor yang tersedia atau saldo kasbon; pembayaran bersih tidak boleh negatif. Sisa kasbon dibawa ke periode berikutnya.
- Semua perubahan, penghitungan, persetujuan, dan pembayaran memiliki audit trail.
- Nominal contoh: upah harian Rp50.000 + HPP Grooming Rp80.000 + HPP Penitipan Rp20.000 + ongkos Rp15.000 = upah kotor Rp165.000; contoh potongan kasbon Rp40.000 menghasilkan pembayaran Rp125.000. Angka contoh bukan tarif global yang di-hardcode.
- Hasil: rincian upah, saldo kekurangan, saldo kasbon, pembayaran, dan laporan periode dapat ditelusuri per karyawan.

### Tambahan implementasi Tahap 9 — rekap upah per periode
- Layar Pengupahan menyediakan rekap harian, mingguan (Senin–Minggu), dan bulanan per karyawan.
- Rekap memisahkan upah harian, HPP Grooming, HPP Penitipan, ongkos antar-jemput, penyesuaian, total upah kotor, pembayaran/pengambilan, dan sisa periode.
- Rekap membaca ledger/payout yang sudah tersimpan; tidak mengalokasikan HPP atau ongkos otomatis ke pekerja. Alokasi tetap dicatat Admin dengan referensi transaksi sesuai aturan bisnis.
- Tidak ada pengujian/build untuk perubahan ini sesuai mode implementasi.

## Tahap 10 — Dashboard dan laporan
- Sediakan laporan harian, bulanan, dan tahunan khusus Admin untuk seluruh ringkasan keuangan dan laba-rugi. Kasir hanya dapat mengakses laporan/catatan pengeluaran harian.
- Hitung laba/rugi berdasarkan pendapatan, HPP/biaya langsung, dan beban operasional; tampilkan rumus dan rincian sumber.
- Tampilkan laporan arus kas/penerimaan/pengeluaran secara terpisah dari laba-rugi.
- Tampilkan ringkasan modal awal/tambahan dan penggunaan/alokasi/penarikan modal secara terpisah.
- Laporan grooming, penitipan, okupansi, pembayaran tertunggak, pengeluaran, dan upah.
- `FinanceReportDao.revenueAndHpp` mengambil akrual upah harian/ongkos/penyesuaian dan referensi HPP payroll manual melalui subquery terpisah berdasarkan waktu ledger, sehingga tidak tergandakan oleh join baris transaksi. HPP payroll manual tetap referensi dan tidak otomatis dimasukkan ke laba-rugi.
- Admin dapat menelusuri transaksi dan catatan biaya pembentuk angka laporan.
- Ekspor PDF dan format spreadsheet. Laporan kas kini memiliki ekspor PDF offline multi-halaman dan CSV melalui Storage Access Framework; isi PDF membedakan nilai bill, penerimaan kas, refund, beban non-kas write-off, serta akrual payroll dan menyatakan bahwa laporan belum merupakan laba-rugi final.
- Laporan dapat dipratinjau, disimpan sebagai PDF, dan dicetak melalui layanan cetak Android bila tersedia.
- Hasil: laporan dapat ditelusuri ke transaksi sumber.

## Tahap 11 — Backup, restore, dan ketahanan offline
- Ekspor backup database ke lokasi pilihan pengguna.
- Impor/restore dengan validasi dan konfirmasi.
- Strategi backup sebelum migrasi.
- Uji aplikasi saat perangkat restart dan tanpa koneksi internet.
- Dokumentasikan risiko kehilangan perangkat/file.
- Hasil: backup/restore terbukti berfungsi.

## Tahap 12 — Pengujian penerimaan dan rilis APK
- Uji unit rumus/use case; integrasi database, transaksi atomik, migrasi, dan relasi.
- Uji UI alur kasir.
- Uji offline, input salah, pembayaran parsial, pembatalan, dan restore.
- Uji satu nota/bill gabungan yang memuat grooming, penitipan, dan item lainnya sekaligus; uji juga transaksi yang hanya memuat satu kategori.
- Uji cetak ulang, PDF, dan koneksi printer yang didukung.
- Uji kondisi printer mati/tidak terhubung: transaksi tetap tersimpan dan nota tetap dapat dicetak kemudian.
- Rekonsiliasi laporan dengan sampel workbook.
- Build release APK, catat versi, checksum, dan panduan instalasi.
- Hasil: acceptance checklist lulus dan APK siap dipasang.

## Kriteria selesai proyek
- Seluruh modul wajib berfungsi tanpa internet.
- Tidak ada transaksi hilang atau tercatat ganda.
- Rumus keuangan teruji dan dapat ditelusuri.
- Kalender mencerminkan okupansi sebenarnya.
- Faktur standar mengikuti `nota vanilla.pdf` dan satu nota/bill gabungan dapat memuat item grooming, penitipan, dan lainnya; dapat dipratinjau, dicetak, dicetak ulang, dan disimpan sebagai PDF.
- Gangguan printer tidak menggagalkan transaksi.
- Backup dan restore berhasil diuji.
- APK release berhasil dibangun dan diuji pada perangkat target.
- Dokumentasi penggunaan dan pemulihan tersedia.

Perubahan ruang lingkup harus dicatat; jangan menghapus kebutuhan lama tanpa persetujuan pemilik.


## Ketentuan lintas-modul tambahan (keputusan pemilik)
- Relasi customer-kucing: satu customer dapat memiliki banyak kucing; setiap kucing memiliki customer_id. Kasir dapat menambahkan customer dan kucing, lalu memilih kucing milik customer saat transaksi. Riwayat operasional dikaitkan ke keduanya.
- Peran Admin/Kasir: Admin memiliki akses penuh. Kasir memakai akun individual dan boleh menjalankan transaksi, memilih item, menerima/mencatat pembayaran, melihat/mencetak nota, serta menambahkan customer dan kucing. Kasir tidak boleh mengubah pengaturan admin, master data/harga, laporan administratif, backup/restore, atau akun pengguna.
- Semua tarif/harga dikelola Admin: grooming, HPP grooming, penitipan VIP/Normal, ongkos kirim/biaya tambahan, produk dan layanan lainnya. Admin mengatur kode, nama, satuan, harga, dan status item. Kasir memilih item aktif; tidak boleh mengubah harga.
- Snapshot transaksi wajib menyimpan nilai historis item, persentase HPP, dasar perhitungan, dan nominal HPP yang berlaku agar perubahan master/Pengaturan HPP tidak mengubah transaksi/nota lama.
- Pengaturan HPP: persentase dimasukkan Admin melalui menu khusus dan diterapkan otomatis pada transaksi grooming baru; perubahan hanya berlaku setelah waktu perubahan disimpan. Kasir tidak dapat mengubahnya.
- Durasi penitipan dimulai dari timestamp check-in; setiap 24 jam penuh dihitung satu hari tagihan. Sisa durasi 6 jam atau lebih (termasuk tepat 6 jam) menambah satu hari tagihan; sisa kurang dari 6 jam tidak menambah hari.
- Metode pembayaran yang dapat diaktifkan/dikonfigurasi Admin: cash, transfer, QRIS. Satu transaksi mendukung DP, pelunasan bertahap, dan kombinasi metode; sistem menghitung jumlah dibayar, sisa, dan status.
- Kasir hanya boleh memproses pembatalan/refund setelah persetujuan Admin; catat pemohon/pelaksana, approver, alasan, nominal, waktu, metode/referensi.
- Implementasi refund saat ini: Admin/Creator dapat mencatat refund sebagian/penuh dengan alasan, metode/referensi, audit, dan pembaruan status pembayaran bersih; pembatalan bill PARTIAL/PAID mengembalikan seluruh pembayaran bersih dan memulihkan stok dalam satu transaksi. Riwayat refund masuk invoice PDF, laporan kas/laba-rugi terukur, dashboard net omzet, serta backup/restore. Kasir dapat mengajukan refund atau pembatalan+refund penuh; Admin/Creator berbeda dari pemohon wajib menyetujui/menolak dengan catatan keputusan. Hanya satu permintaan PENDING per bill; selama pending, pembayaran dan perubahan item dibekukan. Persetujuan refund/cancel, refund record, reversal stok, keputusan request, audit, dan backup berjalan atomik.
- Perubahan tanggal penitipan setelah DP: sistem menghitung ulang biaya; perlakuan atas kelebihan pembayaran sepenuhnya diputuskan Admin berdasarkan kondisi transaksi, tanpa kredit/refund otomatis; keputusan wajib diaudit.


### Ketentuan tambahan laporan dan pengeluaran
- Laporan harian, bulanan, dan tahunan hanya dapat diakses Admin.
- Kasir dapat memasukkan pengeluaran harian yang menunggu pemeriksaan Admin; hanya pengeluaran yang disetujui masuk laporan final. Admin memasukkan pengeluaran dan catatan penggunaan/modal; klasifikasi harus membedakan beban, persediaan, aset, setoran/penarikan modal, dan perpindahan dana.
- Laba-rugi tidak boleh menyamakan seluruh arus kas keluar dengan beban atau setoran modal dengan pendapatan.

## Ketentuan basis pendapatan dan modal
- Pendapatan dicatat berdasarkan tanggal uang diterima (basis kas), termasuk DP dan pembayaran sebagian; sisa tagihan yang belum dibayar ditampilkan terpisah.
- Refund yang benar-benar dibayar menjadi pengurang penerimaan pada tanggal refund dan harus tertaut ke transaksi asal.
- Admin mencatat modal awal, tambahan, dan penarikan; saldo modal berjalan = modal awal + tambahan - penarikan. Modal tidak boleh dicampur dengan pendapatan atau beban usaha.
- Input pengeluaran oleh Kasir wajib menyertakan lampiran bukti lokal sebelum dapat dikirim ke Admin. Lampiran harus ikut backup/restore.
- Laporan penerimaan, tagihan, arus kas, modal, dan laba/rugi harus dibedakan. Kebijakan pengakuan HPP/biaya langsung dan persediaan/aset perlu diselesaikan konsisten sebelum implementasi laporan final.

### Alokasi dana dan kendali penggunaan Kasir
- Setiap penerimaan dicatat langsung. Admin mengalokasikan dana berdasarkan tujuan, nominal/batas, sumber, periode, dan petugas.
- Kasir hanya dapat menggunakan dana yang sudah dialokasikan dan disetujui Admin; sistem mencegah penggunaan tanpa alokasi aktif atau melebihi sisa alokasi.
- Sistem melacak nilai alokasi, realisasi, dan sisa. Setiap realisasi wajib memiliki bukti dan diajukan untuk pemeriksaan Admin.
- Persetujuan alokasi tidak sama dengan pengesahan pengeluaran. Admin tetap menyetujui/menolak bukti realisasi dengan alasan dan audit trail.
- Perubahan alokasi dan koreksi realisasi harus tercatat; hak akses ditegakkan di domain/use case.


## Keputusan tambahan lintas-tahap
- Tarif grooming, tarif penitipan VIP/Normal, sumber dana alokasi Kasir, serta kebijakan DP hangus/pembatalan/penalti adalah konfigurasi dinamis yang dapat diubah Admin kapan saja. Perubahan tidak boleh mengubah transaksi/reservasi historis; simpan snapshot konfigurasi.
- QRIS: Admin mengunggah gambar QRIS yang disimpan lokal; Kasir dapat menampilkannya offline. Pembayaran hanya dicatat setelah konfirmasi, bukan hanya karena gambar QRIS telah ditampilkan.
- Autentikasi lokal menggunakan ID dan password; password harus di-hash dengan aman. Rancangan penguncian akun dan pemulihan Admin diselesaikan sebelum implementasi autentikasi.
- Laporan harian, bulanan, dan tahunan dapat diekspor ke PDF secara offline; akses ekspor laporan keuangan lengkap hanya untuk Admin.
- Pengujian printer Bluetooth 58/80 mm ditunda ke tahap uji perangkat. Acceptance testing transaksi gabungan, pembayaran parsial, refund, dan pemulihan data ditunda ke tahap pengujian akhir dan wajib lulus sebelum rilis.

## Keputusan bisnis terbaru — upah pekerja, persediaan, laporan, dan pengujian

### Upah pekerja dan biaya operasional pekerja
- Setiap pekerja memiliki identitas unik berupa `employee_id`; catatan upah harus dapat ditelusuri ke pekerja tersebut.
- Sistem menghitung dan mencatat upah pada tingkat transaksi dalam tabel/ledger upah pekerja. Setiap catatan mengacu pada transaksi sumber dan menyimpan rincian komponen, bukan hanya angka total harian.
- Komponen perhitungan yang dipisahkan adalah HPP grooming, HPP penitipan, ongkos antar-jemput, dan gaji harian (jika ada). HPP grooming dan HPP penitipan mengikuti aturan serta snapshot HPP pada transaksi terkait.
- Ongkos antar-jemput dan gaji harian dicatat Admin sebagai biaya operasional harian, ditampilkan dalam laporan, dan ditautkan/diakomodasi dalam catatan upah pekerja. Sistem harus menjaga keterlacakan agar satu biaya tidak dihitung ganda.
- Pekerja dapat mengambil dana upah kapan saja sesuai kebutuhan. Setiap pengambilan dicatat sebagai entri pembayaran/pengambilan upah tersendiri, berisi employee_id, tanggal/waktu, nominal, metode, pencatat, dan referensi. Pengambilan mengurangi saldo upah tersedia, bukan menghapus perhitungan upah.
- Laporan upah dapat direkap harian, mingguan, dan bulanan serta menampilkan upah dihitung, pengambilan/pembayaran, dan saldo yang masih tersedia.
- Upah per transaksi harus tetap dapat ditelusuri ke transaksi dan laporan transaksi sumber. Jangan membuat pembagian otomatis biaya harian ke pekerja atau kucing tanpa aturan pembagian yang disetujui.

### HPP dan laporan laba-rugi
- HPP grooming dihitung dari harga jasa grooming sebelum diskon; diskon tidak mengubah dasar HPP. Add-on/treatment tambahan tidak terkena HPP grooming kecuali Admin menetapkan aturan terpisah.
- HPP penitipan dihitung dari tarif penitipan x persentase HPP Admin x jumlah hari tagihan x jumlah kucing. Persentase HPP penitipan boleh 0 jika tidak ditetapkan Admin.
- Nilai HPP/biaya langsung yang masuk laporan harus berasal dari perhitungan dan snapshot transaksi serta dapat ditelusuri ke laporan/rincian transaksi sumber. Perubahan pengaturan hanya berlaku pada transaksi berikutnya.
- Komponen biaya pekerja dan pengambilan upah ditampilkan terpisah; laporan tidak boleh mencampur perhitungan upah dengan pembayaran/pengambilan aktual.

### Persediaan dan produk
- Admin mencatat barang masuk/pembelian, jumlah, harga modal, dan harga jual pada master/pencatatan persediaan.
- Kasir menjual barang melalui transaksi; sistem mencatat barang keluar dan mengurangi stok berdasarkan kuantitas yang terjual.
- Harga jual yang digunakan Kasir berasal dari harga yang ditetapkan Admin dan disimpan sebagai snapshot pada detail transaksi.
- Sistem menyimpan harga modal/biaya perolehan dan menghubungkan barang keluar/penjualan dengan transaksi sumber agar HPP barang terjual dapat ditentukan dan dilaporkan. Jangan mengarang metode valuasi stok; metode dan penyesuaian stok harus ditetapkan sebelum implementasi akuntansi persediaan final.

### Aset/peralatan
- Pembelian aset dicatat dalam daftar aset beserta nilai dan rincian pembeliannya, serta transaksi pengeluaran kas terkait.
- Pencatatan aset dan arus kas keluar harus saling tertaut. Jangan menghitung nilai pembelian yang sama dua kali sebagai beban laba-rugi; klasifikasi akuntansinya harus dibedakan dari pencatatan kas keluar.

### Login dan keamanan akun
- Akses aplikasi menggunakan sistem login lokal berbasis akun/ID pengguna dan password sesuai peran Admin/Kasir.
- Setiap aktivitas penting ditautkan ke identitas akun yang login. Password wajib disimpan sebagai hash aman.
- Penguncian akun dan pemulihan akses Admin ditangani sebagai bagian dari mekanisme login/keamanan akun; detail kebijakan percobaan gagal, durasi penguncian, dan prosedur pemulihan harus ditetapkan dalam desain autentikasi sebelum implementasi.

### Pengujian
- Pengujian transaksi gabungan, pembayaran bertahap, refund, backup/restore, dan printer fisik dilakukan selama pemrosesan kode aplikasi pada tahap implementasi/pengujian yang relevan.
- Pengujian tidak dihapus atau dianggap opsional; hasil dan bukti kelulusannya dicatat sebelum aplikasi dinyatakan siap rilis.

## Keputusan bisnis terbaru — alokasi biaya pekerja, sumber dana persediaan, dan keamanan login

### Alokasi ongkos antar-jemput dan gaji harian
- Ongkos antar-jemput dan gaji harian yang dicatat Admin sebagai biaya harian dialokasikan ke catatan upah berdasarkan transaksi yang benar-benar terjadi.
- Setiap alokasi harus memiliki referensi transaksi sumber dan dicatat pada ledger/tabel upah bersama employee_id, transaction_id, komponen biaya, nominal, tanggal/waktu, serta pencatat.
- Perhitungan HPP grooming dan HPP penitipan tetap berasal dari transaksi masing-masing sesuai snapshot HPP. Ongkos antar-jemput dan gaji harian dicatat sebagai komponen terpisah.
- Jangan membuat pembagian rata, persentase, atau nilai alokasi otomatis yang belum ditentukan. Nilai alokasi harus dapat ditelusuri ke transaksi yang menjadi dasarnya.
- Pekerja dapat mengambil upah kapan saja. Setiap pengambilan/pembayaran upah dicatat sebagai entri tersendiri dan mengurangi saldo upah tersedia tanpa menghapus catatan upah yang telah dihitung.
- Laporan upah menampilkan rincian per karyawan, per transaksi, komponen upah, total terhitung, pembayaran/pengambilan, dan saldo.

### Persediaan dan pencatatan sumber dana
- Admin mencatat barang masuk/pembelian, kuantitas, modal/harga perolehan, harga jual, dan sumber dana.
- Barang keluar karena penjualan dicatat melalui transaksi Kasir dan mengurangi stok sesuai kuantitas yang terjual.
- Jika pembelian/modal barang menggunakan uang kas, catat pengeluaran dan pengurangan kas sesuai nominal yang benar-benar dibayarkan.
- Jika modal/pembelian barang bersumber dari hasil transaksi, catat sebagai pengeluaran yang terhubung dengan sumber penerimaan/transaksi terkait.
- Simpan referensi sumber dana dan transaksi pembelian/barang masuk agar aliran dana dapat ditelusuri. Hindari mencatat pembayaran/pembelian yang sama lebih dari sekali.
- Harga modal barang menjadi dasar pencatatan biaya barang terjual; metode valuasi ketika stok memiliki beberapa harga modal berbeda harus ditentukan sebelum perhitungan HPP persediaan final diimplementasikan.

### Login, penguncian, dan pemulihan akun
- Login lokal menggunakan akun/ID pengguna dan password; password disimpan sebagai hash aman.
- Setelah 3 kali percobaan memasukkan password yang salah, akun dikunci.
- Pemulihan/pembukaan kunci akun hanya dapat dilakukan dengan izin Admin dan dikelola oleh Admin.
- Sistem mencatat percobaan gagal, penguncian, pemulihan/pembukaan kunci, waktu, akun terkait, dan Admin yang melakukan/menyetujui tindakan dalam audit log.
- Admin tetap menjadi pengelola akun dan hak akses pengguna. Jangan menyediakan jalur pemulihan yang melewati otorisasi Admin.

## Keputusan bisnis terbaru — ongkos antar-jemput dan identitas produk persediaan (2026-12-16)

### Ongkos antar-jemput dan gaji harian
- Admin mengatur secara terpisah tarif ongkos antar-jemput yang dibayar pelanggan dan HPP/upah pekerja untuk penjemputan.
- Nilai awal HPP/upah penjemputan adalah Rp15.000 dan dapat diubah Admin.
- HPP/upah Rp15.000 dihitung satu kali untuk satu kejadian penjemputan yang terkait dengan satu bill/lokasi, bukan per kucing. Jika satu bill/lokasi mencakup beberapa kucing dalam satu penjemputan, HPP/upah tetap satu kali.
- Jika layanan penjemputan digunakan, transaksi mencatat tarif yang dibebankan kepada pelanggan sebagai pendapatan dan nominal HPP/upah penjemputan sebagai biaya/upah pekerja yang tertaut ke bill/transaksi. Contoh: tarif pelanggan Rp20.000 dan HPP/upah Rp15.000 menghasilkan selisih kotor Rp5.000 sebelum biaya lain.
- Jika tidak ada layanan penjemputan, transaksi tidak mencatat pendapatan atau HPP/upah penjemputan.
- Gaji harian diinput Admin dan dicatat ke database/ledger upah karyawan berdasarkan absensi masuk kerja. Gaji harian dikaitkan dengan transaksi yang benar-benar terjadi, tetapi formula pembagian nominal gaji harian ke transaksi/karyawan belum ditetapkan. Sistem tidak boleh mengarang pembagian rata, persentase, atau formula otomatis.

### Persediaan — nama produk sama dengan ID berbeda
- Nama produk yang tampil boleh sama persis, tetapi setiap pencatatan produk dengan harga modal berbeda harus menggunakan product_id/ID produk internal yang berbeda.
- Setiap product_id memiliki harga modal, harga jual, dan jumlah stok sendiri-sendiri.
- Jika barang yang sama masuk kembali dengan harga modal berbeda, buat entri/ID produk baru dengan nama tampilan yang sama; jangan mengubah harga modal atau stok pada ID produk lama.
- Penjualan harus mengurangi stok dari product_id yang dipilih sehingga harga modal/HPP tetap mengikuti identitas produk yang dijual. Jangan menggabungkan stok antar-ID secara otomatis.
- Contoh: “Shampoo A” dengan modal Rp20.000 dan “Shampoo A” dengan modal Rp25.000 adalah dua ID produk berbeda meskipun nama tampilannya sama.
- Dengan pendekatan ini, harga modal tetap terjaga per ID produk; metode FIFO atau rata-rata tertimbang tidak diterapkan untuk menggabungkan harga modal antar-ID.

### Hal yang masih belum diputuskan
- Formula pembagian gaji harian ke transaksi dan/atau karyawan tetap menunggu keputusan pemilik. Sampai formula ditetapkan, sistem hanya menyimpan nominal gaji harian, data absensi, dan hubungan transaksi yang relevan tanpa membuat nominal alokasi otomatis.


## Addendum pembukuan dan UI awal — 2026-12-16

### Acuan pembukuan workbook
Workbook `RINCIAN LAPORAN JUNI.xlsx` telah ditemukan kembali dan dibaca sebagai acuan struktur pembukuan. Enam lembar sumber tetap dipertahankan sebagai konsep modul: ORDER GROOMING, ORDER PENITIPAN, RINCIAN KEUANGAN, HARIAN, KALENDER JADWAL, dan UPAH KERJA PENITIPAN. Workbook adalah referensi struktur historis; nilai dan rumus lama tidak otomatis menjadi tarif atau kebijakan aktif.

- **Rincian Keuangan** memisahkan pendapatan (penitipan, grooming, transport, lainnya), pengeluaran (HPP grooming, beban transport, biaya lainnya), total, debit/kredit, saldo, serta posisi tunai dan transfer bank.
- **Harian** menampilkan saldo cash awal, BON, pendapatan, HPP, pengeluaran, total setor, dan saldo cash berjalan. Saldo cash akhir suatu hari diteruskan sebagai saldo awal hari berikutnya.
- **Upah Kerja Penitipan** pada workbook historis memuat kuantitas, upah per ekor, subtotal, kasbon, total, dan uang transport. Tarif Rp5.000/ekor yang tampak pada workbook tidak boleh dijadikan tarif aktif POS baru tanpa keputusan Admin/pemilik.
- UI dan laporan POS harus menjaga pemisahan saldo kas/arus kas, pendapatan, HPP/biaya langsung, beban operasional, laba-rugi, serta saldo kekurangan upah. Jangan menyatukan semuanya menjadi satu angka saldo.

### Keputusan terbaru upah harian dan saldo kekurangan
- Gaji/upah harian setiap karyawan adalah nominal tetap per karyawan yang ditetapkan Admin, berdasarkan absensi masuk. Nominal hak upah tidak dikurangi ketika pendapatan harian tidak mencukupi.
- Sistem membandingkan dana/omzet yang tersedia sesuai kebijakan pembukuan yang disepakati dengan kewajiban upah harian. Kekurangan dicatat sebagai saldo minus berjalan dan dibawa ke hari berikutnya; surplus hari berikutnya dapat mengurangi kekurangan terdahulu.
- Saldo kekurangan ditampilkan sebagai saldo berjalan/akumulasi yang dapat ditelusuri per tanggal dan karyawan. Riwayat pembentukan dan pelunasan kekurangan tidak boleh dihapus.
- Aturan ini khusus kekurangan upah. Jangan memperluasnya otomatis ke sewa, listrik, utilitas, atau seluruh beban operasional sebelum pemilik menetapkan kebijakan tersebut.
- **Penjemputan:** HPP/upah awal Rp15.000 per kejadian penjemputan per bill/lokasi. Hanya karyawan yang benar-benar ikut menjemput yang menerima alokasi; total Rp15.000 dibagi rata di antara karyawan peserta. Jumlah kucing tidak mengubah total HPP penjemputan.
- Keputusan baru mengenai upah harian tetap menggantikan catatan lama yang menyebut formula alokasi gaji harian ke transaksi belum ditentukan. Jangan membagi gaji harian berdasarkan jumlah transaksi.

### Kerangka UI yang mulai dibangun
- Aplikasi Android native Kotlin + Jetpack Compose, offline-only, dengan database lokal Room/SQLite; UI dipisahkan dari domain/use case dan repository agar mudah diuji dan dikembangkan.
- Kerangka layar awal: Login; Beranda/Dashboard; Transaksi Baru (customer, kucing, item gabungan, pembayaran); Daftar/Riwayat Transaksi; Customer & Kucing; Penitipan/Kalender; Produk & Stok; Upah & Absensi; Pengeluaran; Laporan; Pengaturan Admin.
- Navigasi dan menu harus mengikuti peran Admin/Kasir. Kasir tidak boleh melihat fungsi laporan keuangan administratif, pengaturan, backup/restore, atau persetujuan Admin.
- Tahap UI pertama menggunakan data contoh lokal/in-memory hanya untuk memvalidasi tata letak dan alur. Jangan menganggapnya sebagai penyimpanan transaksi nyata; integrasi Room dan aturan domain dilakukan setelah kerangka layar stabil.
- Tampilan wajib ramah layar Android kecil, mendukung scroll, state kosong/loading/error, dan tidak mengandalkan internet. Printer tidak boleh menjadi syarat penyimpanan transaksi.


### Persyaratan lintas-tahap yang ditetapkan pemilik — backup Excel otomatis
- Setiap transaksi dan pembayaran yang sukses tersimpan ke Room harus otomatis diekspor ke workbook Excel di folder dokumen perangkat yang dipilih pengguna, di luar direktori privat aplikasi.
- Kegagalan ekspor tidak boleh menghilangkan transaksi; wajib ada antrean retry, status backup, dan pencegahan duplikasi berbasis ID stabil.
- Workbook harus mencakup transaksi, detail, pembayaran, customer, kucing, serta catatan pembatalan/refund/audit yang tersedia.
- Admin dapat melihat status, mencoba ulang ekspor, memilih ulang tujuan, dan melakukan restore tervalidasi dengan konfirmasi.
- File bersama tetap ada setelah uninstall, tetapi izin SAF dapat perlu diberikan kembali setelah instalasi ulang.
- Tahap 11 (Backup, restore, dan ketahanan offline) wajib membuktikan ekspor otomatis, retry, anti-duplikasi, uninstall/reinstall, dan restore sebelum tahap rilis dinyatakan selesai.


### Gerbang keamanan lintas-tahap — model empat peran
- Tetapkan hierarki CREATOR → ADMIN → KASIR/KARYAWAN dan matriks izin per use case.
- Creator hanya melalui bootstrap khusus terlindungi; tidak dapat dibuat dari menu Admin atau alur staf biasa.
- Admin tidak dapat menghapus/mengubah audit trail; audit wajib untuk harga/HPP/tarif, refund, pengeluaran/alokasi, dan perubahan akun.
- Kasir tidak dapat menyetujui refund yang diajukan/diproses sendiri.
- Karyawan hanya melihat data pribadi dan tugas yang ditugaskan, bukan seluruh data bisnis.
- Nonaktif akun memblokir login tanpa menghapus riwayat transaksi, pembayaran, penugasan, atau audit.
- Otorisasi wajib ditegakkan di use case/domain dan repository/data layer, bukan hanya UI.
- Restore, perubahan password, dan persetujuan refund wajib autentikasi ulang.
- Kriteria penerimaan: uji positif/negatif per peran, uji akses langsung ke repository/use case, uji konflik pemohon-approver refund, uji audit append-only, uji nonaktif akun dengan histori tetap utuh, dan uji autentikasi ulang.

## Kebijakan lintas-tahap: percepatan pengembangan
- Gunakan GitHub connector dan GitHub Actions sebagai jalur utama inspeksi, perubahan, dan validasi repository.
- Kerjakan audit/dokumentasi/analisis independen secara paralel; perubahan pada file, API, atau skema database yang saling bergantung harus berurutan.
- Kelompokkan perubahan terkait; hindari build APK penuh pada setiap edit kecil.
- Pertahankan unit tests, validasi migrasi, pemeriksaan keamanan, dan acceptance testing. Optimasi tidak boleh menghapus gate kualitas.
- Ikuti `DEVELOPMENT_ACCELERATION.md` dan `BUILD_EFFICIENCY.md` untuk pemilihan plugin, CI, cache, dan checkpoint APK.

## Catatan implementasi UI bertahap — 2026-12-17

- Peta layar tunggal: `UI_IMPLEMENTATION_MAP.md`. Wajib dibaca sebelum membuat layar/komponen baru agar tidak terjadi duplikasi.
- Kerangka UI untuk tahap yang berstatus menunggu sudah ditambahkan pada `PendingStagesScreen.kt`: Tahap 4 dan Tahap 6–12. Tahap 5 tetap menggunakan layar transaksi yang sudah ada.
- Tab Lainnya membuka hub modul tersebut. Setiap tahap memiliki ringkasan area layar dan rincian kebutuhan UI.
- Penambahan ini hanya kerangka navigasi/visual. Tidak mengubah status roadmap menjadi selesai dan tidak mengklaim proses bisnis, database, perhitungan, ekspor, restore, atau cetak telah berfungsi.
- Aksi bisnis harus diaktifkan satu per satu setelah repository/use case, validasi, kontrol role, audit bila diperlukan, dan test terkait tersedia.
- Jangan membuat ulang hub atau modul yang sudah terdaftar; lanjutkan file dan entry point yang dicatat dalam `UI_IMPLEMENTATION_MAP.md`.


## Kebijakan pengujian JVM — wajib untuk pengerjaan berikutnya

Tes JVM dipertahankan sebagai quality gate untuk logika bisnis, domain/use case, repository, autentikasi/otorisasi, perhitungan, dan perilaku non-UI lain yang dapat diuji tanpa memasang APK. Frekuensinya dioptimalkan, bukan dihapus:
- Perubahan dokumentasi saja: tidak perlu tes JVM.
- Perubahan UI/resource saja: review diff dan pemeriksaan paling relevan; tidak otomatis menjalankan seluruh suite jika tidak mengubah logika bersama.
- Perubahan logika kecil: jalankan tes JVM terfokus.
- Satu batch fitur logika/keamanan/database yang koheren: jalankan tes terfokus selama pengerjaan dan seluruh suite JVM sebelum batch dinyatakan tervalidasi.
- Checkpoint milestone/integrasi: seluruh suite JVM ditambah pemeriksaan integrasi/migrasi yang relevan; build APK debug pada checkpoint yang memerlukan instalasi atau uji perangkat.
- Pra-rilis: seluruh tes wajib, build APK release, dan acceptance test fisik di vivo Y16.

Tes relevan yang gagal tidak boleh dilewati atau dilemahkan hanya demi kecepatan; perbaiki penyebabnya atau catat blocker yang nyata. Kelulusan JVM hanya membuktikan perilaku yang dicakup tes, bukan keberhasilan build APK, perilaku UI saat runtime, operasi offline, atau kompatibilitas perangkat. Jangan menyamakan bukti tes dengan acceptance gate yang belum diuji. Detail frekuensi dan optimasi CI mengacu pada `BUILD_EFFICIENCY.md`.


## Catatan progres Tahap 4 — 2026-12-17

Fondasi lokal katalog layanan/item mulai dikerjakan pada branch `feature/master-service-catalog-room`: entity, DAO, repository validasi, migration Room 5→6, dan test Room/Robolectric. Ini kemajuan parsial, bukan penyelesaian Tahap 4. UI Admin, kategori resmi, tarif/HPP, kamar, pekerja/upah, identitas usaha, printer, integrasi transaksi, dan migration test masih tersisa. Status harus menunggu CI serta review sebelum dinyatakan tervalidasi.


## Kebijakan UI paralel dan anti-pengulangan — 2026-12-17

Selama CI batch sebelumnya berjalan, UI draft untuk tahap berstatus menunggu boleh dikerjakan paralel jika independen dan aman. Semua detail kontrak, gate aktivasi, urutan modul, anti-regresi, dan status yang boleh digunakan ditetapkan pada `UI_STAGE_IMPLEMENTATION_RULES.md`. Peta layar tunggal berada di `UI_IMPLEMENTATION_MAP.md`; hub Tahap 4 dan 6–12 yang sudah ada tidak boleh dibuat ulang. Draft UI bukan fitur operasional dan tidak mengubah status roadmap menjadi selesai. Acceptance gate Tahap 12 tetap wajib.


## Draft UI paralel tahap 6–12 — 2026-12-17

- Draft form UI dibuat di `PendingStageDraftScreen.kt` dan dibuka melalui detail hub existing `PendingStagesScreen.kt`.
- Mencakup draft field untuk penitipan, keuangan, kalender, upah, laporan, backup/restore dan acceptance/rilis.
- Ini kemajuan visual saja; tidak mengubah status Tahap 6–12 menjadi selesai dan tidak mengklaim operasi bisnis terhubung.
- Wajib mengikuti `UI_STAGE_IMPLEMENTATION_RULES.md` serta peta layar `UI_IMPLEMENTATION_MAP.md` untuk pekerjaan berikutnya.


## Penguatan Fondasi Android — 2026-12-17

- Manifest launcher diperiksa: aplikasi tidak meminta permission INTERNET, sehingga tidak ada izin jaringan yang diberikan ke aplikasi.
- android:allowBackup diubah dari true menjadi false untuk menjaga data bisnis Room tidak disertakan dalam mekanisme backup/transfer Android otomatis; backup resmi POS direncanakan melalui Tahap 11 dengan kontrol Admin.
- Struktur Kotlin + Jetpack Compose, tema, navigasi, format Rupiah, Room dan autentikasi lokal sudah terbentuk. Ini belum berarti Tahap 2 selesai: perlu CI compile terbaru, build APK checkpoint, instalasi/runtime, first launch/splash, navigasi/layout, restart/persistensi Room, dan uji offline pada vivo Y16.
- Domain/use case dan DI belum menjadi fondasi lengkap terpisah; implementasi repository lokal ada, tetapi perlu ditata/diuji bertahap tanpa menunda kebutuhan fitur bisnis.
- Status Tahap 2 tetap BERJALAN sampai acceptance gate dibuktikan.


## Android composition root — 2026-12-17

- PosAppContainer.kt menjadi composition root lokal untuk satu instance Room database dan repository customer/kucing, transaksi, serta autentikasi.
- PosApp di MainActivity.kt mengambil dependency dari container; wiring tidak lagi membuat database/repository secara terpisah di layar utama.
- Container hanya mendaftarkan dependency lokal; tidak ada HTTP, server, cloud, atau service jaringan.
- Ini menyelesaikan langkah dasar dependency composition Tahap 2, tetapi belum memenuhi acceptance gate runtime, build APK checkpoint, atau uji vivo Y16. Tahap 2 tetap berjalan.


## Checkpoint implementasi HPP & CI — 2026-12-18

- HPP eligibility hanya untuk Grooming inti, setting persentase lokal Admin/Creator, dan snapshot rate/basis harga sebelum diskon/numerator pada transaksi baru telah diimplementasikan.
- CI #263 pada commit `56982cc9191d94e70d768c3b46d780a05e1104ba` dan CI #264 pada commit `caed050c4798c9ae3a6882b4b34410739fb4d50c` sukses pada JVM unit tests. Run #264 mencakup tes bahwa perubahan rate tidak mengubah snapshot bill lama.
- Build debug APK/upload artifact pada CI #264 dilewati karena hanya dijalankan pada checkpoint manual; APK dan uji perangkat belum diverifikasi.
- Tahap 4 tetap berjalan: katalog + pengaturan HPP tersimpan/terhubung; master tarif penitipan, kamar/kapasitas, pekerja/upah, profil usaha dan metode pembayaran belum operasional.
- HPP belum final untuk laporan keuangan: aturan pembulatan Rupiah belum disepakati dan finance/report ledger belum terintegrasi. Nilai historis tidak boleh dihitung ulang dari setting terkini.
- Prioritas pengembangan selanjutnya: bangun master data yang dibutuhkan modul penitipan dan payroll melalui Room/repository/use case, kontrol Admin, audit, migration dan tes; jangan mengaktifkan form draft sebagai operasi sebelum backend tersedia.


## Implementasi awal master tarif Penitipan Room — 2026-12-18

- Ditambahkan entity singleton boarding_rate_settings untuk tarif VIP dan Normal per hari, beserta waktu dan aktor pembaruan. Nilai awal 0 berarti belum dikonfigurasi; tidak ada harga bisnis yang diasumsikan.
- Room dinaikkan ke versi 11 dengan migrasi 10→11 yang membuat tabel konfigurasi tarif secara lokal.
- DAO menyimpan tarif dan audit dalam satu transaksi; mutasi hanya diizinkan untuk akun Admin/Creator aktif di database. Penolakan akses juga diaudit.
- Repository menyediakan baca/simpan tarif, menolak nominal negatif dan sesi yang bukan sesi login aktif. Dependency didaftarkan pada PosAppContainer.
- Test Room/Robolectric ditambahkan untuk nilai awal belum dikonfigurasi, simpan/baca, audit, nominal negatif, sesi tidak valid, serta Admin nonaktif.
- Ini backend master data awal saja: belum ada UI pengaturan, tarif belum diterapkan ke perhitungan durasi/check-out penitipan, belum ada snapshot tarif pada transaksi, dan CI setelah commit batch ini masih menunggu. Tahap 4/6 tetap berjalan.


## UI master tarif Penitipan — 2026-12-18

- Screen Admin/Creator untuk mengubah tarif VIP dan Normal per hari telah ditambahkan pada `BoardingRateSettingsScreen.kt` dan dihubungkan dari menu Lainnya.
- UI membaca/menyimpan melalui repository lokal Room yang menegakkan sesi aktif, role Admin/Creator, nominal non-negatif, dan audit mutasi.
- Nilai 0 ditampilkan sebagai belum dikonfigurasi; tidak ada tarif default bisnis yang diasumsikan.
- UI menjelaskan batasan saat ini: tarif masih master data saja dan belum otomatis diterapkan ke check-in, durasi, checkout, bill, atau snapshot transaksi.
- Commit layar: `488af77bb2c70d96aae2afc52928fc1a25288795`; wiring MainActivity: `c16c3d3dcebc8ad087519163e01187747fd6d7f1`. CI untuk batch UI/wiring baru belum diverifikasi.


## CI tarif Penitipan dan koreksi audit test — 2026-12-18

- Run #270 pada commit `2274ff3d0cf2feacbf1c4839b7985eda9666b10b` gagal di JVM unit test; build APK dan upload dilewati sesuai checkpoint manual-only.
- Test repository tarif awalnya membaca audit terbaru saja, padahal setup test juga mencatat audit bootstrap. Assertion diperbaiki untuk memilih event `BOARDING_RATES_UPDATED` dari daftar audit dan memeriksa detail VIP/Normal.
- Fix test commit `a4c4aeff22a77677dedaebccef9b2b9f56e59096`. CI untuk fix dan layar/wiring terbaru belum tersedia/terverifikasi.


## CI tarif Penitipan — checkpoint terverifikasi #274 — 2026-12-18

- Run #274 pada commit `b1d591c626b6259e7bf66ded65a5502deffd8c4d` selesai sukses.
- Job `Unit tests and assemble debug APK`: JVM unit tests lulus; langkah build debug APK dan upload artifact berstatus skipped sesuai checkpoint manual-only workflow.
- Perbaikan yang diuji memperluas migrasi legacy Room hingga `MIGRATION_10_11` agar upgrade v5 ke skema v11 menyertakan tabel master tarif Penitipan.
- Ini bukti CI/JVM tests saja, bukan APK build, instalasi atau uji perangkat.
- Berikutnya: integrasi tarif Penitipan ke pencatatan check-in/checkout dan bill dengan snapshot harga/durasi; pastikan aturan 24 jam penuh + sisa minimal 6 jam, nilai VIP/Normal, relasi customer-kucing, dan audit diuji tanpa mengubah transaksi historis. Belum ada integrasi billing yang diklaim selesai.


## Status terbaru — HPP Penitipan checkout (2026-12-18; CI pending)
- Implementasi HPP Penitipan Admin/Creator terpisah dari rate Grooming: setting Room v13 dengan migration v12→v13 default 0; UI pengaturan, role/session enforcement, audit, dan snapshot pada bill checkout per kucing telah ditambahkan.
- Snapshot menyimpan rate, basis total stay, dan numerator; rate baru tidak mengubah bill lama. Tests mencakup checkout snapshot, histori rate, dan migrasi yang mempertahankan rate Grooming lama.
- Commit terakhir kode/test: `390abc48ad9c11653d440ad97ec526399ba5171f`. Actions #50233283640 pending. Status ini belum tervalidasi CI; APK dan perangkat belum diuji.
- Berikutnya setelah CI: perbaiki semua kegagalan, audit formula/pembulatan HPP yang belum diputuskan, lanjut integrasi laporan keuangan dan acceptance transaksi gabungan.

## Fokus aktif Tahap 2 — Fondasi Android (2026-12-18)

- Fokus pengerjaan aktif dialihkan ke Tahap 2 atas arahan pemilik. Pekerjaan Tahap 7 dan Tahap 9 tetap dipertahankan dan ditunda sementara.
- Audit CI menemukan blocker kompilasi pada PayrollRepository.kt: konstruksi AuditEventEntity untuk pembuatan karyawan tidak mengisi subjectUserId. Perbaikan kompatibilitas kompilasi dicatat pada commit 335582c54f455171b5c3138d63e81222b3063ab8; CI #400 masih berjalan saat catatan ini dibuat, sehingga hasilnya belum tervalidasi.
- Konfigurasi Android 12+ diperbaiki agar atribut native splash berada pada SplashTheme yang benar, bukan AppTheme; adaptive launcher icon diarahkan ke vector mark LuckyPet. Perubahan ada pada commit ca8190ea4a4b6222909beeb8129240c4a8dc751f.
- Artwork raster resmi belum terpasang; vector mark adalah fallback sementara dan tidak menggantikan artwork final dari pemilik.
- Acceptance Tahap 2 tetap menunggu CI lulus, build APK pada checkpoint, instalasi dan uji first-launch/splash/navigasi, persistensi Room setelah restart, operasi offline, serta uji perangkat fisik vivo Y16.


## Kebijakan CI JVM cepat — 2026-12-18

- Push/PR kode Android menjalankan kompilasi kode Kotlin produksi dan sumber tes JVM, tanpa mengeksekusi seluruh suite JVM yang lambat.
- Seluruh suite JVM dijalankan satu kali pada checkpoint batch logika/keamanan/database melalui Actions → Android Build → centang Run full JVM tests.
- Jika checkpoint juga memilih Build debug APK, workflow otomatis menjalankan seluruh tes JVM terlebih dahulu, baru membangun dan mengunggah APK.
- Hasil kompilasi cepat bukan bukti tes JVM lulus. Batch fitur logika/database baru boleh dinyatakan tervalidasi setelah full JVM checkpoint sukses.
- Tidak ada tes yang dihapus atau dilemahkan; perubahan ini hanya mengatur kapan suite lengkap dijalankan.


## Audit dan sinkronisasi status resmi — 2026-12-18

### Acuan dan prioritas
- ROADMAP.md adalah dokumen roadmap terperinci dan sumber status tahap pada branch kerja.
- roadmap.txt adalah ringkasan roadmap/status untuk dibaca cepat; jika rincian atau acceptance berbeda, ikuti ROADMAP.md dan RULES.md. Jangan menghapus keputusan bisnis atau acceptance gate dari dokumen utama.
- Tahap aktif: **Tahap 2 — Fondasi Android**. Tahap 7 (Keuangan dan kas) dan Tahap 9 (Pengupahan dan Kasbon) ditunda sementara, tidak dibatalkan. Tahap 4 tetap menjadi fokus lanjutan setelah acceptance Tahap 2.
- Status tahap tidak ditentukan oleh adanya screen, commit, atau compile CI semata; harus memenuhi hasil/acceptance yang tercantum.

### Audit branch dan bukti validasi
- Branch kerja: `feature/android-ui-foundation`.
- HEAD saat audit: `8f12533573901f5ed253b24a8e590f3106b9e2c6` — “Fix splash asset verification to use splash_screen.png”.
- File `scripts/verify-splash-asset.sh` sekarang memeriksa `app/src/main/res/drawable-nodpi/splash_screen.png` dan referensi `@drawable/splash_screen` pada styles.xml.
- Push pada HEAD ini memicu Batch Push Guard Test #4 dan hasilnya sukses. Itu hanya validasi helper push, bukan Android compile, JVM tests, APK, atau device acceptance.
- Run Android #403 sukses pada commit lama `e697f10ae974c271a70199a3dfe0529871ad3cd6`; jangan gunakan hasil itu sebagai bukti HEAD terbaru tervalidasi.
- Branch belum protected dan required status checks belum diaktifkan. Tidak ada merge ke main yang dilakukan.

### Status Tahap 2 — belum lulus acceptance
- Fondasi Kotlin/Compose, Room, navigation, tema/format Rupiah, local session/auth, dan composition root sudah ada dalam implementasi.
- Perbaikan navigasi dashboard, compile blocker PayrollRepository, konfigurasi splash Android 12+, adaptive icon, serta script verifikasi splash tercatat di commit sebelumnya.
- Artwork raster final belum dikonfirmasi; icon vector merupakan fallback.
- Belum terverifikasi untuk HEAD terbaru: Android compile CI, full JVM suite, debug APK checkpoint, instalasi/runtime, splash dan navigasi di vivo Y16, persistensi Room setelah restart, dan offline acceptance.
- Acceptance Tahap 2 tetap: build/install/open, alur dasar, layout/stabilitas pada vivo Y16, restart/persistensi lokal, offline, serta kesiapan fondasi arsitektur dan printer abstraction sesuai cakupan Tahap 2.

### Jalur kritis setelah sinkronisasi
1. Periksa HEAD dan CI terbaru; validasi file konfigurasi serta kode aktual terhadap roadmap.
2. Audit struktur Android, dependency composition, state/error handling, navigasi, manifest/resources, Room migration dan akses lokal; identifikasi blocker nyata, jangan membuat refactor kosmetik.
3. Perbaiki temuan aman dalam batch terkoordinasi; review diff dan tes fokus.
4. Jalankan compile CI dan full JVM checkpoint saat batch logic/DB siap; build APK hanya di milestone.
5. Penuhi device acceptance vivo Y16. Tahap 2 baru dapat dinyatakan selesai dengan bukti ini.
6. Lanjutkan Tahap 4 master data dan integrasi operasional, sambil mempertahankan Tahap 7/9 sebagai backlog tertunda.

### Konsistensi status
- Catatan historis yang menyebut Tahap 4 sebagai “fokus aktif” adalah status lama; status terbaru Tahap 2 pada bagian ini yang berlaku.
- Jangan menandai Tahap 2 selesai hanya karena CI compile sukses. Jangan menyatakan APK/device lulus tanpa bukti aktual.

 
## Implementasi lanjutan — reservasi dan backup workbook (2026-12-21)

### Reservasi penitipan
- BoardingReservationDao.kt: perubahan tanggal reservasi memeriksa sesi Admin/Creator aktif, status BOOKED, konflik kucing, stay aktif, dan kapasitas kamar pada rentang baru; perubahan dan audit dicatat dalam transaksi Room.
- BoardingReservationRepository.kt dan BoardingReservationScreen.kt: Admin/Creator dapat mengubah tanggal mulai/selesai reservasi yang belum check-in. Tarif snapshot saat pemesanan tetap dipertahankan. DP khusus reservasi belum tersedia; karena itu tidak ada penghitungan otomatis kelebihan/kekurangan pembayaran atau refund pada alur ini.

### Backup workbook otomatis (Tahap 11 — parsial)
- BackupWorkbookWriter.kt: membuat file XLSX lokal tanpa layanan/cloud dan tanpa library spreadsheet eksternal; ekspor memakai snapshot konsisten Room dan menulis file sementara sebelum menyalin ke dokumen tujuan SAF.
- Sheet workbook meliputi customer, kucing, transaksi, rincian item, pembayaran, buku kas, audit, master layanan/HPP/tarif/kamar, stay/reservasi, karyawan, kasbon, cicilan, ledger upah, dan payout. Kredensial/hash/salt akun tidak diekspor.
- BackupWorkbookRepository.kt + BackupJobDao.kt: antrean job stabil, status menunggu tujuan/retry/selesai, histori, pemilihan URI dokumen SAF, dan pencegahan ekspor paralel.
- BackupExportWorker.kt: retry ekspor lokal persisten melalui WorkManager saat aplikasi tidak berada di foreground.
- BackupManagementScreen.kt dan MainActivity.kt: kontrol Admin/Creator untuk memilih workbook, ekspor manual, melihat status, dan retry. Repository juga memeriksa sesi Admin/Creator untuk pengaturan tujuan dan ekspor manual.
- Hook pasca-mutasi terhubung ke transaksi, pembayaran, update bill, customer/kucing, buku kas, payroll, stay penitipan, dan reservasi. Jika tujuan belum dipilih, perubahan masuk antrean WAITING_DESTINATION dan diproses setelah Admin memilih workbook.
- BackupWorkbookReader.kt + BackupWorkbookRestorer.kt: restore hanya menerima workbook format LuckyPet yang versinya cocok dan kolomnya identik; membatasi ukuran/ekspansi ZIP, memetakan referensi akun berdasarkan username tanpa mengekspor hash/salt, mewajibkan autentikasi ulang Admin/Creator, membuat file pre-restore terpisah, lalu mengganti data bisnis dalam transaksi Room dengan foreign-key check. Audit lama dipertahankan dan event impor dideduplikasi karena tabel audit bersifat append-only.
- AuthRepository.kt menambahkan verifikasi kata sandi Admin/Creator untuk operasi restore dan membersihkan buffer password.
- Restore rollback otomatis jika validasi relasi atau insert gagal; akun lokal dan kredensial tidak ditimpa. Jika akun historis yang diwajibkan tidak ada, restore dibatalkan sebelum perubahan database.
- Batasan tersisa: belum ada bukti uji buka workbook, restore lintas perangkat, kegagalan provider SAF, pemulihan setelah proses dihentikan, dan acceptance perangkat. Tahap 11 tetap parsial sampai pengujian diizinkan.

Tidak ada test, build, CI, atau APK yang dijalankan untuk batch ini sesuai instruksi pemilik.


## Implementasi persediaan dan product lot (mendukung Tahap 10) — 2026-12-21

- PosDatabase schema v19 menambahkan inventory_products, inventory_movements, serta inventoryProductId dan inventoryUnitCostSnapshotRupiah pada transaction_lines melalui MIGRATION_18_19.
- Satu product ID memiliki satu harga modal tetap, harga jual, dan stok sendiri. Nama + satuan + modal yang sama diarahkan untuk menambah stok ke ID lama; nama sama dengan modal berbeda wajib menjadi ID baru. Harga modal tidak dapat diedit pada lot lama.
- Admin/Creator dapat membuat lot, menerima stok, mengubah harga jual, menonaktifkan/mengaktifkan lot, dan melihat histori mutasi. Penerimaan dari kas/rekening menjadi finance entry EXPENSE kategori PEMBELIAN_PERSEDIAAN; kategori ini dikecualikan dari beban operasional agar tidak dihitung sebagai biaya periode sebelum barang terjual.
- Penerimaan yang didanai hasil transaksi wajib memilih bill sumber yang masih aktif dan memiliki penerimaan pembayaran yang belum dialokasikan. Total pembelian tidak boleh melebihi sisa penerimaan yang tercatat; movement dan finance entry tersimpan atomik.
- Kasir dapat memilih product ID saat menyusun bill campuran. Harga jual diambil dari master, stok dikurangi dalam transaksi Room yang sama dengan penyimpanan bill, dan unit cost per ID disimpan sebagai snapshot pada transaction line serta movement. Pilihan Kasir tidak mengekspos harga modal.
- HPP barang dagang dari snapshot product ID kini ikut dihitung dalam hasil operasional terukur bersama HPP Grooming/Penitipan dan refund. Upah harian, ongkos jemput, dan penyesuaian upah terakru juga masuk beban operasional; pembayaran upah, kasbon dicairkan, dan cicilan kasbon masuk arus kas. Upah harian, ongkos jemput, dan penyesuaian upah terakru juga masuk beban operasional; pembayaran upah, kasbon dicairkan, dan cicilan kasbon masuk arus kas. Angka tetap belum merupakan laba-rugi final karena retur fisik belum membalik HPP, serta pajak/penyusutan/alokasi payroll belum lengkap.
- Backup/restore workbook memasukkan inventory_products dan inventory_movements serta memulihkan foreign-key references sesuai schema v19.
- Pembatalan bill UNPAID tanpa pembayaran kini tersedia untuk Admin/Creator dengan alasan wajib; status bill dan reversal stok semua product ID diproses dalam satu transaksi Room, dengan audit dan backup hook. Bill PARTIAL/PAID tetap tidak dapat dibatalkan lewat jalur ini karena refund memerlukan alur persetujuan dan pencatatan pengembalian dana tersendiri.
- Penyesuaian stok positif/negatif untuk stok opname sudah tersedia khusus Admin/Creator dengan alasan wajib, snapshot modal, audit, dan histori mutasi; stok tidak boleh negatif. Refund bill PARTIAL/PAID dan pembatalan+reversal stok juga tersedia khusus Admin/Creator. Write-off rusak/hilang sudah tersedia sebagai beban non-kas dengan snapshot modal dan audit. Belum diimplementasikan: retur pembelian/pemasok, retur pelanggan yang terhubung ke refund dan pembalikan HPP, serta acceptance inventory. Jangan melakukan pembatalan langsung pada database.
- Tidak ada test/build/CI dijalankan untuk batch ini sesuai instruksi pemilik.


## Hardening backup/restore input dan otorisasi — 2026-12-26

- Reader workbook sekarang menolak entri ZIP duplikat, nama/path entri berbahaya, entri di luar allowlist struktur workbook LuckyPet, ukuran/rasio kompresi yang melampaui batas, metadata versi/kolom yang tidak tepat, referensi sel tidak valid, serta indeks baris/kolom di luar batas Excel.
- Parsing memastikan nomor baris meningkat secara ketat dan referensi baris setiap sel sesuai dengan elemen baris pembungkusnya.
- Restore mengulang validasi sesi Admin/Creator dan status akun aktif langsung di dalam transaksi database sebelum penghapusan data dan sebelum commit. Kehilangan sesi atau penonaktifan akun saat restore menyebabkan rollback.
- Salinan sumber restore menangani stream yang sesekali mengembalikan pembacaan nol dan menjaga penghitung byte dari overflow.
- Pemilihan lokasi backup sekarang mewajibkan URI content provider dengan izin tulis permanen yang benar-benar tercatat; kegagalan izin ditampilkan kepada pengguna dan tidak menyimpan tujuan yang tidak dapat dipakai worker.
- Belum ada pengujian parser, SAF, restore, compile, JVM, APK, CI, atau acceptance. Implementasi belum boleh dianggap terverifikasi sampai tahap pengujian diizinkan.


### Efisiensi memori ekspor workbook — 2026-12-26

- Ekspor XLSX tidak lagi menahan seluruh XML semua sheet sebagai String di memori. Setiap sheet ditulis streaming ke file sementara, kemudian dikompresi ke workbook ZIP.
- Writer menerapkan batas jumlah baris/kolom dan ukuran per-sheet/total/archive yang selaras dengan batas reader, serta membersihkan direktori sementara saat operasi berakhir.
- Batas total sheet 149 MiB memberi ruang bagi overhead struktur workbook agar arsip tetap dapat dibaca oleh reader dengan batas dekompresi 150 MiB.
- Risiko tersisa: salinan akhir ke URI SAF masih dapat terpotong bila provider gagal di tengah penulisan; belum ada mekanisme commit atomik lintas provider. Uji ekspor, pembukaan XLSX, dan restore tetap ditunda.
