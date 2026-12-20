# Peta Implementasi UI — LuckyPet POS

Tanggal pembaruan: 2026-12-17  
Branch kerja: `feature/android-ui-foundation`

## Tujuan dokumen

Dokumen ini adalah sumber acuan tunggal untuk status layar, navigasi, dan batas integrasi UI. Periksa dokumen ini sebelum membuat layar baru atau mengulang komponen yang sudah ada. Perbarui bagian status setiap kali UI, integrasi data, atau hak akses berubah.

## Prinsip yang tidak boleh dilanggar

1. Aplikasi tetap offline-only. UI tidak boleh menambahkan ketergantungan server/cloud.
2. Room adalah sumber data utama. Tampilan contoh, placeholder, atau state lokal bukan bukti data tersimpan.
3. Jangan mengaktifkan tombol simpan, setujui, hitung final, restore, cetak, atau ekspor sebelum repository/use case, validasi, hak akses, dan test tersedia.
4. Semua harga/tarif berasal dari konfigurasi Admin dan transaksi menyimpan snapshot historis. Jangan menyediakan input harga bebas untuk Kasir.
5. Jangan mengarang tarif, nilai HPP, metode valuasi stok, kebijakan refund, atau aturan bisnis yang belum disetujui.
6. Pertahankan relasi customer-kucing dan validasi kepemilikan pada domain/repository; UI saja tidak cukup.
7. Desain layar kecil untuk vivo Y16: scroll vertikal, teks terbaca, state kosong/loading/error, dan kontrol yang mudah disentuh.
8. Satu modul UI yang sudah ada harus dikembangkan di tempat. Jangan membuat layar duplikat dengan nama atau fungsi berbeda.

## Peta layar dan status

| Tahap | Area UI | File/entry point | Status UI | Integrasi yang belum boleh diasumsikan |
|---|---|---|---|---|
| 2–3 | Login, role, fondasi, transaksi dan customer | `MainActivity.kt`, package `security/`, `data/local/` | Fondasi sudah ada; lanjutkan hardening | Audit trail, uji perangkat, seluruh otorisasi end-to-end |
| 4 | Master data, harga, karyawan, kamar, identitas usaha, printer | `ServiceCatalogScreen.kt` (katalog layanan/item) + `PendingStagesScreen.kt` (modul lain) | CRUD katalog layanan/item lokal terhubung Room; modul master lainnya masih kerangka | Integrasi pemilihan item ke transaksi, kategori resmi, HPP/tarif, master kamar/pekerja, profil usaha, printer, dan acceptance/migration test |
| 5 | Transaksi grooming/item gabungan | `MainActivity.kt`, `TransactionRepository.kt`, `InvoicePdfExport.kt` | Bill gabungan, detail item, riwayat pembayaran/DP, pembayaran lanjutan, dan ekspor faktur PDF dari snapshot transaksi terhubung | Profil usaha pada header faktur, biaya tambahan/diskon, cetak thermal Bluetooth, template nota lengkap, dan uji hasil PDF masih tersisa |
| 6 | Reservasi, check-in/out, bill penitipan | `PendingStagesScreen.kt` → Tahap 6 | Kerangka UI dan daftar bagian | Penyimpanan reservasi, kapasitas/bentrok, hitung tagihan, pembayaran, nota |
| 7 | Keuangan, kas, pengeluaran, modal, alokasi | `FinanceManagementScreen.kt`, `FinanceReportScreen.kt`, `FinanceEntryRepository.kt` | Input pengeluaran/modal dan approval Kasir→Admin terhubung ke Room; laporan penerimaan/kas harian-bulanan-tahunan tersedia | Rekonsiliasi lengkap, bukti/attachment lokal, ekspor, laporan laba-rugi, dan alokasi biaya/pendapatan berbasis keputusan bisnis |
| 8 | Kalender dan okupansi | `BoardingCalendarScreen.kt`, `CalendarOccupancyDao.kt`, `BoardingStayScreen.kt` | Jadwal stay bulanan dan okupansi kamar aktif terhubung ke Room; nama customer/kucing, kamar, kelas, waktu, tarif snapshot tampil | Reservasi masa depan, deteksi bentrok reservasi, pembatalan, dan kalender grid per tanggal masih belum tersedia |
| 9 | Upah dan absensi | `PayrollManagementScreen.kt`, `PayrollRepository.kt`, `PayrollDao.kt` | Data karyawan, upah harian tetap, komponen ledger, pembayaran, kasbon, cicilan/potongan kasbon, dan audit terhubung ke Room | Absensi, impor HPP/ongkos dari transaksi sumber, saldo kekurangan omzet carry-forward, dan rekap periode masih belum lengkap |
| 10 | Dashboard laporan dan ekspor | `MainActivity.kt`, `FinanceReportScreen.kt`, `TransactionDao.kt`, `FinanceReportDao.kt` | Ringkasan dashboard harian dan laporan penerimaan/kas per periode terhubung ke query Room; laporan dibatasi Admin/Creator | Laba-rugi, laporan operasional rinci, ekspor laporan PDF/spreadsheet, dan rekonsiliasi penuh masih belum lengkap; ekspor CSV ringkasan kas/tagihan sudah tersedia |
| 11 | Backup, restore, ketahanan offline | `PendingStagesScreen.kt` → Tahap 11 | Kerangka UI dan daftar bagian | SAF, ekspor workbook, antrean retry, anti-duplikasi, restore tervalidasi |
| 12 | Acceptance test dan rilis | `PendingStagesScreen.kt` → Tahap 12 | Kerangka checklist UI | Eksekusi test, bukti vivo Y16, release APK, checksum |

