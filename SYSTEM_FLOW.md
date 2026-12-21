# SYSTEM_FLOW.md — Flowchart dan Algoritma POS Luckybathgrooming

Dokumen ini adalah rancangan alur sistem dan pseudocode berdasarkan keputusan pemilik. Ini merupakan spesifikasi, bukan bukti bahwa fitur telah diimplementasikan.

## 1. Aktor dan hak akses

### Admin
- Mengatur aplikasi, akun pengguna, master customer/kucing, layanan, produk, item, tarif, HPP grooming, konfigurasi pembayaran, laporan, printer, backup, dan restore.
- Menetapkan tarif grooming, penitipan VIP/Normal, ongkos kirim/biaya tambahan, produk, dan layanan lainnya.
- Mengatur metode pembayaran yang tersedia: cash, transfer, dan QRIS beserta detailnya.
- Mengatur jumlah kamar dan kapasitas tiap tipe kamar, tarif upah dan alokasi pekerja, serta profil usaha.

### Kasir
- Login menggunakan akun individual.
- Menambahkan data customer dan kucing.
- Membuat transaksi gabungan, memilih item aktif, menerima/mencatat pembayaran, melihat dan mencetak nota.
- Tidak dapat mengubah pengaturan admin, master data/harga, laporan pendapatan/laba-rugi, laporan keuangan bulanan/tahunan, backup/restore, atau akun/hak akses pengguna lain.
- Boleh membuka daftar pengeluaran harian dan menginput pengeluaran harian; input harus menunggu pemeriksaan Admin.
- Identitas kasir disimpan pada transaksi dan pembayaran.

## 2. Flowchart login dan hak akses

~~~mermaid
flowchart TD
  A([Mulai]) --> B[Buka aplikasi offline]
  B --> C[Masukkan username dan password]
  C --> D{Akun valid dan aktif?}
  D -- Tidak --> E[Tampilkan pesan gagal]
  E --> C
  D -- Ya --> F{Role}
  F -- Admin --> G[Dashboard Admin]
  F -- Kasir --> H[Dashboard Kasir]
  G --> I[Kelola master, harga, pengguna, pengaturan, laporan, backup]
  G --> J[Transaksi]
  H --> K[Transaksi dan pembayaran]
  H --> L[Tambah customer dan kucing]
  J --> M([Keluar / kembali ke dashboard])
  K --> M
  L --> M
~~~

## 3. Flowchart relasi customer dan kucing

Relasi: satu customer memiliki nol atau banyak kucing; setiap data kucing wajib terhubung ke satu customer. Customer harus dipilih atau didaftarkan sebelum input/penyimpanan kucing. Jika belum ada, alur input kucing harus mengarahkan pengguna membuat customer terlebih dahulu dan menolak simpan tanpa customer_id valid.

~~~mermaid
flowchart TD
  A([Mulai]) --> B[Cari atau pilih customer]
  B --> C{Customer ditemukan?}
  C -- Tidak --> D[Kasir/Admin input data customer]
  D --> E[Simpan customer dan Customer ID]
  C -- Ya --> F[Pilih customer]
  E --> G[Tampilkan profil customer]
  F --> G
  G --> H[Tampilkan daftar kucing milik customer]
  H --> I{Tambah kucing?}
  I -- Ya --> J[Input profil kucing]
  J --> K[Validasi Customer ID]
  K --> L[Simpan kucing dengan Customer ID]
  L --> H
  I -- Tidak --> M[Pilih satu atau beberapa kucing]
  M --> N([Kembali ke transaksi])
~~~

## 4. Flowchart transaksi gabungan

