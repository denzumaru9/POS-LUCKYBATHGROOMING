# Status Keputusan dan Aturan Bisnis — POS Luckybathgrooming

Dokumen ini membedakan keputusan pemilik yang sudah final dari hal yang masih memerlukan konfirmasi. Jangan mengubah keputusan final menjadi pertanyaan terbuka.

## Keputusan yang sudah ditetapkan

### Operasional dan transaksi
- Aplikasi Android beroperasi offline-only; tidak bergantung pada server/cloud atau sinkronisasi internet.
- Satu transaksi induk dapat memuat item grooming, penitipan, dan item lainnya dalam satu nomor transaksi, satu tagihan, dan satu riwayat pembayaran.
- Satu customer dapat memiliki banyak kucing; setiap kucing terhubung ke satu customer.
- Customer wajib dipilih atau didaftarkan sebelum input/penyimpanan kucing. Sistem harus menolak penyimpanan kucing tanpa customer_id valid; jika customer belum ada, arahkan pengguna membuat customer terlebih dahulu.
- Kasir boleh menambahkan customer dan kucing.
- Harga master dikelola Admin; Kasir hanya memilih item aktif dan memasukkan kuantitas.
- Snapshot harga dan rincian transaksi harus mempertahankan nilai historis.

### Grooming dan penitipan
- Admin cukup memasukkan persentase HPP grooming satu kali melalui menu Pengaturan HPP; sistem menerapkannya otomatis pada transaksi grooming baru.
- Admin boleh mengubah persentase kapan saja. Perubahan hanya berlaku untuk transaksi setelah perubahan; transaksi lama mempertahankan snapshot persentase dan nominal HPP saat transaksi dibuat.
- HPP hanya diterapkan pada jasa grooming, bukan add-on/treatment tambahan. Angka 30% HPP / 70% income dari workbook hanya referensi historis, bukan nilai aktif otomatis.
- Tarif penitipan berbeda untuk kamar VIP dan Normal; tarif dikelola Admin.
- Durasi penitipan dimulai dari tanggal dan waktu check-in yang dimasukkan/dicatat.
- Setiap 24 jam penuh sejak waktu check-in dihitung sebagai satu hari tagihan; sisa durasi 6 jam atau lebih (termasuk tepat 6 jam) menambah satu hari tagihan, sedangkan sisa kurang dari 6 jam tidak menambah hari.
- Jumlah kamar dan kapasitas per tipe kamar dapat dikonfigurasi Admin; sistem harus memvalidasi ketersediaan.
- Tarif upah dan aturan distribusi/alokasi pekerja dapat dikonfigurasi Admin. Rp5.000/ekor dari workbook adalah referensi historis, bukan tarif aktif yang otomatis berlaku.

### Pembayaran dan otorisasi
- Admin mengatur metode pembayaran Cash, transfer bank, dan QRIS beserta detail konfigurasinya.
- Transaksi mendukung DP, pembayaran lanjutan/pelunasan, dan kombinasi beberapa metode pembayaran.
- Setiap pembayaran dicatat terpisah dengan nominal, metode, waktu, referensi/detail, dan pengguna pencatat.
- Kasir hanya boleh memproses pembatalan/refund setelah persetujuan Admin.
- Implementasi saat ini membatasi tindakan refund/pembatalan bill berbayar kepada Admin/Creator: refund sebagian/penuh, alasan wajib, metode/referensi, audit, saldo pembayaran bersih, invoice, laporan, dan backup. Kasir belum memiliki layar antrean permintaan; akses Kasir ditutup sampai pemohon/approver terpisah tersedia. Jangan membuka akses Kasir sebelum alur request dan konflik pemohon-approver dibuat.
- Catat pemohon/pelaksana, Admin pemberi persetujuan, alasan, nominal, waktu, dan metode/referensi. Pembayaran awal tidak boleh dihapus; refund adalah catatan terpisah.
- Jika tanggal penitipan diubah setelah DP/pembayaran, sistem menghitung ulang biaya. Seluruh perlakuan atas kelebihan pembayaran ditentukan Admin berdasarkan kondisi transaksi. Tidak ada konversi otomatis menjadi kredit atau refund. Keputusan dan alasannya harus memiliki jejak audit.

### Status implementasi profil usaha dan printer
- Profil usaha lokal sudah tersambung ke Room, menu Admin/Creator, audit, backup/restore, dan header faktur PDF.
- Nilai awal mengikuti referensi `nota vanilla.pdf`: Lucky Cat Care; Jl. Situdarma No. 2, Kel. Cijagra, Kec. Lengkong; 083820592907; Luckybathgrooming@gmail.com. Nomor rekening dapat diatur Admin.
- Faktur PDF menyimpan snapshot kode dan satuan item pada setiap baris, serta menampilkan customer/kucing, pembayaran, dan sisa tagihan.
- Cetak memakai abstraksi `InvoicePrinter` melalui Android Print Framework. Ini belum membuktikan kompatibilitas printer thermal Bluetooth/USB, lebar kertas 58/80 mm, atau protokol ESC/POS langsung. Pengaturan perangkat, salinan, auto/manual print, dan uji perangkat tetap tertunda.
- Header logo pada PDF saat ini berupa ilustrasi vektor sederhana, bukan artwork final yang dapat diubah dari menu profil.