## Navigasi saat ini

- Bottom navigation tetap: Beranda, Transaksi, Customer, Lainnya (menu sesuai role).
- Tab Lainnya membuka `PendingStagesScreen()`; Admin/Creator melihat pengaturan dan laporan, sedangkan Kasir mendapat akses terbatas ke pengajuan pengeluaran miliknya.
- Hub menampilkan Tahap 4 dan Tahap 6–12. Tahap 5 tetap menggunakan layar transaksi yang sudah ada.
- Memilih kartu membuka ringkasan bagian UI tahap terkait; tombol kembali mengembalikan daftar modul.
- Tab Lainnya tersedia untuk Admin/Creator/Kasir; modul sensitif tetap dibatasi di repository/UI. Kasir hanya melihat pengajuan pengeluarannya sendiri.

## Batas implementasi yang sudah dibuat

`PendingStagesScreen.kt` adalah kerangka navigasi/spesifikasi visual, bukan implementasi proses bisnis. Tidak ada perubahan database atau skema Room dalam penambahan UI ini. Kontrol proses bisnis belum diaktifkan; setiap item di layar hanya menjelaskan ruang lingkup yang akan dihubungkan setelah backend lokal dan aturan terkait siap.

### Aturan pengembangan lanjutan

- Jangan membuat ulang hub atau kartu modul. Tambahkan detail/aksi ke modul yang sama.
- Sebelum mengaktifkan aksi, catat nama repository/use case, sumber data, validasi, role yang diizinkan, error state, dan test.
- Ketika integrasi selesai, ubah status modul dari "kerangka UI" menjadi "terhubung sebagian" atau "terhubung", sertakan file dan bukti test.
- Jangan mengubah status roadmap menjadi selesai hanya karena layar tampil.
- Tahap 12 hanya selesai setelah acceptance checklist benar-benar diuji; build CI bukan pengganti uji perangkat.
- Jika aturan bisnis belum jelas, pertahankan sebagai catatan/tampilan nonaktif dan minta keputusan pemilik sebelum implementasi.

## Checklist anti-pengulangan untuk setiap sesi P