~~~mermaid
flowchart TD
  A([Mulai transaksi]) --> B[Catat Transaction ID dan kasir]
  B --> C[Pilih customer]
  C --> D[Tampilkan kucing milik customer]
  D --> E[Pilih kucing yang terkait]
  E --> F[Tambah item]
  F --> G{Kategori item}
  G -- Grooming --> H[Pilih layanan grooming aktif]
  G -- Penitipan --> I[Pilih kucing, tanggal, tipe kamar]
  G -- Lainnya --> J[Pilih produk/layanan/ongkos aktif]
  H --> K[Ambil harga dan HPP dari konfigurasi Admin]
  I --> L[Validasi kapasitas dan hitung kalender]
  L --> K
  J --> K
  K --> M[Masukkan kuantitas dan hitung jumlah item]
  M --> N{Tambah item lagi?}
  N -- Ya --> F
  N -- Tidak --> O[Hitung subtotal, diskon, biaya tambahan, total]
  O --> P[Tampilkan preview faktur]
  P --> Q{Konfirmasi?}
  Q -- Tidak --> F
  Q -- Ya --> R[Simpan transaksi dan item secara atomik]
  R --> S[Catat snapshot harga, HPP, dan deskripsi]
  S --> T[Masuk ke pembayaran]
  T --> U([Selesai / kembali ke dashboard])
~~~

Catatan:
- Item umum/produk/ongkos dapat tidak memiliki cat_id.
- Item grooming dan penitipan harus menyimpan relasi kucing bila relevan.
- Item penitipan juga membuat/memperbarui record operasional untuk reservasi, check-in, checkout, kamar, dan kalender.
- Satu transaksi induk memiliki satu nomor dan satu faktur gabungan, meskipun item berasal dari beberapa kategori.

## 5. Flowchart pembayaran, pembatalan, dan refund

~~~mermaid
flowchart TD
  A([Tagihan transaksi]) --> B[Tampilkan total dan total dibayar]
  B --> C[Input pembayaran]
  C --> D[Pilih metode aktif: Cash / Transfer / QRIS]
  D --> E[Validasi nominal dan detail metode]
  E --> F[Simpan payment entry dengan waktu dan user]
  F --> G[Hitung ulang total dibayar dan sisa]
  G --> H{Sisa tagihan = 0?}
  H -- Ya --> I[Status Lunas]
  H -- Tidak --> J[Status DP / Sebagian / Belum Lunas]
  I --> K{Ada tindakan pembatalan/refund?}
  J --> K
  K -- Tidak --> L[Terbitkan/perbarui bukti pembayaran]
  K -- Ya --> M[Kasir ajukan tindakan dan alasan]
  M --> N{Admin menyetujui?}
  N -- Tidak --> L
  N -- Ya --> O[Simpan pembatalan/refund sebagai catatan terpisah dengan approver]
  O --> P[Hitung status dan saldo setelah penyesuaian]
  P --> L
  L --> Q([Selesai])
~~~

Kasir hanya dapat memproses pembatalan/refund setelah persetujuan Admin. Simpan identitas pemohon/pelaksana dan approver, alasan, nominal, waktu, metode/referensi. Jangan menghapus pembayaran awal ketika refund dilakukan.

## 6. Flowchart nota dan pencetakan

~~~mermaid
flowchart TD
  A([Transaksi tersimpan]) --> B[Buat snapshot faktur dari data transaksi]
  B --> C[Preview nota gabungan]
  C --> D{Pilihan pengguna}
  D -- Cetak --> E{Printer tersedia?}
  E -- Ya --> F[Kirim ke printer]
  E -- Tidak --> G[Tampilkan kegagalan dan opsi coba lagi/PDF]
  D -- PDF --> H[Simpan/ekspor PDF]
  D -- Nanti --> I[Simpan status nota untuk cetak ulang]
  F --> J([Selesai])
  G --> J
  H --> J
  I --> J
~~~

Printer tidak menjadi syarat penyimpanan transaksi/pembayaran. Cetak ulang hanya menggunakan snapshot transaksi dan tidak membuat transaksi atau pembayaran baru.

## 7. Algoritma utama (pseudocode)

~~~text
MULAI APLIKASI
  Buka database Room/SQLite lokal.
  Tampilkan login.

LOGIN(username, password)
  Validasi akun lokal dan status aktif.
  Jika gagal: tampilkan kesalahan dan ulangi login.
  Jika berhasil: muat role dan user_id.
  Jika ADMIN: tampilkan dashboard Admin.
  Jika KASIR: tampilkan dashboard Kasir dengan akses terbatas.

