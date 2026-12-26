# Aturan Kerja — POS Luckybathgrooming

## 1. Sumber kebenaran
1. Workbook `RINCIAN LAPORAN JUNI.xlsx` adalah sumber proses bisnis awal.
2. Enam lembar: ORDER GROOMING, ORDER PENITIPAN, RINCIAN KEUANGAN, HARIAN, KALENDER JADWAL, UPAH KERJA PENITIPAN.
3. Bedakan fakta workbook, keputusan pemilik, rekomendasi teknis, dan hal yang belum diketahui.
4. Jangan mengarang tarif atau menganggap angka historis masih berlaku.
5. Jika formula/angka bertentangan, catat konflik dan minta keputusan.

## 2. Ketentuan bisnis yang diputuskan
- Grooming: Admin memasukkan persentase HPP satu kali melalui menu Pengaturan HPP. Sistem otomatis menerapkan persentase aktif pada setiap transaksi grooming baru, hanya terhadap jasa grooming (bukan add-on). Admin boleh mengubah persentase kapan saja; perubahan hanya berlaku untuk transaksi setelah perubahan. Transaksi lama mempertahankan snapshot persentase dan nominal HPP saat transaksi dibuat. Angka 30% HPP/70% income dari workbook hanya referensi historis, bukan nilai aktif otomatis.
- Penitipan: tarif berbeda menurut tipe kamar VIP/Normal.
- Satu transaksi dapat memuat gabungan item grooming, penitipan, dan transaksi lainnya.
- Operasional aplikasi: offline-only.
- Harga layanan workbook hanya referensi historis dan harus dapat dikonfigurasi.
- Tarif upah dan aturan alokasi/pembagian pekerja dapat diatur Admin; Rp5.000/ekor dari workbook hanya referensi historis.

## 3. Pengguna dan hak akses
1. Aplikasi memiliki minimal dua peran: Admin dan Kasir.
2. Admin memiliki hak akses penuh untuk mengatur seluruh aplikasi, termasuk master data, layanan/harga, akun pengguna, laporan, keuangan, pengaturan, printer, serta backup/restore.
3. Setiap kasir menggunakan akun bernama masing-masing; akun kasir tidak boleh dipakai bersama jika aktivitas perlu ditelusuri per orang.
4. Kasir dapat membuat/menjalankan transaksi, memilih item aktif, menerima/mencatat pembayaran, melihat/mencetak nota, serta menambahkan data customer dan kucing.
5. Kasir tidak boleh mengubah pengaturan admin, master data/harga, laporan laba-rugi atau laporan keuangan bulanan/tahunan, backup/restore, atau mengelola akun/hak akses pengguna lain. Pengecualian terbatas: Kasir boleh membuka laporan/catatan pengeluaran harian dan menginput pengeluaran harian untuk diperiksa Admin.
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
8. Dalam mode implementasi-terlebih-dahulu pada Bagian 13, pengujian ditunda; di luar mode tersebut, perubahan kode disertai pengujian relevan.
9. Jangan ubah aturan bisnis tanpa persetujuan pemilik.
10. Jangan lakukan tindakan berbayar, publikasi, distribusi APK, atau penghapusan data tanpa persetujuan eksplisit.

## 10. Definition of Done
Implementasi sesuai spesifikasi, pengujian relevan lulus, blocker kritis dilaporkan, dokumentasi diperbarui, perubahan tercatat di Git, dan status verifikasi dilaporkan.

## 11. Kebijakan offline
Offline-only berarti operasional tidak mengandalkan internet. Backup lokal bukan backup cloud; backup pada perangkat yang sama tetap berisiko jika perangkat hilang/rusak.


## 12. Ketentuan rinci customer, kucing, harga, dan pembayaran
### 12.1 Relasi customer-kucing

1. Relasi data adalah one-to-many: satu customer dapat memiliki banyak kucing.
2. Customer wajib sudah dipilih atau didaftarkan sebelum data kucing diinput/disimpan. Setiap cat record harus memiliki customer_id valid dan hanya terhubung ke satu customer; sistem wajib menolak penyimpanan kucing tanpa customer.
3. Jika customer belum terdaftar, alur input kucing harus mengarahkan pengguna untuk mendaftarkan customer terlebih dahulu.
4. Kasir boleh menambahkan customer dan kucing, tetapi harus membuat atau memilih customer terlebih dahulu. Saat customer dipilih, tampilkan daftar kucing terkait.
5. Satu transaksi dapat melibatkan satu atau beberapa kucing dari customer tersebut. Item umum yang tidak terkait kucing boleh memiliki cat_id null.
6. Riwayat grooming dan penitipan harus dapat ditelusuri berdasarkan customer dan kucing.