- [ ] Baca peta ini dan status CI terakhir.
- [ ] Periksa file/komponen yang sudah ada sebelum membuat yang baru.
- [ ] Pertahankan navigasi dan kontrol role.
- [ ] Implementasikan satu kelompok UI yang koheren, bukan duplikasi.
- [ ] Hubungkan hanya ke API/repository yang benar-benar tersedia.
- [ ] Tambahkan/update test yang relevan.
- [ ] Perbarui peta ini, ROADMAP, dan audit implementasi.
- [ ] Catat commit SHA dan hasil CI aktual; jangan mengklaim build/device test yang belum dilakukan.


## Pembaruan integrasi layar staf — 2026-12-17

- Layar `StaffManagementScreen` kini menerima `Modifier` dari pemanggil dan menerapkan padding konten Scaffold.
- Tujuan: mencegah konten layar pengelolaan staf berada di bawah TopAppBar atau NavigationBar.
- Ini perbaikan layout; tidak mengubah hak akses, skema database, atau aturan bisnis.
- Perubahan tetap memerlukan CI compile/unit test; APK dan uji perangkat belum diklaim.


## Batch fondasi katalog layanan/item — 2026-12-17

- Branch `feature/master-service-catalog-room` menambah entitas `service_catalog`, DAO, dan repository untuk kode unik, nama, kategori, satuan, harga Rupiah, status aktif, serta timestamp.
- Validasi repository: kode/nama/kategori/satuan wajib, harga tidak negatif, kode dinormalisasi uppercase dan harus unik; item dinonaktifkan tanpa hard delete.
- Room database dinaikkan dari versi 5 ke 6 melalui migration `MIGRATION_5_6`; transaksi lama tidak diubah dan wajib mempertahankan snapshot harga/nama.
- Test Room/Robolectric baru meliputi insert/normalisasi, kode duplikat, validasi nama/harga, serta deactivate tanpa menghapus item.
- UI CRUD katalog Admin/Creator ditambahkan melalui `ServiceCatalogScreen.kt` dan menu Lainnya: add/edit, soft deactivate/reactivate, daftar aktif/nonaktif; penyimpanan menggunakan `ServiceCatalogRepository`.
- Belum ada integrasi pemilihan katalog pada layar transaksi, test migrasi dari DB v5, atau hasil CI terverifikasi. Tidak ada perubahan role/login atau build APK manual.


## UI Master layanan & item — 2026-12-17

- Layar katalog terhubung pada menu Lainnya dan dibatasi navigasi Admin/Creator.
- Fitur tambah/edit kode, nama, kategori, satuan, harga Rupiah; daftar katalog; nonaktifkan/aktifkan kembali.
- Repository tetap menjadi validator dan transaksi lama tidak diperbarui retroaktif.
- CI belum diverifikasi untuk commit UI ini; APK dan device acceptance belum dijalankan.


## UI paralel tahap menunggu — 2026-12-17

- Instruksi utama: `UI_STAGE_IMPLEMENTATION_RULES.md`. Wajib dibaca sebelum menambah UI untuk tahap yang menunggu.
- Single source of truth layar: file ini. Jangan membuat ulang hub `PendingStagesScreen.kt` atau layar transaksi Tahap 5.
- Draft UI harus dilabeli belum terhubung; jangan aktifkan aksi operasional tanpa repository/use case, role, validasi, audit, error handling, dan test.
- Tahap 6–12 sudah memiliki outline kebutuhan dalam hub. Implementasi berikutnya menambah draft form/detail pada modul yang sama, bukan hub kedua.
- Setiap layar wajib mencatat role, source data, validasi, state, audit, test, status dan bukti CI/device.
- Status katalog Tahap 4: UI CRUD tersedia pada branch ini; integrasi transaksi dan migrasi/test/CI final masih belum terverifikasi.


## Draft form UI tahap menunggu — batch 2026-12-17

