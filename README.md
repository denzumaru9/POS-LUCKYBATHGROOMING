# LuckyPet POS — Pet Care Point of Sale

Aplikasi Android POS offline untuk bisnis pet care: grooming, penitipan, produk, pembayaran, dan operasional harian. Dibangun untuk operasional cepat, pencatatan terstruktur, dan pengalaman kasir yang sederhana.

## Identitas produk

**LuckyPet POS** — *Pet Care Point of Sale*. Aplikasi POS Android offline-first dengan identitas visual biru-kuning dan maskot anjing-kucing. Panduan identitas: `BRAND_GUIDELINES.md`.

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

## Target perangkat dan kompatibilitas
- Perangkat acuan utama pengembangan dan uji penerimaan: **vivo Y16**.
- Profil perangkat acuan: Android 12 / Funtouch OS 12, layar 6,51 inci HD+; varian RAM dapat berbeda (3 GB/4 GB).
- Konfigurasi Android saat ini: `minSdk 26` (Android 8.0), `targetSdk 36`, `compileSdk 36`. Dengan demikian Android 12 berada di atas batas minimum, tetapi kompatibilitas nyata tetap harus dibuktikan pada perangkat fisik.
- Setiap checkpoint rilis wajib menghasilkan APK yang dapat dipasang, dibuka, dan diuji pada vivo Y16. Periksa layout layar, navigasi, transaksi, database lokal, operasi tanpa internet, pemulihan setelah aplikasi ditutup/dibuka, stabilitas, dan penggunaan memori.
- Build CI atau keberhasilan membuat APK **bukan** bukti aplikasi sudah lolos uji perangkat. Catat model/varian perangkat, versi OS, versi APK/commit, skenario, hasil, dan bukti masalah pada acceptance report.
- Target distribusi adalah APK Android yang kompatibel dengan perangkat target; jangan menyatakan siap pakai/dirilis sebelum uji instalasi dan penggunaan di vivo Y16 selesai.

## Kecepatan pengembangan dan penggunaan tooling

Pedoman pemanfaatan GitHub, CI, plugin, paralelisasi pekerjaan, dan checkpoint build ada di `DEVELOPMENT_ACCELERATION.md`. Aturan build/cache dan jadwal validasi rinci ada di `BUILD_EFFICIENCY.md`.

## Status
Nama produk resmi: **LuckyPet POS**. Identitas visual menggunakan palet biru dan kuning dengan maskot anjing-kucing.

Status implementasi: fondasi UI Android, data customer/kucing lokal, transaksi gabungan, detail transaksi, dan pembayaran sedang dibangun pada branch `feature/android-ui-foundation`. Main branch tetap menjadi baseline dokumentasi dan belum menerima merge implementasi.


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


## Implementasi UI awal

- Fondasi project Android Kotlin + Jetpack Compose berada pada branch `feature/android-ui-foundation`.
- Dashboard offline memiliki navigasi Beranda, Transaksi, Data, dan Lainnya.
- Layar **Transaksi Baru** kini memiliki draft bill gabungan: customer/kucing, kategori Grooming/Penitipan/Produk/Lainnya, daftar item, kuantitas, harga, subtotal, metode pembayaran draft, DP/pembayaran sebagian, sisa tagihan, dan penanda kelebihan bayar yang memerlukan keputusan Admin.
- Validasi awal memeriksa customer, minimal satu item, kuantitas, dan harga. Item draft dapat dihapus sebelum ditinjau.
- Seluruh data layar transaksi masih sementara di memori; tombol pemeriksaan hanya memvalidasi draft dan tidak membuat transaksi atau pembayaran nyata.
- Layar Data dan Lainnya masih placeholder. Belum ada database Room, autentikasi, atau role enforcement.
- Lihat `UI_SPEC.md` untuk struktur layar dan batasan arsitektur.
- Belum dinyatakan build-valid atau siap dipasang; sinkronisasi Gradle dan uji pada Android Studio/perangkat masih diperlukan.