KELOLA CUSTOMER
  Cari customer berdasarkan nama/nomor kontak.
  Jika belum ada dan pengguna berhak:
    Input data customer.
    Buat Customer ID unik.
    Simpan customer.

KELOLA KUCING
  Pilih Customer ID.
  Input data kucing.
  Pastikan Customer ID valid.
  Buat Cat ID unik.
  Simpan cat dengan Customer ID.
  Saat customer dipilih, tampilkan seluruh kucing miliknya.

BUAT TRANSAKSI
  Buat Transaction ID dan nomor transaksi unik.
  Simpan user_id kasir/admin pembuat.
  Pilih customer.
  Pilih satu atau beberapa kucing terkait.
  Ulangi sampai pengguna selesai menambah item:
    Pilih kategori: GROOMING / PENITIPAN / LAINNYA.
    Ambil hanya item aktif dari master yang dikelola Admin.
    Ambil harga dan HPP yang berlaku dari konfigurasi Admin.
    Jika PENITIPAN:
      Pilih kucing, jadwal check-in/check-out, dan tipe kamar.
      Validasi kapasitas/ketersediaan.
      Hitung durasi dari timestamp check-in yang dicatat.
      Setiap 24 jam penuh yang telah berlalu dihitung sebagai 1 hari tagihan.
      Jika sisa durasi setelah kelipatan 24 jam mencapai 6 jam atau lebih,
      tambahkan 1 hari tagihan; sisa kurang dari 6 jam tidak menambah hari.
      Ambang 6 jam bersifat inklusif.
    Masukkan kuantitas.
    Hitung line_total = harga_snapshot * quantity.
    Simpan rincian item sementara.
  Hitung subtotal = jumlah seluruh line_total.
  Tambahkan biaya/ongkos yang dipilih dari master Admin.
  Kurangi diskon yang sah.
  Hitung total transaksi.
  Tampilkan preview faktur.
  Jika dibatalkan: jangan posting transaksi final.
  Jika dikonfirmasi:
    Simpan transaksi, semua item, snapshot harga/HPP,
    relasi customer/kucing, dan identitas pembuat secara atomik.

PEMBAYARAN
  Muat metode pembayaran yang diaktifkan Admin.
  Terima satu atau beberapa pembayaran:
    Input nominal.
    Pilih CASH / TRANSFER / QRIS.
    Validasi metode aktif.
    Catat referensi/detail jika berlaku.
    Simpan payment entry terpisah, waktu, dan user pencatat.
  Hitung total_paid dari payment entries yang sah.
  Hitung outstanding = total - total_paid + penyesuaian yang tercatat.
  Tentukan status: BELUM BAYAR / DP-SEBAGIAN / LUNAS
  sesuai saldo dan aturan status yang ditetapkan.

PEMBATALAN / REFUND
  Input transaksi, alasan, nominal, waktu, dan metode/referensi.
  Validasi kewenangan sesuai kebijakan yang disetujui.
  Simpan sebagai record penyesuaian terpisah.
  Jangan menghapus histori pembayaran.
  Hitung ulang saldo/status dan buat bukti jika diperlukan.

NOTA
  Buat faktur dari snapshot transaksi.
  Tampilkan preview.
  Jika cetak: kirim ke printer lokal yang tersedia.
  Jika printer gagal: transaksi tetap tersimpan; izinkan coba lagi/PDF.
  Jika cetak ulang: gunakan faktur tersimpan, tanpa membuat transaksi baru.

SELESAI
~~~

## 8. Rumus dan aturan data

- line_total = unit_price_snapshot × quantity
- subtotal = SUM(line_total)
- grand_total = subtotal + extra_charges - discounts
- net_paid = SUM(valid payment entries) - SUM(refunds recorded); implementasi harus mencegah refund melebihi dana yang diterima dan mengikuti aturan pembatalan yang disetujui.
- outstanding = grand_total - net_paid, dengan penanganan kelebihan bayar/refund sebagai status tersendiri, bukan saldo negatif tanpa penjelasan.
- Semua nilai uang disimpan sebagai integer rupiah.
- Harga/HPP snapshot disimpan pada saat item dikonfirmasi; perubahan master hanya berlaku untuk transaksi berikutnya.
- Durasi tagihan penitipan dihitung dari timestamp check-in: setiap 24 jam penuh adalah 1 hari tagihan. Sisa durasi 6 jam atau lebih (termasuk tepat 6 jam) menambah 1 hari tagihan; sisa kurang dari 6 jam tidak menambah hari.
- Pembayaran dapat terdiri dari DP dan pelunasan, dengan metode yang sama atau berbeda (cash, transfer, QRIS) selama diaktifkan Admin.