### 12.2 Peran dan batas kasir
1. Setiap kasir menggunakan akun individual dengan username sendiri.
2. Kasir boleh membuat/menjalankan transaksi gabungan, memilih item grooming/penitipan/lainnya, menerima dan mencatat pembayaran, melihat/mencetak nota, serta menambahkan data customer dan kucing.
3. Kasir tidak boleh mengubah pengaturan admin, master data/harga, laporan laba-rugi atau laporan keuangan bulanan/tahunan, backup/restore, atau mengelola akun/hak akses pengguna lain. Kasir hanya boleh mengakses dan menginput catatan pengeluaran harian yang berstatus menunggu pemeriksaan Admin.
4. Identitas kasir dicatat pada transaksi dan setiap pembayaran.
5. Batasan akses harus ditegakkan pada domain/use case dan repository/data layer yang relevan, bukan hanya melalui penyembunyian menu UI.

### 12.3 Kepemilikan harga dan master item
1. Admin adalah satu-satunya peran yang mengelola harga master.
2. Admin mengatur tarif grooming, persentase HPP grooming melalui menu Pengaturan HPP, tarif penitipan VIP dan Normal, ongkos kirim/biaya tambahan, harga produk lainnya, serta harga layanan lainnya. Persentase HPP aktif digunakan otomatis untuk transaksi grooming baru.
3. Admin mengelola kode item, nama/deskripsi, satuan, harga, dan status aktif/nonaktif.
4. Kasir hanya memilih item aktif dan memasukkan kuantitas; kasir tidak boleh menetapkan atau mengubah harga master.
5. Setiap transaksi menyimpan snapshot kode/nama item, satuan, kuantitas, harga satuan, persentase dan nominal HPP relevan, diskon/biaya, dan jumlah pada saat transaksi dibuat. Perubahan Pengaturan HPP hanya berlaku untuk transaksi setelah perubahan.
6. Perubahan harga/master tidak boleh mengubah transaksi, pembayaran, laporan historis, atau nota lama.

### 12.4 Durasi dan kapasitas penitipan
1. Perhitungan durasi dimulai dari tanggal dan waktu check-in yang dimasukkan/dicatat pada sistem.
2. Setiap 24 jam penuh sejak waktu check-in dihitung sebagai satu hari tagihan.
3. Setelah periode 24 jam penuh dihitung, sisa durasi 6 jam atau lebih dibulatkan menjadi satu hari tagihan tambahan; sisa kurang dari 6 jam tidak menambah hari tagihan.
4. Ambang 6 jam bersifat inklusif (tepat 6 jam sudah menambah satu hari tagihan).
5. Jangan mengganti aturan ini dengan hitungan jumlah malam atau sekadar selisih tanggal kalender.
5. Jumlah kamar dan kapasitas setiap tipe kamar (VIP/Normal) dapat dikonfigurasi Admin. Sistem harus memvalidasi ketersediaan dan mencegah kapasitas terlampaui.

### 12.5 Pembayaran, DP, pembatalan, dan refund
1. Admin mengatur metode pembayaran aktif: cash, transfer bank, dan QRIS, beserta detail transfer dan konfigurasi QRIS yang dibutuhkan.
2. Transaksi mendukung DP, pembayaran lanjutan/pelunasan, dan beberapa metode pembayaran dalam satu transaksi.
3. Setiap pembayaran disimpan sebagai entri terpisah dengan nominal, metode, waktu, referensi bila ada, dan pengguna yang mencatat.
4. Sistem menghitung total dibayar, sisa tagihan, dan status pembayaran dari entri pembayaran yang tersimpan.
5. DP, pelunasan, pembatalan, dan refund dicatat sesuai kondisi transaksi. Pembatalan/refund oleh Kasir hanya boleh diproses setelah persetujuan Admin.
6. Catat pemohon/pelaksana, Admin pemberi persetujuan, alasan, nominal, waktu, serta metode/referensi pembayaran atau refund.
7. Refund dicatat sebagai arus pengembalian/penyesuaian tersendiri; jangan menghapus pembayaran awal atau mengubah histori secara diam-diam.
8. Sistem wajib menerapkan approval gate Admin pada domain/use case, bukan hanya UI.