- `PendingStageDraftScreen.kt`: form draft untuk Tahap 6–12 (penitipan/reservasi, keuangan/kas, kalender, upah, laporan, backup/restore, checklist rilis).
- `PendingStagesScreen.kt`: tombol membuka draft dari detail modul yang sudah ada; tidak membuat hub/navigation baru.
- Draft hanya state layar lokal untuk preview; belum menyimpan database, menghitung bisnis, melakukan approval, export, backup/restore, atau acceptance.
- Role enforcement, repository/domain, audit, validasi operasional dan test integrasi tetap gate aktivasi.
- Aturan kerja: `UI_STAGE_IMPLEMENTATION_RULES.md`. CI untuk batch ini belum diverifikasi.


## Draft pengaturan master data tahap 4 — batch 2026-12-17

- `PendingStageDraftScreen.kt` kini menyediakan draft form konfigurasi HPP grooming, tarif penitipan VIP/Normal, kamar/kapasitas, pekerja/upah harian, identitas usaha, metode pembayaran, dan printer.
- Draft dibuka dari detail Tahap 4 di `PendingStagesScreen.kt`; tidak menambah hub/menu baru.
- Form masih local Compose state dan preview-only. Katalog layanan adalah bagian Tahap 4 yang sudah terhubung Room; field konfigurasi lainnya belum tersimpan dan belum menjadi master operasional.
- HPP grooming tidak berlaku untuk add-on; nilai tarif belum dikarang. CI dan compile untuk commit batch ini harus diperiksa; APK/device test belum dilakukan.


## Fondasi offline / Android backup — 2026-12-17

- AndroidManifest.xml tidak meminta permission INTERNET; aplikasi tidak memiliki izin jaringan Android.
- android:allowBackup="false" mencegah backup/transfer Android otomatis atas data aplikasi. Data bisnis tidak boleh mengandalkan cloud/device backup OS; backup resmi POS direncanakan pada Tahap 11 dengan SAF, validasi, audit, dan kontrol Admin.
- Status Tahap 2 tetap belum selesai sebelum CI terbaru, APK checkpoint, runtime dan acceptance offline pada vivo Y16 terverifikasi.


## Dependency wiring Tahap 2 — 2026-12-17

- PosAppContainer.kt adalah satu composition root untuk PosDatabase dan repository lokal customer/kucing, transaksi, serta auth.
- MainActivity mengambil dependency dari container; jangan buat database/repository kedua pada layar yang sama.
- Penambahan container tidak menambah dependency network/cloud dan tidak mengubah domain atau aturan bisnis.
- CI compile/unit test dan runtime belum diverifikasi untuk commit container ini.


## Integrasi katalog aktif pada UI transaksi — 2026-12-17

- Form tambah item transaksi kini memilih item dari master katalog aktif; kategori/nama/harga tampil dari record katalog dan harga bersifat read-only.
- Master katalog menggunakan pilihan kategori baku `Grooming`, `Penitipan`, dan `Lainnya`; `Produk` dinormalisasi sebagai alias `Lainnya`, kategori lain ditolak repository.
- Draft detail membawa ID katalog; penyimpanan bill menggunakan `createBillFromCatalog(...)` sehingga repository kembali memverifikasi status aktif dan mengambil harga terbaru saat transaksi disimpan.
- Catatan kucing tetap diwajibkan oleh validasi domain untuk kategori Grooming/Penitipan.
- Item katalog nonaktif tidak muncul di pilihan dan tetap ditolak repository jika status berubah sebelum save.
- Pengeditan draft baris transaksi lama perlu memilih ulang item master sebelum penyimpanan; jalur transaksi manual tidak lagi dipanggil dari form pembuatan bill.
- UI belum menampilkan unit katalog/aturan multi-item ID untuk varian cost-price; kebutuhan stok dan inventory belum diimplementasikan.


## Master layanan & item — enforcement akses