## 9. Entitas database yang disarankan

- users: akun, username unik, password hash, role, status.
- customers: identitas customer.
- cats: profil kucing dan customer_id (foreign key).
- services: master layanan dan tarif.
- products: master produk/item lainnya.
- rooms: tipe kamar, tarif, kapasitas.
- transactions: nomor transaksi, customer, pembuat, waktu, total, status.
- transaction_items: transaksi, kategori, cat_id nullable, kode/nama/satuan snapshot, qty, harga/HPP snapshot, subtotal.
- boarding_records: kucing, tanggal, tipe kamar, status reservasi/check-in/checkout.
- payments: transaksi, nominal, metode, referensi, waktu, user pencatat.
- refunds_adjustments: transaksi, nominal, alasan, metode, waktu, user, otorisasi.
- payment_settings: metode aktif dan detail konfigurasi lokal.
- business_settings: identitas usaha dan konfigurasi.
- audit_logs: aktivitas penting dan perubahan yang perlu ditelusuri.
- receipts: nomor/versi faktur dan snapshot/metadata cetak.

## 10. Keputusan terbuka sebelum rumus/otorisasi final
2. Tarif grooming dan tarif penitipan VIP/Normal yang berlaku saat ini.
3. Rumus rinci upah pekerja dan aturan pembagian/alokasi kucing.
4. Kebijakan penalti/pembatalan atau DP hangus, jika ada.
5. Detail teknis QRIS dan kompatibilitas penggunaan offline/lokal.

Jangan mengarang jawaban atas keputusan terbuka. Semua fitur tetap direncanakan offline-only.


## 11. Perubahan tanggal penitipan setelah pembayaran

~~~mermaid
flowchart TD
  A([Customer meminta perubahan tanggal]) --> B[Validasi transaksi dan jadwal baru]
  B --> C[Hitung ulang biaya berdasarkan check-in baru]
  C --> D[Tampilkan total baru dan selisih pembayaran]
  D --> E[Admin menilai kondisi transaksi]
  E --> F[Admin menetapkan perlakuan kelebihan/kekurangan]
  F --> G[Catat keputusan, alasan, nominal, waktu, dan Admin]
  G --> H[Perbarui jadwal tanpa menghapus histori pembayaran]
~~~

Perlakuan kelebihan pembayaran sepenuhnya ditentukan Admin berdasarkan kondisi transaksi. Tidak ada konversi otomatis menjadi kredit atau refund. Jika diputuskan refund, proses refund tetap mengikuti approval Admin dan dicatat sebagai entri terpisah.

## 12. Aturan HPP grooming

1. Admin memasukkan persentase HPP grooming satu kali melalui menu **Pengaturan HPP**; tidak perlu memasukkan ulang pada setiap transaksi.
2. Sistem mengambil persentase HPP aktif dan menghitung nominal HPP secara otomatis untuk setiap item jasa grooming yang memenuhi syarat.
3. HPP grooming hanya diterapkan pada jasa grooming, bukan add-on/treatment tambahan.
4. Admin dapat mengubah persentase kapan saja. Perubahan hanya memengaruhi transaksi yang dibuat setelah perubahan disimpan.
5. Setiap item/transaksi grooming menyimpan snapshot persentase HPP, dasar perhitungan, dan nominal HPP yang berlaku saat transaksi dibuat. Transaksi/nota/laporan historis tidak dihitung ulang saat pengaturan berubah.
6. Kasir tidak memiliki izin untuk melihat/mengubah pengaturan HPP; kasir hanya menggunakan hasil perhitungan sistem.
7. Nilai 30% HPP / 70% income dari workbook adalah referensi historis, bukan nilai default aktif yang boleh diasumsikan. Nilai aktif ditetapkan Admin.