## 13. Perubahan tanggal penitipan setelah pembayaran
1. Jika customer mengubah tanggal penitipan setelah membayar DP atau pembayaran lain, sistem menghitung ulang biaya berdasarkan jadwal baru dan menampilkan selisih/kelebihan atau kekurangan pembayaran.
2. Perlakuan atas kelebihan pembayaran sepenuhnya diputuskan Admin berdasarkan kondisi transaksi. Sistem tidak otomatis mengubahnya menjadi kredit, saldo pelanggan, atau refund.
3. Admin dapat menentukan tindakan sesuai kondisi kasus; keputusan dan alasannya wajib dicatat bersama nominal, waktu, identitas Admin, serta referensi transaksi.
4. Jika tindakan berupa refund, tetap terapkan approval dan pencatatan refund terpisah; histori pembayaran awal tidak boleh dihapus.

## 14. Profil usaha dan konfigurasi upah
1. Admin dapat mengatur nama usaha, alamat, nomor telepon, email, dan nomor rekening bank untuk ditampilkan pada nota/laporan yang relevan.
2. Simpan nilai konfigurasi usaha secara lokal. Jangan memasukkan nilai aktual, nomor rekening, atau data privat ke repository.
3. Admin dapat mengatur tarif upah pekerja dan aturan distribusi/alokasinya. Rumus rinci yang belum ditentukan tidak boleh di-hardcode.


## 15. Laporan keuangan dan pencatatan pengeluaran oleh Admin
1. Admin memiliki akses penuh ke laporan harian, bulanan, dan tahunan, termasuk laba-rugi dan seluruh rincian keuangan. Kasir hanya boleh mengakses laporan/catatan pengeluaran harian; Kasir tidak boleh melihat pendapatan, laba-rugi, saldo keuangan menyeluruh, atau laporan bulanan/tahunan.
2. Setiap periode laporan menampilkan ringkasan dan rincian yang dapat ditelusuri ke transaksi atau catatan sumber: pendapatan, HPP/biaya langsung yang telah ditentukan, pengeluaran operasional, laba/rugi, penerimaan pembayaran, pengeluaran kas, dan saldo/posisi dana yang relevan.
3. Laporan laba-rugi dihitung dengan rumus: pendapatan usaha - HPP/biaya langsung - beban operasional = laba/rugi bersih operasional. Komponen yang belum memiliki aturan atau nilai yang disetujui tidak boleh dikarang atau dihitung ganda.
4. Kasir dapat menginput pengeluaran harian dengan tanggal/waktu, kategori yang disediakan, uraian/tujuan, nominal rupiah, metode/sumber dana, penerima/bukti/referensi bila ada, dan identitas Kasir. Catatan Kasir berstatus MENUNGGU PEMERIKSAAN dan belum masuk ke laporan keuangan final/laba-rugi sebelum disahkan Admin. Admin memeriksa keabsahan, bukti, kategori, dan nominal lalu menyetujui atau menolak dengan alasan. Admin juga dapat mencatat pengeluaran sendiri. Koreksi/pembatalan wajib memiliki jejak audit.
5. Kategori pengeluaran dapat dikelola Admin. Bedakan biaya operasional, biaya langsung/HPP, pembelian persediaan, pembelian aset/peralatan, dan perpindahan dana/modal. Klasifikasi menentukan apakah catatan memengaruhi laba-rugi, persediaan/aset, atau hanya arus kas.
6. Admin dapat mencatat modal awal/tambahan dan penggunaan/alokasi dana modal secara terpisah. Setoran modal bukan pendapatan usaha dan penggunaan dana bukan otomatis beban laba-rugi; perlakuannya mengikuti klasifikasi transaksi sebenarnya.
7. Hindari pencatatan ganda: pengeluaran yang sudah tercatat sebagai pembelian/transaksi atau pembayaran tidak boleh dimasukkan lagi sebagai beban tanpa hubungan/referensi yang jelas.
8. Laporan periode harus membedakan tanggal transaksi/terjadinya pendapatan atau biaya dari tanggal uang diterima/dibayarkan. Dasar pengakuan final untuk kondisi khusus yang belum ditetapkan harus dapat dikonfigurasi/ditentukan sebelum implementasi akuntansi final.
9. Laporan harian, bulanan, dan tahunan dapat ditinjau dan diekspor/dicetak sebagai PDF; data sumber tetap tersimpan lokal dan offline.
10. Status catatan pengeluaran minimal MENUNGGU PEMERIKSAAN, DISETUJUI, atau DITOLAK. Hanya catatan DISETUJUI yang masuk ke laporan keuangan final. Simpan penginput, pemeriksa/approver Admin, waktu pemeriksaan, alasan keputusan, dan metadata perubahan. Semua koreksi/pembatalan memiliki audit trail; catatan tidak dihapus diam-diam.