### Layar Customer & Kucing — implementasi awal
- Tab Data kini menampilkan layar Customer & Kucing, bukan placeholder.
- Pengguna dapat menambahkan customer dengan nama wajib dan nomor telepon opsional, lalu memilih customer dari daftar.
- Setelah customer dipilih, layar menampilkan kucing yang terkait dan memungkinkan penambahan kucing beserta catatan opsional.
- Relasi satu-ke-banyak disimulasikan menggunakan customer_id pada state UI. Belum ada penyimpanan Room/SQLite; data hilang ketika Activity/app dibuat ulang.
- Fitur ini adalah fondasi UI, bukan data operasional produksi. Validasi domain, pencarian, edit/hapus, riwayat layanan, dan integrasi transaksi masih harus dibuat.


### Integrasi Customer & Kucing dengan draft transaksi
- State daftar customer dan kucing dipindahkan ke tingkat aplikasi sehingga tetap tersedia saat berpindah antara tab Data dan Transaksi selama sesi aplikasi berjalan.
- Form Transaksi Baru kini memilih customer dari daftar customer terdaftar dan menampilkan kucing berdasarkan customer terpilih.
- Item kategori Grooming atau Penitipan memerlukan pilihan kucing saat draft diperiksa; item umum/produk tetap dapat memakai transaksi tanpa kucing.
- Data masih in-memory. Belum ada persistensi Room, penyimpanan transaksi, atau pengujian build Android.


### Fondasi database lokal Room — tahap awal
- Dependensi Room 2.8.5 dan KSP ditambahkan menggunakan panduan resmi Android Developers.
- Entity `CustomerEntity` dan `CatEntity` dibuat; setiap kucing memiliki foreign key ke customer. Penghapusan customer yang masih memiliki kucing dibatasi oleh foreign key RESTRICT.
- DAO menyediakan observasi Flow, penambahan data, dan pencarian customer/kucing.
- `PosDatabase` menyediakan database lokal bernama `pos_luckybathgrooming.db`.
- `CustomerCatRepository` menangani validasi nama dan memastikan customer ada sebelum kucing ditambahkan.
- Catatan penting: layar Compose saat ini masih memakai state sementara. Repository Room belum dihubungkan ke layar. Build Gradle, KSP generation, migrasi, dan uji perangkat belum dijalankan.


### Integrasi Room ke layar Customer & Kucing
- Compose UI kini membuat/menggunakan `PosDatabase` lokal dan `CustomerCatRepository`.
- Daftar customer dan kucing dibaca melalui Flow Room; penambahan customer/kucing dijalankan secara asynchronous dengan coroutine.
- Pilihan customer aktif dibagikan antara tab Data dan Transaksi. Transaksi membaca customer dan kucing dari database lokal, bukan lagi state daftar sementara.
- Draft transaksi dan pembayaran masih bersifat sementara dan belum disimpan ke database.
- Belum ada build/sync Android, pemeriksaan KSP, migrasi database, atau pengujian perangkat. Integrasi ini harus dianggap implementasi awal sampai build diverifikasi.


### Batas status persistensi saat ini
- Customer dan kucing: menggunakan database lokal Room.
- Draft bill dan input pembayaran: masih state sementara; tombol pemeriksaan tidak menyimpan transaksi atau pembayaran.
- UI dan database belum dinyatakan build-valid sampai Gradle/KSP berhasil dijalankan dan diuji.