### Profil usaha
- Admin dapat mengatur nama usaha, alamat, telepon, email, dan nomor rekening bank untuk nota/laporan.
- Nilai aktual dan data privat profil usaha disimpan lokal, tidak ditaruh di repository.

## Hal yang masih perlu dikonfirmasi
1. Tarif grooming dan tarif penitipan VIP/Normal yang berlaku saat ini.
3. Aturan rinci penetapan penerima/alokasi HPP Grooming, HPP Penitipan, atau ongkos ketika satu pekerjaan melibatkan lebih dari satu karyawan; jangan membuat pembagian otomatis tanpa keputusan pemilik.
4. Kebijakan biaya pembatalan, penalti, atau DP hangus (jika ada); jangan mengasumsikan kebijakan.
5. Detail operasional QRIS yang dapat digunakan secara offline/lokal dan kompatibilitas perangkat/printer terkait.
6. Kebijakan pengakuan pendapatan dan biaya untuk laporan laba-rugi (berdasarkan tanggal transaksi/layanan selesai atau tanggal pembayaran) pada kasus DP, pembayaran bertahap, dan penitipan yang melintasi periode.
7. Daftar kategori biaya/pengeluaran dan klasifikasi pembelian persediaan/aset yang akan dipakai Admin; jangan menganggap semua penggunaan dana modal sebagai beban.
8. Apakah pemilik menghendaki pencatatan modal awal/tambahan dan saldo modal berjalan selain pencatatan pengeluaran operasional.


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


## Pedoman
- Jangan hardcode nilai atau kebijakan yang masih terbuka.
- Jangan menafsirkan rekomendasi sebagai keputusan pemilik.
- Jika keputusan baru diberikan, pindahkan dari daftar terbuka ke bagian keputusan final dan selaraskan RULES.md, SYSTEM_FLOW.md, ROADMAP.md, serta README.md.


## Keputusan baru: laporan dan input keuangan Admin
- Admin memerlukan laporan harian, bulanan, dan tahunan, termasuk perhitungan laba/rugi.
- Admin dapat memasukkan pengeluaran dan penggunaan/alokasi dana/modal dengan tanggal, kategori, uraian, nominal, sumber/metode dana, serta identitas pencatat.
- Pengeluaran harus diklasifikasikan agar biaya operasional, HPP/biaya langsung, persediaan, aset, dan perpindahan dana tidak tercampur.
- Setoran modal bukan pendapatan usaha; penggunaan modal tidak otomatis menjadi beban laba-rugi. Laporan arus kas dan laba-rugi harus dibedakan.
- Kasir boleh mengakses laporan/catatan pengeluaran harian dan menginput pengeluaran harian. Setiap input Kasir berstatus menunggu pemeriksaan dan pengesahan Admin.
- Kasir tidak boleh melihat pendapatan, laba-rugi, saldo keuangan menyeluruh, atau laporan bulanan/tahunan.
- Admin memeriksa bukti, nominal, kategori, dan kewajaran pengeluaran; Admin menyetujui atau menolak dengan alasan. Hanya catatan yang disetujui masuk ke laporan keuangan final dan laba-rugi.


## Keputusan baru: akses laporan pengeluaran harian oleh Kasir
- Kasir dapat membuka daftar/laporan pengeluaran harian dan memasukkan catatan pengeluaran harian.
- Input Kasir wajib menyimpan tanggal/waktu, kategori, uraian, nominal, metode/sumber dana, bukti atau referensi bila ada, serta identitas Kasir.
- Setiap input Kasir berstatus MENUNGGU PEMERIKSAAN sampai Admin memeriksa dan menyetujui atau menolaknya dengan alasan.
- Hanya pengeluaran berstatus DISETUJUI yang masuk ke laporan keuangan final dan perhitungan laba-rugi.
- Kasir tidak dapat menyetujui catatan sendiri, mengubah hasil pemeriksaan Admin, melihat pendapatan/laba-rugi/saldo keuangan menyeluruh, atau membuka laporan bulanan/tahunan.
- Admin tetap dapat menginput pengeluaran dan mengelola kategori serta melakukan koreksi/reversal dengan audit trail.