- `ServiceCatalogScreen` menerima aktor login dan dependency staff/audit; seluruh mutasi memanggil `ServiceCatalogRepository` dengan aktor.
- Repository memverifikasi ulang status dan role tersimpan pada setiap operasi tulis. UI role gate tetap dipertahankan sebagai lapisan pengalaman pengguna, bukan satu-satunya kontrol.
- Event perubahan dan penolakan akses dicatat pada audit log lokal. Uji role enforcement berjalan melalui Room/Robolectric; tunggu CI terbaru sebelum menyatakan batch tervalidasi.


## Checkpoint dan koreksi status implementasi — 2026-12-17 (Run #226)

- PR #5 katalog layanan/item telah di-squash merge ke branch kerja `feature/android-ui-foundation`; merge commit sebelumnya `b7f41096227216e13317af9f51be1018c7a00c92`.
- Integrasi katalog pada transaksi sudah tersedia: transaksi baru memilih item katalog aktif dan repository memvalidasi ulang item/harga saat penyimpanan. Snapshot historis transaksi tetap digunakan.
- Room schema saat ini versi 7; migration v5→v6 membuat katalog dan v6→v7 menambahkan `catalogItemId` nullable pada baris transaksi untuk menjaga data lama.
- GitHub Actions Run #226 pada commit `607c7dec1cba1c1b133bfd2a9ce403833cfc4232` sukses: JVM unit tests, assemble debug APK, dan upload artifact.
- Artifact `luckybathgrooming-debug-apk` tersedia di Run #226 sampai 2026-12-24; ukuran arsip 18,227,158 byte. Ini bukti build CI, bukan uji instalasi/runtime perangkat.
- Konfigurasi build manual checkpoint sudah dikembalikan ke mode manual-only; push rutin tidak menjalankan assemble APK.
- **Status aktual Tahap 4:** master katalog terhubung Room dan transaksi; master tarif/HPP, kamar/kapasitas, pekerja/upah, profil usaha, dan metode pembayaran masih belum tersimpan/terintegrasi.
- Gap berikutnya: tandai item grooming inti yang memenuhi syarat HPP secara terpisah dari add-on; tambahkan migration dan test. Jangan hitung nominal HPP sampai aturan pembulatan Rupiah dipastikan.
- Catatan status lama di bagian sebelumnya adalah historis; poin checkpoint ini menjadi status terbaru untuk merge, integrasi katalog, CI, dan APK.


## Branding dan splash checkpoint — 2026-12-17

- MainActivity.kt menampilkan simbol LuckyPet POS serta wordmark dan descriptor pada TopAppBar; Dashboard juga menampilkan identitas produk agar branding tetap jelas walau raster logo tidak termuat.
- SplashTheme memakai AndroidX Core SplashScreen dengan latar biru utama, simbol dual-pet, dan transisi kembali ke AppTheme; dipanggil melalui installSplashScreen() sebelum Activity dibuat.
- Manifest memakai adaptive launcher icon @mipmap/ic_launcher; foreground adalah vector mark dual-pet dengan palet biru/kuning/putih, bukan paw generik.
- Catatan: aset logo raster resmi dari paket LuckyPet_POS_Brand_Assets.zip belum dapat dimasukkan melalui jalur konektor file teks. Vector dual-pet ini adalah mark sementara berbasis brand guideline, bukan pengganti final artwork resmi. Jika file ZIP tersedia pada workspace/Codespaces, ekstrak logo/icon final ke resource Android dan ganti resource vector sebelum rilis.
- CI Run #228 pada commit c9a0565c5b286946ce2a51e512b693a2f5815e87 gagal satu test migrasi karena fixture upgrade full Room belum memasukkan migration v7→v8. Fixture telah diperbarui agar membuka schema v8; verifikasi CI batch branding terbaru masih menunggu.
- Tidak ada build APK penuh yang dijalankan untuk perubahan kecil ini; sesuai aturan efisiensi, gunakan JVM CI terlebih dahulu dan build APK pada checkpoint berikutnya.


## Status HPP & CI checkpoint — 2026-12-18