## 16. Dasar pengakuan pendapatan dan pencatatan modal
1. Dasar pengakuan pendapatan menggunakan basis kas: pendapatan dicatat pada tanggal uang benar-benar diterima. DP, pembayaran sebagian, dan pelunasan masing-masing diakui pada tanggal penerimaan masing-masing.
2. Pembayaran yang belum diterima bukan pendapatan yang telah diterima; tampilkan sebagai tagihan/piutang atau sisa pembayaran secara terpisah. Jangan mengakui nilai transaksi penuh hanya karena layanan telah selesai.
3. Refund yang telah disahkan dan benar-benar dibayarkan dicatat sebagai pengurang penerimaan/pendapatan terkait dan arus kas keluar pada tanggal refund, dengan referensi ke transaksi/pembayaran asal. Pembatalan tanpa refund tidak boleh otomatis membuat pengeluaran kas.
4. Admin wajib dapat mencatat modal awal dan setiap penambahan modal, serta penarikan/pengurangan modal bila terjadi. Catat tanggal/waktu, nominal, jenis, sumber dana/metode, keterangan, referensi/bukti bila ada, dan identitas Admin.
5. Saldo modal berjalan dihitung dari modal awal ditambah penambahan modal dikurangi penarikan modal yang tercatat. Setoran modal bukan pendapatan usaha; penarikan modal bukan beban operasional.
6. Setiap pengajuan pengeluaran oleh Kasir wajib menyertakan bukti pendukung berupa lampiran foto/dokumen atau bukti digital yang dapat disimpan lokal. Sistem tidak boleh mengirim pengajuan ke antrean pemeriksaan jika bukti belum dilampirkan. Admin dapat menolak bukti yang tidak sah/tidak terbaca dengan alasan.
7. Bukti pengeluaran disimpan secara lokal dan dihubungkan ke catatan pengeluaran; backup/restore harus mencakup lampiran agar riwayat tetap dapat diverifikasi.

## Alokasi dana dan batas penggunaan oleh Kasir
- Setiap penerimaan uang langsung dicatat sebagai entri penerimaan tersendiri pada tanggal/waktu uang benar-benar diterima.
- Admin adalah satu-satunya pihak yang menetapkan alokasi dana: tujuan/kategori, nominal/batas, sumber dana, periode berlaku, dan Kasir/petugas yang diberi kewenangan.
- Kasir hanya boleh menggunakan dana yang sudah dialokasikan dan disetujui Admin. Dana yang belum dialokasikan/disetujui tidak boleh digunakan Kasir.
- Penggunaan tidak boleh melebihi sisa alokasi yang tersedia. Sistem harus mengurangi sisa alokasi berdasarkan penggunaan yang tercatat dan mencegah pemakaian ganda/melebihi batas.
- Setiap penggunaan dana tetap wajib dicatat oleh Kasir dengan tujuan, nominal, tanggal/waktu, metode pembayaran, dan bukti pendukung. Bukti wajib dilampirkan sebelum pengajuan pengeluaran dikirim.
- Persetujuan alokasi dana bukan pengesahan bukti pengeluaran. Admin tetap memeriksa keabsahan setiap realisasi pengeluaran dan menyetujui/menolak dengan alasan; hanya realisasi yang disetujui masuk laporan pengeluaran final.
- Perubahan, penambahan, pembatalan, atau penarikan alokasi hanya dapat dilakukan Admin dan harus menyimpan riwayat audit. Sisa alokasi dan realisasi harus dapat ditelusuri.
- Hak akses dan batas alokasi wajib ditegakkan pada lapisan domain/use case/database, bukan hanya dengan menyembunyikan menu.