### Penyimpanan transaksi dan pembayaran — tahap awal
- Room v2 menambahkan tabel `pos_transactions`, `transaction_lines`, dan `transaction_payments`.
- Transaksi menyimpan snapshot identitas customer; detail item menyimpan snapshot nama/harga dan snapshot nama kucing jika terkait. Perubahan master data di kemudian hari tidak mengubah snapshot yang sudah disimpan.
- Header, seluruh detail bill, dan pembayaran awal ditulis dalam satu transaksi database atomik.
- Pembayaran awal boleh nol (status UNPAID), sebagian (PARTIAL), atau lunas (PAID). Pembayaran disimpan terpisah dari header transaksi.
- Repository juga menyediakan pencatatan pembayaran lanjutan secara atomik, memperbarui status, dan menolak nominal yang melampaui sisa tagihan.
- UI Transaksi Baru kini menyimpan bill ke database lokal; ini belum mencakup daftar riwayat, layar detail, refund, pembatalan, otorisasi Admin/Kasir, snapshot tarif/HPP, atau inventory.
- Belum ada klaim build sukses. Gradle sync, KSP, migrasi Room, dan pengujian Android masih harus dijalankan.


### Build workflow
- Workflow GitHub Actions `.github/workflows/android-build.yml` ditambahkan untuk menjalankan `gradle assembleDebug` pada push ke branch UI dan pull request menuju main.
- Sampai pemeriksaan terakhir, GitHub belum menampilkan workflow run untuk commit terkait. Karena itu belum ada bukti build berhasil; workflow baru disiapkan, bukan dinyatakan lulus.


### Riwayat transaksi — UI awal
- Setelah transaksi disimpan, daftar hingga 10 transaksi terbaru ditampilkan dari database Room pada layar Transaksi.
- Daftar menampilkan kode, snapshot nama customer, waktu, total, dan status LUNAS/DP-SEBAGIAN/BELUM BAYAR.
- Detail transaksi dan layar pembayaran lanjutan belum tersedia. Repository sudah menyiapkan fungsi pembayaran lanjutan, tetapi UI untuk menggunakannya belum dibuat.
- Form saat ini baru memilih satu kucing aktif untuk item Grooming/Penitipan; dukungan beberapa kucing dalam satu bill masih menjadi pekerjaan lanjutan.


### Detail transaksi dan pembayaran lanjutan — UI awal
- Riwayat transaksi menyediakan tombol detail per transaksi.
- Detail memperlihatkan item bill dan histori pembayaran yang tersimpan.
- Pembayaran lanjutan bisa dicatat melalui layar detail; nominal lebih dari sisa tagihan ditolak. Setiap penerimaan disimpan sebagai baris pembayaran baru dan status transaksi diperbarui.
- Alur ini masih fondasi: autentikasi/role enforcement, identitas pencatat, referensi wajib, verifikasi QRIS/transfer, refund dan pembatalan dengan persetujuan Admin belum tersedia.


### Multi-kucing dalam satu bill
- Pilihan kucing sekarang melekat pada setiap baris item Grooming/Penitipan. Satu bill dapat mencakup beberapa kucing dari customer yang sama.
- Ketika customer diganti, draft item dikosongkan untuk mencegah relasi silang; repository tetap memeriksa kepemilikan kucing sebelum penyimpanan.


### Status implementasi terkini
- UI dashboard dan layar Data customer/kucing sudah dibuat menggunakan Jetpack Compose dan Room.
- Transaksi gabungan disimpan lokal dalam Room v2: header, detail item, dan setiap pembayaran tersimpan terpisah. Snapshot customer/kucing/item/harga menjaga histori transaksi.
- Satu bill dapat mengaitkan baris Grooming/Penitipan ke kucing berbeda milik customer yang sama.
- Riwayat transaksi, layar detail item dan histori pembayaran, serta input pembayaran lanjutan sudah dibuat.
- Workflow Android Build sudah diperbaiki untuk instalasi SDK platform 36 dan build-tools 36.0.0. Hasil build terbaru masih menunggu; belum ada klaim build sukses.
- Login, otorisasi Admin/Kasir, tarif/HPP, inventory, kalender penitipan, upah, pengeluaran, laporan, printer, PDF, dan backup/restore masih dalam backlog implementasi.