- HPP eligibility katalog Grooming inti, pengaturan rate lokal Admin/Creator, dan snapshot rate/basis/numerator pada baris transaksi sudah terhubung ke Room dan transaksi katalog.
- CI #263 (`56982cc9191d94e70d768c3b46d780a05e1104ba`) dan CI #264 (`caed050c4798c9ae3a6882b4b34410739fb4d50c`) sukses menjalankan JVM unit tests. #264 memvalidasi bahwa perubahan rate hanya memengaruhi bill baru dan snapshot bill lama tidak berubah.
- CI #264 sengaja melewati build debug APK dan upload artifact; belum ada bukti build APK atau uji runtime/perangkat pada checkpoint ini.
- Tahap 4 katalog + HPP kini terhubung sebagian ke data dan transaksi. Master tarif penitipan, kamar/kapasitas, pekerja/upah, profil usaha, dan metode pembayaran masih belum tersimpan/terintegrasi.
- HPP belum final untuk laporan: kebijakan pembulatan Rupiah belum ditentukan dan integrasi finance/report belum dilakukan. Jangan mengarang nominal final atau menghitung ulang histori dari rate terbaru.
- Fokus kerja berikutnya: implementasi master data penitipan/kapasitas dan upah configurable secara lokal, dengan migration, role validation, audit, dan tests; hindari membuat form operasional sebelum model/repository siap.


## Batch HPP Penitipan — implementasi checkout snapshot (2026-12-18; CI pending)
- `HppSettingsScreen.kt` diperluas untuk HPP Penitipan terpisah; penyimpanan melalui repository/DAO terotorisasi Admin/Creator dan audit event.
- `HppSettingsEntity.kt` dan Room v13 menambah rate Penitipan default 0 dengan migration v12→v13; nilai rate Grooming/metadata historis dipertahankan.
- `BoardingStayRepository.kt` menyimpan snapshot rate, basis, numerator HPP pada bill checkout; transaction line tetap terhubung stay, cat, dan customer.
- Test checkout menguji rate 25% pada bill lama dan 40% pada bill baru tanpa mengubah snapshot sebelumnya; test migration memastikan rate Grooming lama tetap dan rate Penitipan baru 0.
- CI terbaru #50233283640 pending untuk SHA `390abc48ad9c11653d440ad97ec526399ba5171f`; belum ada bukti lulus CI/APK/device.


## Pengelolaan staf — reset kata sandi dengan reauth (2026-12-18; CI pending)
- `StaffManagementScreen.kt` menambah aksi ganti/reset kata sandi pada akun yang boleh dikelola actor.
- Dialog meminta kata sandi actor saat ini untuk re-auth dan kata sandi baru target; password input masked, tidak disimpan dalam audit.
- Repository `AuthRepository.changePassword` tetap melakukan pemeriksaan actor aktif/role, verifikasi password saat ini, batas password baru, larangan Admin mengubah Creator, serta audit `PASSWORD_CHANGED` actor dan target.
- Test Room ditambahkan untuk Admin reset Kasir: password actor salah ditolak, reauth benar mengubah password, login target dengan password baru berhasil, dan audit actor/subject benar.
- CI #50234014110 untuk SHA `a83dc62a76066d5728c279d7cbb9634ef24fd30b` pending. UI runtime/APK belum diverifikasi.


## Verifikasi branding & launcher resource — 2026-12-18

Inspeksi statis branch (bukan uji visual pada perangkat):