## Pengaturan dinamis Admin, QRIS, autentikasi, dan ekspor laporan
1. Admin dapat memasukkan dan mengubah tarif grooming serta tarif penitipan untuk kamar VIP dan Normal kapan saja melalui pengaturan aplikasi. Nilai baru berlaku untuk transaksi/reservasi baru setelah disimpan; transaksi dan reservasi lama mempertahankan snapshot tarif yang telah disepakati.
2. Admin dapat mengatur sumber dana yang tersedia untuk alokasi kepada Kasir kapan saja. Setiap perubahan sumber dan alokasi harus memiliki identitas Admin, waktu, dan audit trail. Kasir tetap hanya dapat menggunakan dana yang telah dialokasikan dan disetujui Admin.
3. Admin dapat memasukkan dan mengubah kebijakan DP hangus, pembatalan, dan penalti kapan saja melalui pengaturan. Kebijakan yang berlaku pada saat transaksi/reservasi dibuat harus disimpan sebagai snapshot; perubahan kebijakan tidak diterapkan surut pada transaksi/reservasi lama. Penerapan pada kasus khusus tetap mengikuti keputusan Admin dan wajib tercatat.
4. Admin dapat mengunggah/mengganti gambar QRIS. Gambar disimpan di penyimpanan lokal aplikasi dan dapat ditampilkan Kasir saat customer akan membayar. Menampilkan QRIS tidak memerlukan internet; aplikasi hanya mencatat pembayaran setelah Kasir memperoleh konfirmasi pembayaran sesuai prosedur usaha. Jangan menganggap tampilan QRIS sebagai bukti pembayaran berhasil.
5. Autentikasi lokal menggunakan ID pengguna dan password. Setiap aktivitas penting harus mencatat identitas akun. Password tidak boleh disimpan dalam bentuk teks biasa; gunakan penyimpanan hash password yang aman. Kebijakan penguncian akun dan pemulihan akses Admin perlu dirancang sebelum implementasi autentikasi.
6. Laporan harian, bulanan, dan tahunan tersedia secara offline dan dapat diekspor menjadi PDF. File PDF dibuat dari data lokal sesuai hak akses; laporan keuangan lengkap hanya dapat diekspor Admin.
7. Uji kompatibilitas printer Bluetooth 58/80 mm ditunda ke tahap pengujian perangkat.
8. Acceptance testing end-to-end untuk transaksi gabungan, pembayaran parsial, refund, dan pemulihan data ditunda ke tahap pengujian akhir; penundaan tidak menghapus kewajiban pengujian sebelum rilis.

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


## 14. Keputusan pemilik — pencadangan otomatis transaksi ke Excel perangkat
1. Setiap transaksi atau pembayaran yang berhasil disimpan ke database lokal wajib otomatis dimasukkan ke dokumen workbook Excel LuckyPet POS pada penyimpanan dokumen perangkat yang dipilih pengguna.
2. File cadangan harus berada di lokasi dokumen bersama/perangkat yang berada di luar direktori privat aplikasi (misalnya folder Documents yang dipilih melalui Android Storage Access Framework/SAF), agar file tidak ikut terhapus ketika aplikasi di-uninstall.
3. Database Room tetap menjadi sumber data operasional utama. Penulisan ke Room harus berhasil terlebih dahulu; kegagalan ekspor Excel tidak boleh membatalkan atau menggandakan transaksi/pembayaran yang sudah tersimpan.
4. Aplikasi menyediakan antrean/status ekspor yang dapat dicoba ulang. Setiap entri menggunakan ID transaksi/pembayaran stabil agar retry tidak menghasilkan baris duplikat. Saat aplikasi aktif kembali, sistem memeriksa dan mengekspor semua perubahan yang belum tercadangkan.
5. Workbook diperbarui dengan data terstruktur dan relasi yang dapat direkonstruksi, minimal mencakup transaksi, detail item, pembayaran, customer, kucing, serta pembatalan/refund dan jejak persetujuannya jika modul tersebut tersedia.
6. Pengaturan awal wajib meminta pengguna memilih/membuat dokumen atau lokasi cadangan melalui pemilih dokumen Android. Status terakhir, waktu ekspor sukses, dan jumlah perubahan tertunda harus terlihat bagi Admin.
7. Admin memiliki kontrol ekspor ulang, pemeriksaan status, pemilihan ulang tujuan, serta pemulihan (restore) dari workbook yang tervalidasi. Restore wajib meminta konfirmasi dan membuat cadangan kondisi saat ini terlebih dahulu bila memungkinkan.
8. Bila perangkat offline, proses tetap berjalan karena ekspor dilakukan lokal. Bila file tidak dapat ditulis, tampilkan peringatan yang jelas dan pertahankan antrean sampai berhasil.
9. File Excel merupakan salinan cadangan, bukan pengganti database Room dan bukan bukti bahwa restore sudah teruji. Uji ekspor, retry, anti-duplikasi, uninstall/reinstall, dan restore wajib dilakukan sebelum rilis.
10. File pada perangkat yang sama tetap berisiko hilang jika perangkat rusak/hilang atau file dihapus. Aplikasi tidak boleh menyebut backup perangkat sebagai backup cloud.
11. Setelah uninstall, file dokumen bersama tetap ada, tetapi izin akses aplikasi sebelumnya dapat dicabut Android; setelah instalasi ulang pengguna mungkin perlu memilih kembali file melalui pemilih dokumen untuk restore/kelanjutan pencadangan.