## Keputusan final: basis pendapatan, modal, dan bukti pengeluaran
- **Pendapatan diakui saat uang diterima (basis kas).** DP, pembayaran sebagian, dan pelunasan menjadi pendapatan pada tanggal masing-masing penerimaan, bukan pada tanggal layanan selesai.
- Tagihan atau sisa pembayaran yang belum diterima ditampilkan terpisah dan tidak dihitung sebagai pendapatan yang sudah diterima.
- Refund yang benar-benar dibayarkan dan disahkan dicatat sebagai pengurang penerimaan/pendapatan terkait dan arus kas keluar pada tanggal refund; harus tertaut ke pembayaran/transaksi asal.
- **Admin wajib mencatat modal awal dan tambahan modal.** Sistem menghitung saldo modal berjalan: modal awal + tambahan modal - penarikan modal. Setoran modal bukan pendapatan usaha dan penarikan modal bukan beban operasional.
- **Bukti pengeluaran dari Kasir wajib dilampirkan sebelum pengajuan dikirim.** Lampiran dapat berupa foto/dokumen atau bukti digital yang disimpan lokal dan terhubung ke catatan pengeluaran. Tanpa lampiran, pengajuan tidak dapat dikirim untuk pemeriksaan Admin.
- Admin dapat menolak bukti yang tidak sah/tidak terbaca dan wajib mencatat alasan. Lampiran harus ikut dicakup dalam backup/restore lokal.

### Catatan implementasi akuntansi
- Laporan penerimaan berbasis tanggal uang diterima harus dibedakan dari laporan operasional layanan dan daftar tagihan belum dibayar.
- Laba/rugi berbasis kas harus konsisten dengan basis penerimaan yang dipilih; jangan mencampur pendapatan berbasis kas dengan beban berbasis akrual tanpa penjelasan. Kebijakan waktu pengakuan HPP/biaya langsung dan pembelian persediaan/aset masih perlu dirinci sebelum implementasi laporan final.

### Aturan final alokasi dana Kasir
- **Kasir hanya boleh menggunakan dana yang telah dialokasikan dan disetujui Admin.** Tidak ada penggunaan dana bebas dari seluruh penerimaan kas.
- Admin menetapkan tujuan/kategori, nominal atau batas, sumber dana, periode berlaku, serta petugas penerima alokasi.
- Sistem menampilkan saldo alokasi awal, realisasi penggunaan, dan sisa alokasi; menolak penggunaan yang tidak memiliki alokasi aktif atau melebihi sisanya.
- Setiap realisasi tetap harus dicatat dan disertai bukti sebelum diajukan. Persetujuan alokasi tidak menggantikan pemeriksaan keabsahan bukti oleh Admin.
- Admin menyetujui/menolak realisasi pengeluaran dengan alasan. Perubahan alokasi dan keputusan pemeriksaan memiliki audit trail.
- Dana yang belum dialokasikan atau belum disetujui tidak boleh digunakan Kasir.


## Keputusan final tambahan: pengaturan dinamis Admin
- Admin dapat memasukkan dan mengubah tarif grooming serta tarif penitipan VIP/Normal kapan saja. Perubahan hanya berlaku untuk transaksi/reservasi baru setelah disimpan; data historis mempertahankan snapshot tarif.
- Admin dapat mengatur sumber dana yang boleh dialokasikan kepada Kasir kapan saja. Perubahan sumber/alokasi dicatat dengan identitas Admin, waktu, dan audit trail. Batas bahwa Kasir hanya menggunakan dana yang sudah dialokasikan dan disetujui tetap berlaku.
- Admin dapat mengatur kebijakan DP hangus, pembatalan, dan penalti kapan saja. Kebijakan yang berlaku saat transaksi/reservasi dibuat disimpan sebagai snapshot dan tidak diterapkan surut. Kasus khusus tetap dapat diputuskan Admin dengan alasan dan jejak audit.
- Admin mengunggah/mengganti gambar QRIS yang disimpan secara lokal. Kasir dapat menampilkan gambar tersebut tanpa internet. Aplikasi mencatat pembayaran setelah konfirmasi pembayaran diterima; menampilkan QRIS bukan bukti pembayaran berhasil.

## Keputusan final tambahan: akses, laporan, dan penundaan pengujian
- Login lokal menggunakan ID pengguna dan password. Password harus disimpan menggunakan hash yang aman, bukan teks biasa. Penguncian akun dan pemulihan akses Admin harus dirancang sebelum implementasi autentikasi.
- Laporan harian, bulanan, dan tahunan dapat dibuat secara offline dan diekspor ke PDF. Laporan keuangan lengkap tetap khusus Admin.
- Pengujian kompatibilitas printer Bluetooth 58/80 mm ditunda ke tahap pengujian perangkat.
- Acceptance testing lengkap transaksi gabungan, pembayaran parsial, refund, dan pemulihan data ditunda ke tahap pengujian akhir dan tetap wajib sebelum rilis.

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
- Sistem menyimpan harga modal/biaya perolehan per product ID dan menghubungkan barang keluar/penjualan dengan transaksi sumber. HPP barang terjual dihitung dari snapshot product ID pada laporan operasional terukur. Penyesuaian stok manual hanya mencatat koreksi kuantitas; write-off/retur dan pembalikan HPP belum tersedia. Jangan mengarang metode valuasi stok tambahan.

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