- `MainActivity.kt` TopAppBar memanggil `Image(painterResource(R.drawable.luckypet_logo))` dan menampilkan teks LuckyPet POS serta subtitle POINT OF SALE • PET CARE. Jadi logo/header dashboard sudah ada pada source saat ini; screenshot dashboard yang tidak menampilkan branding perlu dicocokkan dengan APK/commit yang dipasang dan kondisi layout runtime, bukan langsung dianggap source belum memiliki logo.
- Aset `app/src/main/res/drawable-nodpi/luckypet_logo.webp` terdaftar pada tree branch; resource Android bernama `luckypet_logo` dipakai oleh dashboard, splash theme umum, dan adaptive launcher icon.
- Manifest mengatur label LuckyPet POS serta `@mipmap/ic_launcher` untuk icon launcher. Adaptive icon foreground merujuk `@drawable/luckypet_logo` dengan background biru.
- Splash diinisialisasi melalui `installSplashScreen()`. Theme umum memakai `@drawable/luckypet_logo`; resource values-v31 menggunakan `@drawable/ic_luckypet_mark` sebagai animated icon Android 12+.
- `ic_luckypet_mark.xml` ada, namun path vector statisnya memiliki koordinat sebagian di luar viewport 108×108. Perlu render/visual QA karena clipping atau komposisi ikon tidak dapat dipastikan hanya dari source.
- Status visual: branding/dashboard, splash, dan launcher **belum lulus device acceptance**. Perlu APK dari commit terbaru, screenshot first launch/dashboard, serta launcher icon di vivo Y16/Android 12. Screenshot lama dengan generic paw belum membuktikan asset terbaru terpasang.
- Jangan menyatakan visual defect selesai hanya berdasarkan referensi resource; uji perangkat dan APK SHA/commit tetap diperlukan.

## Checklist acceptance visual perangkat — 2026-12-18

Status saat ini: **BLOCKED — belum ada APK yang dibangun dari head branch terbaru dan belum ada bukti screenshot perangkat.** Checklist ini mencegah asset source yang benar dianggap sebagai hasil UI yang sudah tervalidasi.

1. Jalankan workflow Android Build secara manual pada SHA head branch terbaru dengan input `build_apk=true`; pastikan JVM unit tests dan `assembleDebug` sukses, lalu simpan SHA commit dan artifact APK yang sama.
2. Instal APK tersebut pada perangkat Android 12+ melalui instalasi bersih; pastikan versi yang diuji berasal dari SHA/artifact checkpoint, bukan APK lama yang tertinggal.
3. Buka aplikasi pertama kali: amati splash LuckyPet POS, logo tidak terpotong, latar/ikon sesuai resource dan splash berpindah ke layar utama dengan normal.
4. Pada dashboard: pastikan logo LuckyPet POS, nama aplikasi, dan subtitle tampil jelas; cek header tidak terpotong atau hilang pada ukuran layar perangkat.
5. Keluar ke launcher: periksa ikon LuckyPet POS tampil sebagai brand yang benar, bukan ikon generic paw; cek tampilan adaptive icon pada launcher dan daftar aplikasi.
6. Simpan bukti screenshot splash (bila dapat diambil), dashboard, dan launcher; catat model/versi Android serta SHA APK. Tandai acceptance lulus hanya jika seluruh bukti sesuai.
7. Jika ada perbedaan, cocokkan resource/theme/manifest dengan APK terpasang terlebih dahulu; perbaiki asset/layout hanya setelah masalah dapat direproduksi.

Pemeriksaan source resource saja tidak memenuhi acceptance visual. Build APK penuh tetap checkpoint khusus, tidak dijalankan untuk setiap perubahan kecil.


## Integrasi keuangan, pengupahan, dan laporan — 2026-12-21