## 13. Model otoritas dan standar keamanan empat peran

Hierarki otoritas: **CREATOR → ADMIN → KASIR / KARYAWAN**. CREATOR adalah otoritas sistem tertinggi; ADMIN mengelola bisnis; KASIR menjalankan transaksi; KARYAWAN menjalankan tugas operasional terbatas.

1. **CREATOR** tidak boleh dibuat melalui menu Admin atau alur pembuatan staf biasa. Pembuatan/aktivasi hanya melalui mekanisme khusus yang dilindungi. Akun Creator dilindungi dari penonaktifan melalui pengelolaan staf biasa.
2. **ADMIN** mengelola operasional dan konfigurasi bisnis serta akun Kasir/Karyawan sesuai kebijakan. Admin tidak boleh menghapus, mengubah diam-diam, atau menonaktifkan jejak audit. Perubahan harga/master, HPP/tarif, refund, pengeluaran, alokasi dana, dan perubahan akun/hak akses wajib menghasilkan catatan audit yang dapat ditelusuri.
3. **KASIR** boleh mengajukan pembatalan/refund, tetapi tidak boleh menyetujui permintaan refund yang diajukan atau diprosesnya sendiri. Persetujuan harus dilakukan Admin/otoritas lain yang berwenang dan berbeda dari pemohon/pelaksana.
4. **KARYAWAN** hanya boleh melihat data pribadi miliknya dan tugas/penugasan yang relevan. Karyawan tidak boleh mengakses seluruh data bisnis, data pelanggan yang tidak diperlukan, transaksi, pembayaran, atau laporan keuangan menyeluruh.
5. Penonaktifan akun bukan penghapusan. Akun yang dinonaktifkan tidak dapat login, tetapi identitas, transaksi, pembayaran, penugasan, dan audit historis tetap tersimpan serta dapat ditelusuri.
6. Otorisasi wajib diperiksa pada use case/domain dan repository/data layer untuk setiap operasi sensitif. Menyembunyikan tombol/menu UI bukan kontrol keamanan yang memadai.
7. Operasi sensitif meminta autentikasi ulang atau verifikasi kredensial terkini, minimal untuk restore, perubahan password, dan persetujuan refund. Kegagalan verifikasi membatalkan operasi.
8. Audit trail bersifat append-only dari sisi aplikasi: koreksi dilakukan dengan entri koreksi/reversal baru, bukan menghapus atau menimpa kejadian lama. Catat aktor, peran, waktu, tindakan, objek/ID, alasan, dan nilai sebelum/sesudah bila relevan.
9. Setiap akses ditolak secara default jika peran/identitas tidak valid atau izin tidak eksplisit. Hak Creator tidak diwariskan kepada Admin.
10. Perubahan peran, aktivasi/nonaktif akun, reset password, dan tindakan administratif harus mencatat aktor serta hasilnya. Jangan menyimpan password, token, atau kredensial dalam audit log.


## Keputusan final — Pengupahan dan Kasbon Karyawan (2026-12-18)