Alur: Admin → Pengaturan HPP → simpan persentase aktif → sistem menerapkan otomatis ke jasa grooming baru → simpan snapshot pada transaksi.


## 13. Laporan keuangan dan input pengeluaran/modal Admin

~~~mermaid
flowchart TD
  A([Admin membuka Keuangan]) --> B{Pilih fungsi}
  B --> C[Laporan harian / bulanan / tahunan]
  B --> D[Input pengeluaran / penggunaan dana]
  B --> E[Catat modal awal / tambahan]
  C --> F[Ambil transaksi, pembayaran, HPP, dan catatan biaya]
  F --> G[Hitung pendapatan, biaya langsung, beban operasional, laba/rugi]
  G --> H[Tampilkan rincian dan sumber data]
  H --> I[Pratinjau / PDF / cetak]
  D --> J[Isi tanggal, kategori, uraian, nominal, sumber dana, referensi]
  E --> K[Isi tanggal, nominal, sumber, dan keterangan modal]
  J --> L[Validasi klasifikasi dan hak Admin]
  K --> L
  L --> M[Simpan lokal dengan audit log]
~~~

### Aturan laporan
- Filter periode: harian, bulanan, tahunan, dengan tanggal awal/akhir yang jelas.
- Ringkasan menampilkan pendapatan usaha, HPP/biaya langsung, beban operasional, laba/rugi, total penerimaan pembayaran, total pengeluaran kas, dan rincian transaksi/catatan sumber.
- Rumus ringkas laba/rugi: pendapatan usaha - HPP/biaya langsung - beban operasional = laba/rugi.
- Penerimaan pembayaran dan pengeluaran kas adalah laporan arus kas; keduanya tidak boleh disamakan begitu saja dengan pendapatan dan beban pada laporan laba-rugi.
- DP, pelunasan, refund, dan transaksi yang melintasi periode harus tetap dapat ditelusuri. Tanggal transaksi/layanan dan tanggal pembayaran disimpan terpisah.

### Input Admin
- Kasir dapat menginput pengeluaran harian dengan tanggal/waktu, kategori, uraian/tujuan, nominal, metode/sumber dana, penerima, bukti/referensi bila ada, dan identitas Kasir. Status awal MENUNGGU PEMERIKSAAN.
- Admin dapat menginput pengeluaran sendiri serta memeriksa input Kasir: validasi bukti, nominal, kategori, dan kewajaran; putuskan DISETUJUI atau DITOLAK dan wajib isi alasan bila ditolak.
- Admin dapat mencatat modal awal/tambahan serta penggunaan/alokasi dana modal secara terpisah.
- Klasifikasi minimal membedakan biaya operasional, biaya langsung/HPP, persediaan, aset/peralatan, setoran modal, penarikan modal, dan perpindahan dana. Kategori dapat dikembangkan Admin.
- Setoran modal bukan pendapatan. Pembelian aset/persediaan atau perpindahan dana tidak otomatis menjadi beban; hindari penghitungan ganda dengan transaksi pembelian/pembayaran yang sudah tercatat.
- Hanya catatan DISETUJUI yang masuk ke laporan keuangan final/laba-rugi. Catatan MENUNGGU PEMERIKSAAN atau DITOLAK tidak dihitung sebagai beban final.
- Kasir tidak boleh menyetujui input sendiri atau mengubah keputusan Admin.
- Koreksi/pembatalan dilakukan melalui reversal atau penyesuaian dengan alasan dan audit log, bukan menghapus riwayat.
- Laporan laba-rugi, laporan pendapatan, saldo keuangan menyeluruh, serta laporan bulanan/tahunan hanya dapat diakses Admin. Kasir hanya dapat mengakses daftar pengeluaran harian dan menginput catatan pengeluaran harian yang menunggu pemeriksaan. Hak akses ditegakkan di domain/use case.

