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