### Cakupan modul Tahap 9
- Data karyawan menyimpan identitas, status aktif/nonaktif, dan riwayat yang tetap dipertahankan.
- Upah harian adalah nominal tetap per karyawan yang ditetapkan Admin. Hak upah harian tidak dihapus atau dikurangi hanya karena omzet/dana periode tersebut belum mencukupi.
- Komponen perhitungan upah yang ditampilkan terpisah: upah harian, HPP Grooming, HPP Penitipan, dan ongkos yang menjadi hak karyawan. HPP Grooming dan HPP Penitipan mengikuti nominal/snapshot dari transaksi sumber; ongkos mengikuti kejadian dan karyawan yang benar-benar berhak.
- Saldo kekurangan upah dicatat per karyawan sebagai saldo berjalan (carry-forward). Kekurangan dibawa ke hari berikutnya dan riwayat pembentukan maupun pengurangannya tidak boleh dihapus.
- Kasbon adalah pinjaman/uang muka kepada karyawan. Tidak ada batas nominal maksimum yang ditetapkan oleh aturan bisnis ini.
- Input/pencatatan dan persetujuan kasbon dilakukan oleh Admin. Setiap pemberian kasbon menyimpan karyawan, nominal, tanggal/waktu, Admin pencatat/penyetuju, dan keterangan/referensi bila ada.
- Kasbon memiliki saldo kewajiban per karyawan serta riwayat pemberian, cicilan/potongan, dan pelunasan. Kasbon tidak boleh dicampur sebagai pengeluaran operasional umum tanpa relasi ke karyawan.
- Saat upah akan dibayarkan, sistem menghitung upah kotor terlebih dahulu, lalu Admin menentukan nominal cicilan/potongan kasbon. Cicilan boleh sebagian atau seluruh saldo kasbon, baik ketika upah cukup maupun tidak cukup untuk melunasi seluruh kasbon.
- Potongan kasbon dari pembayaran upah tidak boleh melebihi upah kotor yang tersedia. Pembayaran bersih tidak boleh negatif. Sisa kasbon tetap menjadi saldo kewajiban dan dibawa ke periode berikutnya.
- Setiap penghitungan upah, pembayaran upah, potongan kasbon, perubahan saldo, dan persetujuan harus memiliki jejak audit. Riwayat lama tidak dihapus; koreksi dilakukan melalui catatan koreksi/reversal.

### Rumus dan contoh nominal
`Upah kotor = Upah harian + HPP Grooming + HPP Penitipan + Ongkos`

`Dibayarkan = Upah kotor - Potongan kasbon`

Contoh perhitungan yang diberikan pemilik:
- Upah harian: Rp50.000
- HPP Grooming: Rp80.000
- HPP Penitipan: Rp20.000
- Ongkos: Rp15.000
- Upah kotor: Rp165.000
- Saldo kasbon sebelum potongan: Rp40.000
- Potongan kasbon: Rp40.000
- Dibayarkan: Rp125.000

Nominal di atas adalah contoh perhitungan yang diberikan pemilik, bukan tarif global yang boleh di-hardcode. Upah harian tetap mengikuti pengaturan Admin; HPP mengikuti nilai transaksi/snapshot sumber; ongkos mengikuti catatan kejadian yang sah.

### Aturan validasi
- Potongan kasbon harus bernilai nol atau positif, tidak boleh melebihi upah kotor yang tersedia, dan tidak boleh melebihi saldo kasbon yang masih terutang.
- Setelah potongan dicatat, saldo kasbon berkurang sebesar potongan tersebut dan saldo upah yang dibayarkan berkurang pada jumlah yang sama.
- Jika kasbon masih tersisa, saldo tersebut tetap tampil pada riwayat karyawan untuk periode berikutnya. Tidak ada pembayaran upah negatif.


## 13. Mode implementasi terlebih dahulu (instruksi pemilik sementara)
1. Sampai pemilik memberi instruksi untuk mulai menguji, lewati seluruh tes: unit, integrasi, UI, acceptance, perangkat, dan build APK yang hanya bertujuan menguji.
2. Prioritaskan penyelesaian struktur dan implementasi kode seluruh tahap roadmap, termasuk integrasi antarmodul, dependensi, hak akses, persistensi, serta aturan bisnis.
3. Jangan menyatakan tahap selesai hanya karena file, entity, atau kerangka UI sudah dibuat; alur domain dan penyimpanan yang diperlukan harus benar-benar terhubung.
4. Pemeriksaan sumber secara statis boleh dilakukan untuk memahami dan memperbaiki kode, tetapi jangan menjalankan test task, benchmark, emulator, atau APK build sebelum instruksi pengujian diberikan.
5. Setelah implementasi semua tahap selesai, berhenti pada checkpoint implementasi dan tunggu instruksi pemilik untuk memulai rangkaian pengujian.
6. Jangan mengirim laporan kemajuan sementara. Laporan operasional disampaikan setelah pengujian diizinkan dan APK terbukti siap dioperasikan.
7. Aturan ini bersifat sementara dan hanya dapat diakhiri oleh instruksi pemilik.