### Entitas data tambahan yang disarankan
- expenses: tanggal kejadian, kategori, uraian, nominal, metode/sumber dana, penerima/referensi, status, created_by, created_at.
- capital_entries: jenis (modal awal/tambahan, penggunaan/alokasi, penarikan), tanggal, nominal, sumber/tujuan, referensi, created_by, audit metadata.
- finance_categories: nama kategori, klasifikasi (pendapatan, biaya langsung, beban operasional, persediaan, aset, modal, transfer), status aktif.
- finance_adjustments: reversal/koreksi, alasan, nominal, waktu, Admin, dan referensi catatan asal.

### Hal yang belum boleh diasumsikan
- Dasar pengakuan pendapatan/biaya pada transaksi DP, pembayaran bertahap, dan penitipan lintas periode masih perlu keputusan pemilik.
- Daftar kategori biaya serta aturan pembebanan persediaan/aset perlu ditetapkan sebelum rumus akuntansi final diimplementasikan.


### Alur pemeriksaan pengeluaran harian

~~~mermaid
flowchart TD
  A([Kasir membuka Pengeluaran Harian]) --> B[Input rincian dan bukti pengeluaran]
  B --> C[Simpan sebagai MENUNGGU PEMERIKSAAN]
  C --> D[Admin membuka antrean pemeriksaan]
  D --> E{Bukti dan rincian sah?}
  E -- Ya --> F[Admin setujui]
  E -- Tidak --> G[Admin tolak dan isi alasan]
  F --> H[Status DISETUJUI; masuk laporan final]
  G --> I[Status DITOLAK; tidak masuk laba-rugi]
  H --> J[Simpan audit log pemeriksa dan waktu]
  I --> J
~~~

- Daftar pengeluaran harian yang dapat dibuka Kasir hanya menampilkan catatan pengeluaran, bukan pendapatan, laba-rugi, atau saldo keuangan menyeluruh.
- Hak akses Kasir untuk membuat dan melihat catatan pengeluaran harian tidak memberi hak untuk menyetujui, menghapus, atau mengubah catatan yang sudah diperiksa Admin.

## 14. Dasar pendapatan, modal, dan lampiran bukti pengeluaran
- Saat pembayaran diterima, catat penerimaan pada tanggal/waktu aktual. DP, pembayaran sebagian, dan pelunasan adalah entri penerimaan terpisah; masing-masing masuk pendapatan berbasis kas pada tanggal diterima.
- Tampilkan sisa tagihan yang belum dibayar secara terpisah; jangan menghitungnya sebagai pendapatan yang sudah diterima.
- Refund yang dibayarkan dicatat sebagai transaksi pengurang penerimaan dan arus kas keluar, tertaut ke pembayaran asal dan persetujuan Admin.
- Admin mencatat modal awal, tambahan modal, dan penarikan modal. Saldo berjalan = modal awal + tambahan - penarikan. Pisahkan seluruh entri modal dari pendapatan dan beban usaha.
- Form pengeluaran harian Kasir mewajibkan lampiran bukti (foto/dokumen/bukti digital lokal). Tombol/kasus penggunaan kirim harus menolak pengajuan tanpa lampiran.
- Lampiran disimpan lokal, ditautkan ke entri pengeluaran, dan disertakan dalam backup/restore. Admin dapat menyetujui atau menolak dengan alasan; bukti yang tidak terbaca/tidak sesuai tidak disahkan.
- Laporan harus memisahkan penerimaan berbasis kas, tagihan belum dibayar, pengeluaran kas, modal, dan laba/rugi. Detail pengakuan HPP/biaya langsung serta persediaan/aset perlu ditetapkan konsisten sebelum laporan final dibangun.

## 15. Alokasi dana dan penggunaan oleh Kasir
1. Setiap uang masuk dicatat langsung sebagai penerimaan pada waktu aktual.
2. Admin membuat alokasi dana dengan tujuan/kategori, nominal/batas, sumber dana, periode, dan Kasir yang diberi kewenangan.
3. Kasir hanya dapat mengajukan/mencatat penggunaan terhadap alokasi aktif yang telah disetujui Admin; penggunaan tanpa alokasi atau melebihi sisa alokasi harus ditolak sistem.
4. Sistem memperlihatkan nilai alokasi, total realisasi, dan sisa dana. Setiap realisasi mengurangi sisa alokasi agar tidak dapat digunakan dua kali.
5. Kasir mengisi rincian penggunaan dan wajib melampirkan bukti sebelum mengirim pengajuan pemeriksaan.
6. Admin memeriksa bukti dan rincian, lalu menyetujui atau menolak dengan alasan. Persetujuan alokasi sebelumnya bukan pengesahan otomatis atas realisasi.
7. Perubahan/pembatalan alokasi hanya oleh Admin dengan catatan audit; seluruh alokasi, realisasi, keputusan, dan sisa dana dapat ditelusuri.