## Keputusan final baru — pencadangan otomatis transaksi ke Excel perangkat
- Setiap transaksi dan pembayaran yang berhasil disimpan ke Room wajib otomatis dicadangkan ke workbook Excel LuckyPet POS di lokasi dokumen perangkat yang dipilih pengguna.
- File harus berada di penyimpanan dokumen bersama di luar direktori privat aplikasi (contoh: Documents melalui Android SAF), agar file tidak ikut terhapus saat aplikasi di-uninstall.
- Room tetap menjadi sumber data utama. Kegagalan ekspor Excel tidak boleh membatalkan transaksi yang telah tersimpan; perubahan yang belum diekspor disimpan dalam antrean retry dan diproses kembali secara otomatis.
- Gunakan ID stabil untuk mencegah baris ganda saat retry. Saat aplikasi dibuka kembali, periksa dan ekspor perubahan yang tertunda.
- Workbook memuat data yang diperlukan untuk rekonstruksi, minimal transaksi, detail item, pembayaran, customer, kucing, dan catatan pembatalan/refund/audit yang tersedia.
- Admin dapat melihat status dan waktu backup terakhir, jumlah data tertunda, mencoba ekspor ulang, memilih ulang dokumen tujuan, serta memulihkan data dari workbook tervalidasi.
- Pemulihan wajib melalui validasi, konfirmasi, dan pencadangan kondisi saat ini terlebih dahulu bila memungkinkan.
- Setelah uninstall, file bersama tetap tersimpan, tetapi izin akses SAF sebelumnya mungkin perlu diberikan kembali setelah instalasi ulang.
- Risiko kehilangan perangkat/file tetap berlaku; backup ini lokal, bukan cloud.


## Keputusan final: model otoritas dan standar keamanan empat peran

Hierarki otoritas ditetapkan: **CREATOR → ADMIN → KASIR / KARYAWAN**.
- **CREATOR:** otoritas sistem tertinggi; akun tidak dibuat dari menu Admin atau alur staf biasa, hanya melalui mekanisme khusus yang dilindungi. Creator tidak dapat dinonaktifkan melalui pengelolaan staf biasa.
- **ADMIN:** mengelola bisnis, konfigurasi, dan akun Kasir/Karyawan. Admin tidak dapat menghapus atau mengubah diam-diam audit trail. Perubahan harga, HPP/tarif, refund, pengeluaran/alokasi, serta perubahan akun/hak akses wajib tercatat.
- **KASIR:** dapat mengajukan pembatalan/refund tetapi dilarang menyetujui permintaan yang diajukan/diproses sendiri. Persetujuan dilakukan oleh Admin/otoritas berbeda yang berwenang.
- **KARYAWAN:** hanya mengakses data pribadi sendiri dan tugas/penugasan yang relevan; tidak dapat melihat seluruh data bisnis, transaksi, pembayaran, atau laporan keuangan menyeluruh.
- Penonaktifan akun berbeda dari penghapusan. Akun nonaktif tidak dapat login, tetapi semua riwayat transaksi, pembayaran, penugasan, dan audit tetap disimpan.
- Hak akses diperiksa di use case/domain serta repository/data layer; pembatasan UI hanya pelengkap.
- Operasi sensitif meminta autentikasi ulang/verifikasi kredensial terkini, minimal restore, perubahan password, dan persetujuan refund.
- Audit trail append-only dari sisi aplikasi. Koreksi dilakukan melalui catatan koreksi/reversal baru; setiap peristiwa mencatat aktor, peran, waktu, tindakan, objek, alasan, dan nilai sebelum/sesudah bila relevan. Kredensial tidak boleh dicatat.

Keputusan ini adalah standar keamanan final lintas-modul, bukan item aturan bisnis yang masih menunggu konfirmasi.

## Addendum konsolidasi aturan relasi customer-kucing
- Satu customer dapat memiliki banyak kucing; setiap kucing wajib terhubung ke tepat satu customer melalui customer_id yang valid.
- Customer dan kucing merupakan satu kesatuan operasional. Kasir boleh menambah keduanya, tetapi customer harus dipilih atau didaftarkan sebelum input kucing disimpan.
- Sistem wajib menolak penyimpanan kucing tanpa customer_id valid dan mengarahkan pengguna membuat customer terlebih dahulu bila belum tersedia.