- `FinanceManagementScreen.kt` menjadi layar operasional buku kas: Admin/Creator dapat mencatat pengeluaran/modal dan menyetujui pengajuan Kasir; Kasir hanya dapat mengajukan pengeluaran.
- `FinanceEntryRepository.observeEntries(actor)` menerapkan pembatasan pembacaan: Admin/Creator melihat ledger keseluruhan, Kasir hanya melihat catatan yang dibuat oleh akunnya sendiri.
- Semua pencatatan tetap memakai repository/DAO Room yang sudah ada, termasuk validasi role, status pending untuk Kasir, persetujuan Admin/Creator, dan audit atomik.
- `PayrollManagementScreen.kt` menghubungkan data karyawan, tarif upah harian, ledger komponen, pembayaran, kasbon, dan cicilan ke repository/DAO yang sudah tersedia. Upah harian dicatat maksimal satu kali per karyawan per hari lokal; potongan kasbon dari upah mengurangi saldo upah melalui payout tercatat.
- `FinanceReportScreen.kt` menampilkan penerimaan pembayaran POS serta catatan pengeluaran/modal per periode. Laporan ini bukan laporan laba-rugi.
- Implementasi dan integrasi di atas belum diuji/di-build karena mode implementasi-terlebih-dahulu yang sedang berlaku. Status acceptance tetap tertunda; jangan menyimpulkan runtime berhasil hanya dari source.


## Kalender penitipan terhubung ke Room — 2026-12-21

- `BoardingCalendarScreen.kt` memakai `CalendarOccupancyDao` yang sama dengan composition root; tidak membuat database/repository duplikat.
- Query kalender menggabungkan stay dengan customer, kucing, dan kamar serta memfilter stay yang beririsan dengan rentang bulan yang dipilih.
- Okupansi aktif dihitung dari stay berstatus `ACTIVE` terhadap kapasitas kamar aktif.
- Layar ini merupakan jadwal stay aktual, bukan sistem reservasi masa depan. Reservasi, konflik tanggal sebelum check-in, dan pembatalan masih menjadi pekerjaan tersisa.
- Implementasi belum di-build atau diuji karena instruksi pemilik untuk menunda seluruh pengujian.


## Faktur PDF dari transaksi tersimpan — 2026-12-21

- `InvoicePdfExportButton` ditambahkan pada detail transaksi tersimpan, bukan pada draft transaksi.
- `InvoicePdfWriter` mengambil header transaksi, snapshot nama customer, snapshot rincian item/kucing, harga, total, dan seluruh riwayat pembayaran dari data Room yang sudah dimuat.
- Pengguna memilih lokasi/nama file melalui Android Storage Access Framework; output ditulis ke URI yang dipilih dan tidak memerlukan internet.
- Nilai historis diambil dari transaksi tersimpan, bukan harga master terkini. Pembayaran DP/lanjutan dan sisa tagihan ditampilkan terpisah.
- PDF saat ini merupakan implementasi faktur dasar. Profil usaha (alamat/email), biaya tambahan/diskon, pembagian halaman untuk dokumen sangat panjang, dan printer Bluetooth belum terintegrasi. Belum di-build atau diuji sesuai instruksi pemilik.


## Laporan tagihan dan piutang POS — 2026-12-21

- `FinanceReportDao.billingSummary` mengelompokkan nilai tagihan berdasarkan tanggal transaksi dibuat, menghitung jumlah bill, dan menghitung sisa tagihan berdasarkan seluruh pembayaran tersimpan.
- `FinanceReportScreen` menampilkan tagihan, jumlah transaksi, piutang dari cohort transaksi periode, penerimaan aktual berdasarkan tanggal pembayaran diterima, serta buku kas dan perubahan kas bersih secara terpisah.
- Perbedaan tanggal transaksi dan tanggal penerimaan ditulis eksplisit pada catatan laporan agar nilai tagihan tidak disamakan dengan uang yang sudah diterima.
- Laporan belum menjadi laba-rugi; HPP dan beban yang belum dipetakan ke sumber transaksi tidak boleh dianggap sebagai laba.


- Review pengeluaran mendukung persetujuan dan penolakan; penolakan mewajibkan alasan dan menyimpan status, approver, waktu, serta audit event secara atomik.


- `FinanceReportScreen.kt` juga menyediakan ekspor CSV lokal melalui Storage Access Framework untuk ringkasan tagihan/piutang, penerimaan per metode, pengeluaran, modal, dan perubahan kas bersih. Ekspor ini tidak mengubah data Room.