## 17. Workflow pengembangan efisien — Batch Development & Final Testing (2026-12-19)

1. Tujuan workflow ini adalah mengurangi waktu tunggu pengembangan tanpa menurunkan kualitas, integritas data, keamanan, atau kriteria kesiapan rilis.
2. Audit kebutuhan, struktur proyek, dependensi, dan acceptance criteria sebelum implementasi batch besar. Rencanakan urutan fitur dan titik integrasi agar perubahan saling kompatibel.
3. Implementasikan kode secara terkelompok dan berurutan sampai lingkup fitur/checkpoint yang direncanakan selesai. Hindari menghentikan setiap perubahan kecil untuk menjalankan full JVM test atau build APK.
4. Perubahan kecil/UI dapat menggunakan review, pemeriksaan statis, atau compile/check terarah jika tersedia dan relevan. Perubahan domain, database, rumus keuangan, keamanan, atau integrasi tetap harus mendapat pengujian terarah yang memadai pada tahap implementasi terkait.
5. Jalankan full JVM test, pengujian integrasi, dan build APK pada checkpoint besar serta setelah batch implementasi utama selesai; jalankan lagi bila perbaikan berdampak pada hasil pengujian.
6. Hindari clean build dan build APK penuh berulang jika tidak diperlukan. Manfaatkan Gradle cache dan hasil pemeriksaan yang masih valid; jangan mengulang pemeriksaan tanpa alasan teknis.
7. Pengujian akhir wajib mencakup acceptance criteria fitur yang diimplementasikan, alur transaksi gabungan, pembayaran parsial/DP dan pelunasan, refund/cancel sesuai hak akses, integritas data, backup/restore, serta kompatibilitas perangkat/printer sesuai lingkup rilis.
8. Jika pengujian menemukan error, lakukan diagnosis, perbaikan terkelompok, lalu ulangi pengujian yang terdampak dan verifikasi akhir. Jangan menyatakan lulus berdasarkan build saja.
9. Pengujian tidak dihapus, tidak dianggap opsional, dan tidak boleh ditunda melewati keputusan rilis. Aplikasi tidak dinyatakan siap rilis sebelum pengujian relevan dan acceptance akhir lulus serta bukti/statusnya dilaporkan.
10. Workflow ini mengatur frekuensi dan pengelompokan pengujian; tidak mengubah aturan bisnis, keamanan, Definition of Done, atau kewajiban persetujuan yang sudah tercantum dalam RULES.md.


## 18. Batch pengerjaan repository (instruksi pemilik 2026-12-26)
1. Setiap perintah `p/P` memberi izin satu batch kerja aktif hingga 10.000 langkah konkret; lanjutkan sebanyak mungkin pekerjaan yang aman dan independen dalam giliran tersebut. Jangan berhenti setelah 10 langkah dan jangan meminta perintah `p` lagi di tengah batch. Jangan kirim laporan kemajuan sebelum sekurang-kurangnya 1.000 langkah konkret batch selesai.
2. Jika satu langkah terhambat, catat hambatannya lalu lanjutkan tugas lain yang tidak bergantung pada langkah tersebut.
3. Maksimal satu Pull Request aktif untuk pekerjaan LuckyPet POS. Satu PR harus mengelompokkan minimal 10 task konkret selama CI tidak merah; jika CI merah, PR boleh memuat task lebih sedikit untuk memperbaiki blocker.
4. Pemilik telah memberikan izin merge. Merge hanya setelah cakupan PR siap, konflik terselesaikan, tidak ada CI merah yang diketahui, dan tidak ada perubahan berisiko/aturan bisnis yang belum disetujui. Izin ini tidak mengizinkan force-push atau perubahan security kritis secara otomatis.
5. Sampai ada instruksi baru, jangan build APK, jangan jalankan tes JVM, dan jangan menjalankan tes/CI lain. Pemeriksaan source secara statis diperbolehkan.
6. Jangan mengklaim task, PR, merge, atau acceptance selesai tanpa bukti GitHub/source yang sesuai. Jangan mengaku bekerja di latar belakang setelah giliran aktif berakhir.
7. Baca `WORK_BASELINE.md`, `RULES.md`, `roadmap.txt`, dan bagian relevan `ROADMAP.md` sebelum setiap batch; perbarui baseline setelah perubahan kode nyata.