## 17. Pengaturan dinamis Admin dan QRIS lokal
- Menu Pengaturan Admin menyediakan tarif grooming, tarif penitipan VIP/Normal, daftar sumber dana alokasi Kasir, serta kebijakan DP hangus/pembatalan/penalti.
- Setiap perubahan konfigurasi memiliki waktu efektif dan identitas Admin. Transaksi/reservasi menyimpan snapshot konfigurasi yang dipakai sehingga perubahan tidak mengubah data historis.
- Admin mengunggah gambar QRIS; file disimpan pada penyimpanan lokal aplikasi. Kasir membuka gambar QRIS dari perangkat saat customer akan membayar, tanpa membutuhkan koneksi internet untuk menampilkan gambar.
- Setelah customer melakukan pembayaran melalui aplikasi/perangkat pembayaran eksternal, Kasir mencatat pembayaran berdasarkan konfirmasi yang diterima. Gambar QRIS yang ditampilkan tidak otomatis membuktikan pembayaran berhasil.
- Login menggunakan ID dan password lokal. Password disimpan dalam bentuk hash yang aman; desain penguncian akun dan pemulihan akses Admin harus ditetapkan sebelum implementasi.
- Laporan harian, bulanan, dan tahunan dapat diekspor menjadi PDF dari data lokal. Ekspor laporan keuangan lengkap hanya tersedia bagi Admin.

## 18. Pengujian yang ditunda
- Uji kompatibilitas printer Bluetooth 58/80 mm dilakukan pada tahap pengujian perangkat yang ditentukan kemudian.
- Acceptance testing end-to-end transaksi gabungan, pembayaran parsial, refund, dan pemulihan data dilaksanakan pada tahap pengujian akhir. Semua skenario tetap menjadi gerbang wajib sebelum rilis APK.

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


## Alur pencadangan otomatis ke workbook Excel perangkat
1. Pengguna/Admin memilih atau membuat dokumen workbook LuckyPet POS melalui Android Storage Access Framework (SAF) saat konfigurasi backup awal.
2. Kasir menyimpan transaksi atau pembayaran. Aplikasi memvalidasi dan menyimpan data ke Room secara atomik sesuai aturan transaksi.
3. Setelah commit Room berhasil, sistem menandai perubahan sebagai menunggu ekspor dan menjalankan pembaruan workbook pada dokumen bersama yang dipilih.
4. Ekspor menulis/memperbarui data berdasarkan ID stabil (upsert), bukan menambahkan ulang tanpa pemeriksaan, sehingga retry tidak membuat duplikasi.
5. Jika ekspor berhasil, status perubahan menjadi tercadangkan dan waktu backup terakhir diperbarui.
6. Jika ekspor gagal atau perangkat sedang tidak dapat mengakses dokumen, transaksi tetap sah di Room; status tetap tertunda, alasan kegagalan dicatat, dan retry dijalankan saat akses tersedia/aplikasi aktif kembali.
7. Admin dapat melihat status backup, menjalankan retry/ekspor ulang, dan memilih ulang dokumen tujuan.
8. Restore membaca workbook, memvalidasi format/versi, ID, relasi, dan konsistensi angka; meminta konfirmasi; serta membuat backup kondisi database saat ini sebelum mengganti/memulihkan data bila memungkinkan.
9. Setelah aplikasi di-uninstall, dokumen bersama tidak ikut dihapus oleh Android. Setelah instalasi ulang, pengguna memilih kembali dokumen melalui SAF bila izin akses sebelumnya tidak berlaku.


## Alur otorisasi, audit, dan operasi sensitif