- Setiap entri pembayaran dapat menyimpan referensi transaksi opsional (misalnya nomor referensi transfer) dan detail tersebut ditampilkan dalam riwayat pembayaran. Verifikasi QRIS/transfer dan identitas kasir menunggu modul autentikasi dan proses operasional.


## Pencadangan transaksi otomatis ke Excel perangkat
Setiap transaksi dan pembayaran yang berhasil disimpan ke database lokal wajib otomatis dicadangkan ke workbook Excel LuckyPet POS pada dokumen bersama/perangkat yang dipilih pengguna (di luar penyimpanan privat aplikasi), agar file tidak ikut terhapus saat aplikasi di-uninstall. Room tetap menjadi sumber data utama. Kegagalan ekspor tidak membatalkan transaksi; sistem menyimpan status tertunda dan mencoba kembali tanpa membuat baris duplikat. Workbook mencakup transaksi, detail item, pembayaran, customer, kucing, dan catatan pembatalan/refund/audit yang tersedia. Admin dapat memantau status, mencoba ekspor ulang, memilih ulang dokumen, dan memulihkan data melalui validasi serta konfirmasi. Setelah instalasi ulang, Android mungkin meminta pengguna memilih kembali dokumen karena izin SAF sebelumnya dapat dicabut. Backup ini bersifat lokal dan tetap berisiko jika perangkat/file hilang.


## Model otoritas dan keamanan
Hierarki otoritas LuckyPet POS: **CREATOR → ADMIN → KASIR / KARYAWAN**.
- **CREATOR:** otoritas sistem tertinggi; hanya dibuat melalui mekanisme bootstrap khusus yang dilindungi, bukan menu Admin/pembuatan staf biasa.
- **ADMIN:** mengelola bisnis, konfigurasi, dan akun Kasir/Karyawan; tidak dapat menghapus atau mengubah diam-diam audit trail.
- **KASIR:** menjalankan transaksi dan dapat mengajukan refund, tetapi tidak boleh menyetujui permintaannya sendiri.
- **KARYAWAN:** hanya melihat data pribadi sendiri dan tugas yang ditugaskan, bukan seluruh data bisnis.

Standar wajib: perubahan harga/HPP/tarif, refund, pengeluaran/alokasi, dan perubahan akun/hak akses diaudit; penonaktifan akun memblokir login tanpa menghapus histori; otorisasi diperiksa di domain/use case dan repository/data layer; restore, perubahan password, serta persetujuan refund meminta autentikasi ulang. Audit trail dikoreksi melalui entri baru/reversal, bukan penghapusan. Detail implementasi dan matriks uji ada di SECURITY_MODEL.md.


## Peta implementasi UI

Gunakan **`UI_IMPLEMENTATION_MAP.md`** sebagai sumber acuan tunggal untuk layar, entry point, status integrasi, dan aturan anti-duplikasi. Kerangka UI tahap 4 dan 6–12 tersedia dari tab Lainnya. Kerangka tersebut belum berarti fitur bisnis aktif; integrasi database, validasi, otorisasi, dan pengujian tetap menjadi pekerjaan tahap terkait.


## Konfigurasi Creator debug lokal

Akun Creator debug tidak lagi memiliki nilai kredensial bawaan di source. Untuk mengaktifkannya, salin `creator.local.properties.example` menjadi `creator.local.properties` di root repository, lalu isi `creator.username` dan `creator.password`; file aktual diabaikan Git. Alternatifnya gunakan environment `LUCKYPET_CREATOR_USERNAME` dan `LUCKYPET_CREATOR_PASSWORD` (prioritas tertinggi). Tanpa kedua nilai, bootstrap Creator dilewati dan alur pembuatan Admin pertama digunakan. Nilai debug tetap tertanam dalam APK debug sehingga APK berisi Creator tidak boleh dibagikan atau dipakai untuk produksi. Jika kredensial lama pernah berada di repository, ganti kredensial Creator sebelum penggunaan berikutnya; penghapusan dari commit terbaru tidak menghapus salinan pada riwayat Git.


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