1. Setelah login, sistem memuat identitas dan peran akun. Setiap use case memeriksa izin eksplisit; repository/data layer juga menolak operasi tanpa otorisasi yang sah.
2. Pembuatan Creator tidak tersedia di menu Admin maupun pembuatan staf biasa. Creator hanya disiapkan melalui jalur bootstrap khusus yang dilindungi dan tidak dapat dinonaktifkan melalui pengelolaan staf biasa.
3. Admin mengelola akun Kasir/Karyawan. Penonaktifan memblokir login tanpa menghapus akun atau relasi historis. Semua perubahan akun/peran/status dicatat ke audit trail.
4. Kasir dapat mengirim permintaan refund/pembatalan. Sistem menyimpan pemohon dan pelaksana, lalu mewajibkan persetujuan oleh Admin yang berbeda. Kasir tidak dapat menyetujui permintaannya sendiri.
5. Karyawan hanya menerima tampilan data pribadi dan tugas yang ditugaskan kepadanya; query/repository harus membatasi cakupan data berdasarkan user ID aktif.
6. Perubahan harga/master, HPP/tarif, refund, pengeluaran/alokasi, dan perubahan akun menghasilkan audit event yang tidak dapat dihapus melalui UI Admin. Koreksi dicatat sebagai event baru.
7. Restore, perubahan password, dan persetujuan refund meminta autentikasi ulang. Jika verifikasi gagal atau sesi tidak valid, operasi dibatalkan.
8. Semua penolakan otorisasi dicatat secara aman bila relevan, tanpa menyimpan password/token atau data sensitif yang tidak diperlukan.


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


## Alur penghitungan upah dan kasbon karyawan

1. Admin memilih karyawan dan periode penghitungan.
2. Sistem mengambil upah harian tetap yang ditetapkan Admin serta komponen HPP Grooming, HPP Penitipan, dan ongkos dari catatan sumber yang sah. Setiap komponen ditampilkan terpisah dan dapat ditelusuri ke sumbernya.
3. Sistem menampilkan saldo kekurangan upah sebelumnya dan menghitung saldo berjalan dengan mekanisme carry-forward; kekurangan tidak menghapus hak upah.
4. Sistem menghitung upah kotor: upah harian + HPP Grooming + HPP Penitipan + ongkos.
5. Admin memasukkan dan menyetujui kasbon tanpa batas nominal maksimum yang ditentukan aturan bisnis. Pemberian kasbon menambah saldo kewajiban karyawan dan tercatat dalam riwayat/audit.
6. Saat upah akan dibayarkan, sistem menampilkan upah kotor dan saldo kasbon. Admin menentukan potongan/cicilan kasbon, boleh sebagian atau seluruh saldo.
7. Validasi memastikan potongan tidak melebihi upah kotor yang tersedia dan tidak melebihi saldo kasbon. Nilai pembayaran bersih tidak boleh negatif.
8. Sistem mencatat pembayaran upah, potongan kasbon, saldo kasbon tersisa, waktu, dan Admin pelaksana. Saldo kasbon yang belum lunas dibawa ke periode berikutnya.
9. Riwayat karyawan menampilkan komponen upah, saldo kekurangan, kasbon masuk, potongan/cicilan, pembayaran, dan saldo akhir secara terpisah.

Contoh ilustrasi: Rp50.000 upah harian + Rp80.000 HPP Grooming + Rp20.000 HPP Penitipan + Rp15.000 ongkos = Rp165.000 upah kotor. Jika Admin memotong kasbon Rp40.000, pembayaran bersih Rp125.000. Nilai ini contoh, bukan tarif default yang di-hardcode.

## Validasi relasi customer-kucing — detail operasional
1. Pengguna mencari dan memilih customer yang sudah ada atau mendaftarkan customer baru terlebih dahulu.
2. Alur input kucing hanya dibuka setelah Customer ID tersedia.
3. Sistem memvalidasi bahwa Customer ID benar-benar ada dan aktif sesuai aturan master data.
4. Jika Customer ID kosong atau tidak valid, penyimpanan ditolak dan pengguna diminta memilih atau mendaftarkan customer.
5. Jika valid, simpan kucing dengan Customer ID tersebut; satu kucing hanya terhubung ke satu customer.
