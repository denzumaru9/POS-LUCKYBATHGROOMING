# Audit Implementasi — Fondasi Transaksi Android

Tanggal audit: 2026-12-17
Branch: `feature/android-ui-foundation`
Ruang lingkup: pemeriksaan read-only atas MainActivity, TransactionRepository, TransactionDao, Room entities, dan PosDatabase. Tidak ada perubahan kode bisnis pada audit ini.

## Yang sudah terverifikasi di kode

- Customer dan kucing disimpan di Room; relasi kucing ke customer menggunakan foreign key.
- Bill memiliki header, baris item, dan pembayaran awal yang disimpan dalam satu operasi DAO beranotasi `@Transaction`.
- Validasi bill: tidak boleh kosong; nama item harus diisi; qty positif; harga tidak negatif; nilai subtotal baris dan total bill harus cocok; pembayaran awal tidak boleh melampaui total.
- Item Grooming/Penitipan diwajibkan terkait kucing. Cat ID juga diperiksa agar milik customer bill tersebut.
- Pembayaran lanjutan menggunakan operasi atomik; total pembayaran diverifikasi agar tidak melewati tagihan, lalu status transaksi diperbarui.
- Snapshot customer, nama item, harga, kuantitas, total baris, dan nama kucing dicatat pada transaksi.
- Room database versi 3 menyediakan migrasi 1→2 dan 2→3; migrasi 2→3 menambahkan alamat/catatan customer serta ras/jenis kelamin/tanggal lahir kucing dengan default aman untuk data lama. Tabel transaksi, baris, dan pembayaran memiliki indeks/foreign key sesuai skema.
- Build GitHub Actions #38 sukses dan menghasilkan artifact debug APK sekitar 17.9 MB. Ini membuktikan build, bukan uji penerimaan runtime di perangkat.

## Status UI/UX terbaru

- Acuan UI/UX resmi 22 halaman tersimpan di `UI_UX_MYBILL_SPEC.md`.
- Bottom navigation sudah menggunakan Beranda, Transaksi, Customer, dan Lainnya.
- Dashboard telah diringkas menjadi KPI placeholder dan pintasan operasional; angka KPI belum terhubung ke query laporan/pembayaran.
- Form Customer & Kucing telah memuat alamat/catatan customer serta ras, jenis kelamin, tanggal lahir/usia, dan catatan kucing. Relasi customer-kucing tetap divalidasi repository.
- Form transaksi memakai dropdown kategori dan customer; pencarian customer pada dropdown transaksi serta tampilan jumlah kucing per customer masih perlu disempurnakan.
- Perbaikan navigasi pintasan dashboard telah masuk pada commit `3e8820124829b9523ad77c2eaec6a47b5d036d3d`.

## Status CI terbaru

- Run Android Build #60 (`49971049564`) untuk commit `3e88201`: JVM unit tests lulus; build Debug APK masih berjalan saat audit diperbarui. Belum ada kesimpulan build APK atau artifact.

## Target perangkat dan status kompatibilitas

- Perangkat uji utama yang ditetapkan: **vivo Y16**.
- Profil perangkat acuan: Android 12 / Funtouch OS 12, layar 6,51 inci HD+; perangkat tersedia dalam varian RAM yang berbeda sehingga pengujian perlu menyebutkan varian aktual.
- Konfigurasi Gradle yang diperiksa: `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`. Android 12 memenuhi minimum SDK secara konfigurasi.
- **Status kompatibilitas: belum terverifikasi pada perangkat fisik.** Kompatibilitas konfigurasi dan build CI tidak sama dengan bukti instalasi/runtime.
- Acceptance gate perangkat: instalasi APK; first launch dan splash; navigasi/layout pada resolusi layar; input dan transaksi; Room/database setelah app restart; operasi offline; penanganan lifecycle; stabilitas dan penggunaan memori; serta backup/restore setelah modulnya tersedia.
- Catat hasil uji dengan model/varian vivo Y16, versi Android/Funtouch OS, versi APK dan commit SHA. Jangan menyatakan siap dipakai atau rilis sebelum semua skenario wajib lulus.

## Gap dan risiko yang perlu ditangani sebelum rilis

1. **Autentikasi dan role belum diimplementasikan.** UI saat ini langsung membuka aplikasi tanpa login; Admin/Kasir dan otorisasi belum ditegakkan. Ini gap keamanan kritis, bukan sekadar UI.
2. **Harga transaksi masih bisa diketik manual oleh UI.** Belum ada master item/harga Admin yang menjadi sumber harga resmi dan membatasi Kasir memilih item aktif.
3. **Atribusi pengguna belum tersambung.** Entity pembayaran memiliki `recordedByUserId` nullable, tetapi alur transaksi/pembayaran belum mengisinya dengan akun aktif.
4. **Modul operasional lain masih placeholder:** kalender/okupansi, stok, absensi/upah, pengeluaran, laporan, dan pengaturan Admin.
5. **Acceptance test belum dibuktikan.** Build sukses tidak membuktikan transaksi gabungan, pembayaran bertahap, migrasi DB, restore, dan alur offline berjalan pada perangkat. Test runtime/unit perlu dijadwalkan dan hasilnya dicatat sebelum rilis.
6. **Skema dan aturan bisnis yang lebih luas belum tersedia pada fondasi saat ini:** HPP snapshot, refund/cancel dengan approval Admin, audit log, stok per product_id, upah harian/carry-forward, alokasi biaya penjemputan, dan ledger keuangan.

## Urutan tindak lanjut yang disarankan

- Lanjutkan implementasi tahap sesuai roadmap dan jangan menganggap placeholder sebagai fitur selesai.
- Login/role, hash password, lockout, pemulihan Admin, dan audit trail harus dirancang sebagai satu jalur keamanan yang konsisten sebelum fitur sensitif dibuka.
- Integrasikan master item dan harga Admin sebelum penggunaan Kasir di lingkungan nyata.
- Tambahkan pengujian DAO/repository dan migrasi; jalankan acceptance test di akhir pada perangkat target.
- Hindari mengubah transaksi historis saat harga atau konfigurasi Admin berubah; pertahankan snapshot.

Audit ini hanya mencatat gap yang ditemukan; tidak mengubah atau melemahkan kontrol keamanan.


## Pembaruan UI dan CI — 2026-12-17

- CI Android Build #111 untuk commit `b52f369f9a080b2bef645949d3cee5e05f4d45ef` berstatus **success**; unit test lulus. Build APK penuh tidak dijalankan pada workflow tersebut karena checkpoint APK bersifat manual.
- `PendingStagesScreen.kt` ditambahkan sebagai hub UI untuk Tahap 4 dan Tahap 6–12; `MainActivity.kt` menghubungkannya dari tab Lainnya.
- Setiap tahap menampilkan area UI dan batas integrasi. Kontrol bisnis tidak diaktifkan karena repository/use case untuk modul tersebut belum tersedia.
- `UI_IMPLEMENTATION_MAP.md` menjadi sumber acuan tunggal status layar, entry point, aturan integrasi, dan checklist anti-pengulangan.
- Status tahap roadmap tidak berubah menjadi selesai. Belum ada bukti build APK untuk perubahan UI baru ini, uji runtime, atau uji fisik pada vivo Y16.


## Koreksi audit keamanan dan pembaruan UI — 2026-12-17

Pembaruan ini menggantikan pernyataan gap lama yang tidak lagi sesuai dengan implementasi pada branch saat ini:

- **Autentikasi lokal sudah diimplementasikan:** first Admin, login, role CREATOR/ADMIN/KASIR/KARYAWAN, hash PBKDF2 salted, lockout setelah kegagalan berulang, dan pembatasan navigasi berbasis role. Pengujian repository mencakup skenario inti tersebut.
- **Audit trail lokal sudah tersedia:** tabel `audit_events`, pencatatan aktivitas autentikasi dan pengelolaan staf, serta trigger SQLite yang menolak UPDATE/DELETE pada tabel audit. Viewer audit tersedia di layar pengelolaan staf.
- **Manajemen staf Admin/Creator tersedia:** membuat akun Kasir/Karyawan, mengaktifkan/menonaktifkan akun, dan melihat 100 aktivitas terbaru. Perubahan kata sandi tersedia pada repository dengan re-autentikasi, tetapi alur UI perubahan kata sandi belum tersedia.
- **Atribusi transaksi dan pembayaran tetap menjadi gap:** field pencatat pembayaran masih nullable dan alur transaksi belum sepenuhnya mengikat identitas akun aktif.
- **Master item/harga, HPP snapshot, refund/cancel approval, ledger, kalender/okupansi, upah/carry-forward, pickup fee, laporan, serta backup/restore masih belum selesai.** Jangan menganggap layar kerangka sebagai fitur bisnis aktif.
- **Perbaikan layout:** layar Pengelolaan Staf menerima padding dari Scaffold agar konten tidak tertutup TopAppBar atau NavigationBar.
- **Status verifikasi:** CI terakhir yang diketahui sukses adalah commit `aae733f`; commit dokumen/kerja setelahnya perlu CI baru. Belum ada bukti build APK terbaru maupun uji fisik vivo Y16.


## Composition root Android — 2026-12-17

- PosAppContainer.kt ditambahkan sebagai composition root lokal; Room database menggunakan applicationContext dan repository customer/kucing, transaksi, serta autentikasi dibangun dari DAO yang sama.
- MainActivity.kt menggunakan container untuk wiring dependency. Ini mengurangi pembuatan dependency tersebar dan menjadi fondasi untuk pemisahan UI/domain/data selanjutnya.
- Tidak ada dependency server/cloud/network ditambahkan. CI untuk commit baru dan APK/runtime/device acceptance belum terverifikasi.


## Audit tindak lanjut branch master-service-catalog-room — 2026-12-17

### Bukti implementasi terbaru
- PR #5 masih draft/open, base `feature/android-ui-foundation`, HEAD `92d079a9d8aa0e976c64d7b15162cb985b415f61`; belum merged.
- Katalog layanan/item Room dan UI Admin/Creator sudah ada: tambah/edit, aktif/nonaktif, validasi kode unik, nama, kategori, satuan, harga non-negatif, dan snapshot transaksi lama tidak diubah.
- Room schema saat ini versi 6; migration 5→6 terdaftar pada builder, tetapi belum ada migration test eksplisit yang membuktikan upgrade DB versi 5.
- CI run #156 untuk HEAD `92d079a` sedang menjalankan JVM unit tests saat audit; belum ada hasil final.

### Temuan risiko/gap yang perlu ditangani
1. **Katalog belum menjadi sumber harga transaksi.** UI transaksi masih mengizinkan nama/kategori/harga manual; belum memilih item aktif dari `ServiceCatalogDao`, sehingga kontrol Admin atas harga belum ditegakkan end-to-end.
2. **Kategori katalog bebas teks.** Repository menerima kategori apa pun. Perlu kategori/domain terkontrol atau pemetaan yang divalidasi sebelum kategori dipakai menghitung HPP, penitipan, atau laporan.
3. **Atribusi pengguna transaksi/pembayaran belum lengkap.** `recordedByUserId` nullable tersedia pada payment entity, tetapi alur aktif belum konsisten mengisinya dengan user login; audit operasional transaksi juga belum lengkap.
4. **Migration test v5→v6 belum ada/belum terbukti.** Perlu tes upgrade dari database v5, cek tabel/index, data lama tetap utuh, dan validasi Room schema.
5. **HPP dan snapshot belum ada di line transaksi.** Detail item menyimpan nama, kategori, qty, harga, total, dan catId; belum menyimpan persentase HPP, dasar hitung, nominal HPP, product_id, atau snapshot konfigurasi terkait.
6. **Validasi dan otorisasi katalog masih terutama melalui jalur UI/repository biasa.** Sebelum produksi, otorisasi Admin/Creator harus ditegakkan pada use case/domain dan repository; UI tersembunyi tidak cukup.
7. **Modul penitipan, keuangan, kalender, upah, laporan, dan backup/restore masih draft UI atau belum operasional.** Tidak ada bukti transaksi bisnis end-to-end untuk modul tersebut.
8. **Acceptance perangkat dan APK release belum dilakukan.** CI JVM bukan bukti APK terpasang, offline runtime, printer, atau vivo Y16.

### Prioritas teknis selanjutnya
- Tunggu hasil CI #156 untuk HEAD saat ini; jangan klaim validasi sukses sebelum hasil final.
- Tambahkan migration test Room v5→v6 dan test schema/data preservation.
- Integrasikan item aktif katalog ke transaksi serta validasi category dan role di layer domain/repository; pertahankan snapshot historis.
- Setelah integrasi, tambahkan snapshot HPP, identitas aktor transaksi/payment, dan audit event dengan test.
- Lanjutkan implementasi Tahap 6–11 secara bertahap; draft UI tidak boleh dianggap modul siap operasi.
- Tuntaskan acceptance test akhir dan uji fisik vivo Y16 sebelum release.


## Update integrasi katalog transaksi — 2026-12-17

- `TransactionRepository` sekarang menerima `ServiceCatalogDao` dari `PosAppContainer` dan menyediakan API `createBillFromCatalog(...)` untuk membuat bill berdasarkan ID item katalog.
- API tersebut memverifikasi item ditemukan dan masih aktif, menggunakan kategori/nama/harga tersimpan di master data (bukan nilai harga dari pemanggil), lalu membuat line transaksi melalui validasi bill yang sudah ada.
- Snapshot transaksi mencatat nama dan harga saat bill dibuat; perubahan harga katalog berikutnya tidak mengubah bill lama.
- Test repository ditambahkan untuk harga yang berasal dari katalog, snapshot nama/harga/total, relasi catatan kucing, dan penolakan item nonaktif sebelum bill disimpan.
- **Batas saat ini:** UI Transaksi belum diubah untuk memilih item katalog. Jalur input manual lama masih ada, jadi kontrol harga belum end-to-end. API baru ini adalah fondasi integrasi domain/repository, bukan klaim modul transaksi sudah memakai katalog.
- Commit implementasi: `c79e01a0d6f852ec621ef1ff6256fbb0a17ef8e`, test: `87bf65e739ea965dff0c85a6491d45b2ae1c031d`, wiring: `e3a43702660752a11f762f76ba9a3107c61348b9`, dokumentasi: `e4807cfdcdc963e4beae4f798a62a6a58a6bb8ae`.
- CI untuk HEAD terbaru belum selesai/terkonfirmasi saat catatan ini dibuat. Migration test v5→v6, UI pemilihan katalog, kategori/domain validation, dan actor attribution tetap prioritas.


## Integrasi UI transaksi dengan katalog aktif — 2026-12-17

- Form transaksi sekarang menampilkan pilihan dari katalog aktif Room, termasuk kode/nama/harga; harga ditampilkan read-only dan kategori ikut berasal dari record master.
- Draft baris transaksi membawa ID katalog. Saat bill disimpan, UI memanggil `createBillFromCatalog(...)` dan repository mengambil kembali data master serta memvalidasi item masih aktif, sehingga harga terbaru dipakai saat penyimpanan dan snapshot bill tetap independen dari perubahan berikutnya.
- Validasi relasi kucing untuk Grooming/Penitipan tetap dijalankan pada repository. Item nonaktif tidak tampil pada picker dan akan ditolak bila status berubah sebelum penyimpanan.
- Jalur manual `createBill(...)` masih tersedia pada repository untuk use case/test lama, tetapi form pembuatan bill aktif telah dialihkan ke katalog.
- UI_IMPLEMENTATION_MAP.md mencatat alur dan batas. HPP, actor attribution/audit transaksi, stok, multi-product ID/cost price, serta migration test v5→v6 belum dikerjakan.
- CI #164 untuk commit `7ef5770` sukses pada JVM unit tests (APK step skipped). CI #165 untuk perubahan UI awal sedang berjalan; CI #167 untuk HEAD dokumentasi/integrasi terbaru terdaftar pending. Jangan menganggap HEAD terbaru tervalidasi sebelum run #167 final.


## Audit tambahan migrasi katalog — 2026-12-17

- Menambahkan `ServiceCatalogMigrationTest` untuk menjalankan SQL migrasi v5→v6 pada SQLite database ber-versi 5 dan memverifikasi tabel, kolom, indeks, serta insert/read.
- Tes bersifat terisolasi untuk migration 5→6; belum merupakan Room MigrationTestHelper terhadap schema v5 penuh dan belum membuktikan preservation data tabel lama. CI terbaru untuk batch ini masih harus diverifikasi setelah commit tes.


## Security boundary review — catalog CRUD — 2026-12-17

- Current navigation exposes Master Katalog only to Admin/Creator, but `ServiceCatalogRepository` mutation methods accept no authenticated actor and do not re-check account status/role. This is UI-level restriction, not a repository/domain authorization boundary.
- Before production activation, move catalog mutations behind an authorized use case/repository contract that validates the current actor against persisted active account + role, and test Kasir/Karyawan rejection, inactive-account rejection, Admin/Creator success, and Creator/Admin hierarchy limits. Do not treat hidden navigation as authorization.
- This review is recorded as a security gap; no role bypass was introduced in this batch. The new migration test validates only the isolated 5→6 catalog SQL, not full Room v5 upgrade preservation.
- CI run #172 for HEAD `bc9bd6c6b606e6b3833d6bc40879ea60233e6080` is pending; no success claim until it completes.


## Atomicity katalog dan audit — 2026-12-17

- Operasi tambah, ubah, aktifkan, dan nonaktifkan katalog kini memakai metode @Transaction pada ServiceCatalogDao untuk menggabungkan perubahan master dengan penulisan audit event.
- Jika insert audit gagal, perubahan katalog pada transaksi Room yang sama harus ikut rollback. Tes regresi membuat trigger SQLite yang sengaja menggagalkan audit SERVICE_CATALOG_CREATED, lalu memastikan katalog dan audit tidak menyisakan record.
- Audit penolakan akses tetap dicatat melalui jalur terpisah karena percobaan yang ditolak tidak boleh membatalkan pencatatan penolakan.
- Batch ini belum menutup kebutuhan migration test Room penuh v5→v6, kategori domain terkontrol, HPP, stok, actor attribution transaksi/payment, dan acceptance perangkat.
- CI harus diverifikasi terhadap HEAD batch ini; belum ada klaim sukses sebelum hasil GitHub Actions final tersedia.


## Audit pembaruan katalog dan snapshot transaksi — 2026-12-17

Catatan ini memperbarui temuan audit historis di atas; status implementasi yang lebih baru adalah:
- PR #5 tetap draft/open dan belum merged.
- UI transaksi sudah memilih item aktif dari katalog. Harga pada draft tidak dapat diedit manual; saat penyimpanan repository memvalidasi ulang ID aktif dan mengambil nama/kategori/harga master terbaru.
- `transaction_lines.catalogItemId` kini menyimpan identitas item sumber pada bill baru, sedangkan nama dan harga tetap disimpan sebagai snapshot. Dua master item dengan nama tampilan sama tidak digabung.
- Room schema dinaikkan ke versi 7 melalui migrasi 6→7 yang menambahkan kolom nullable; transaksi historis mempertahankan nilai null pada kolom baru.
- Validasi Grooming/Penitipan pada repository dan DAO menangani kapitalisasi serta spasi tepi secara konsisten.
- Tes baru mencakup identitas item katalog yang berbeda, migrasi 6→7 yang mempertahankan baris historis, dan rollback atomik katalog/audit untuk create/update/activation.
- CI #194 untuk batch ini sedang berjalan ketika catatan diperbarui. Jangan menyatakan perubahan versi 7 tervalidasi sampai workflow pada commit kode terkait berakhir sukses.
- Kategori katalog masih teks bebas; daftar kategori resmi/domain validation belum diputuskan. HPP, tarif penitipan, inventaris/stok, laporan, dan modul operasional lain belum dianggap selesai.


## Audit verifikasi lanjutan PR #5 — 2026-12-17

Bagian ini adalah status terbaru dan memperbarui gap historis pada catatan audit sebelumnya. Catatan lama dipertahankan sebagai riwayat perkembangan, bukan status terkini.

- **Migrasi Room:** ditambahkan tes yang membuat database lengkap versi 5 dengan data customer, kucing, transaksi, rincian, pembayaran, akun staf, dan audit; kemudian membuka database melalui Room dengan migrasi 5→6→7. Pembukaan Room juga menjalankan validasi skema versi 7. Tes memeriksa snapshot transaksi dan pembayaran lama serta memastikan `catalogItemId` pada baris historis tetap NULL. Hasil CI tes ini masih menunggu.
- **Kategori katalog:** pilihan UI dibatasi ke `Grooming`, `Penitipan`, dan `Lainnya`. Repository menormalkan kapitalisasi/spasi, menerima alias historis `Produk` sebagai `Lainnya`, dan menolak kategori yang tidak dikenal saat tambah/edit. Validasi relasi kucing menggunakan helper domain yang sama pada UI, repository, dan DAO.
- **Otorisasi katalog:** repository memverifikasi akun tersimpan masih aktif dan role sesi cocok dengan role database serta hanya Admin/Creator yang dapat menulis. Tes ditambah untuk seluruh mutasi Creator, penolakan update/aktivasi Kasir dan Karyawan, serta kategori tidak valid. Mutasi master dan audit sukses atomik dalam Room. Hasil CI untuk tes tambahan masih menunggu.
- **Dokumentasi:** MASTER_DATA_IMPLEMENTATION.md, SECURITY_MODEL.md, dan UI_IMPLEMENTATION_MAP.md diperbarui. Catatan lama yang menyatakan kategori bebas teks atau mutasi katalog belum memiliki pemeriksaan role adalah catatan historis yang sudah diperbarui oleh bagian ini.
- **APK:** build APK belum dijalankan pada checkpoint ini. Workflow manual menyediakan opsi `build_apk=true`; perlu dijalankan pada HEAD terbaru dan artifact diperiksa. JVM test pass saja tidak membuktikan APK terpasang atau berjalan di perangkat fisik.
- **Batas yang tetap ada:** HPP snapshot, tarif penitipan, inventaris/stok, actor attribution transaksi/pembayaran, refund approval, dan modul operasional tahap 6–11 belum menjadi fitur operasional. PR #5 tetap draft dan belum merged.


## Pengetatan kategori pada seluruh jalur transaksi — 2026-12-17

- Kategori baru dinormalisasi di `TransactionRepository` dan diperiksa ulang di `TransactionDao`, sehingga pemanggilan langsung repository/DAO tidak dapat menyimpan typo kategori yang melewati UI.
- Alias historis `Produk` disimpan sebagai `Lainnya`; nilai lain di luar `Grooming`, `Penitipan`, dan `Lainnya` ditolak sebelum bill tersimpan.
- Aturan wajib relasi kucing menggunakan helper kategori yang sama di UI, repository, dan DAO. Grooming/Penitipan wajib terhubung ke kucing milik customer transaksi; Lainnya tidak otomatis dianggap layanan Grooming/Penitipan.
- Test tambahan mencakup normalisasi kapitalisasi, alias Produk, penolakan kategori tak dikenal, dan tidak adanya header transaksi saat kategori ditolak.
- Status CI untuk commit setelah penambahan test ini belum berhasil diverifikasi; jangan menganggap tes lulus sebelum workflow terbaru selesai.


## Security audit hardening — login attempt coverage (2026-12-18; CI pending)
- Login dengan username tidak dikenal kini mencatat event `LOGIN_FAILED_UNKNOWN_USER` tanpa menyimpan username input atau password di audit detail.
- Akun dengan role tersimpan tidak valid kini dicatat sebagai `LOGIN_REJECTED_INVALID_ROLE` sebelum ditolak.
- Test ditambahkan untuk memastikan username/password tidak tertulis pada audit event unknown-user.
- Commit kode terakhir yang mencakup perubahan ini dan migrasi HPP: `17338afc25ef3bc0955537303f7945f87af15a29`. CI #50233468969 pending; jangan tandai hardening ini tervalidasi sebelum run selesai.


## CI checkpoint terbaru — 2026-12-18
- HPP Penitipan + migration v12→v13, test snapshot checkout/historic rate, migration preservation/default-zero, HPP setting authorization/audit tests, serta audit login unknown-user berada dalam batch branch.
- SHA terakhir saat pencatatan: `6ab3ba74140de2dcf061075b0b96695c800e9323`; GitHub Actions #50233655749 pending. Run sebelumnya pada SHA 8967c1e gagal compile karena migration v12→v13 belum dideklarasikan; perbaikannya sudah ditambahkan pada commit 17338af.
- Jangan menandai batch sebagai lulus sebelum CI pada SHA terbaru berhasil.


## Admin staff password reset UI (2026-12-18; CI pending)
- Added target account reset dialog in `StaffManagementScreen.kt`: managing actor re-enters their current password, sets a new target password, and the repository enforces role, active account, current-password validation, and append-only audit.
- Admin UI does not expose reset for Creator accounts; Creator remains able to manage/reset accounts under repository rules.
- Added test for Admin reset of Cashier, denial with incorrect current password, successful new login, and correct audit actor/subject IDs.
- Commit `a83dc62a76066d5728c279d7cbb9634ef24fd30b`, Actions #50234014110 pending. Build and device acceptance remain unverified.


## Audit lanjutan: atribusi sesi dan audit operasional — 2026-12-18

Branch yang diperiksa: `feature/android-ui-foundation` (commit `7e8bca9`). Pemeriksaan read-only terhadap repository, DAO, UI caller, dan test Room.

### Temuan terkonfirmasi

- `TransactionRepository.createBillFromCatalog`, `createBill`, dan `addPayment` tidak menerima objek sesi/aktor. `TransactionDao.insertCompleteBill` dan `appendPayment` menyimpan data transaksi tanpa mengikat identitas petugas yang terautentikasi.
- `TransactionPaymentEntity.recordedByUserId` tersedia tetapi nullable dan jalur pembayaran POS saat ini tidak mengisinya. Tidak ditemukan audit event transaksi atau pembayaran dari alur tersebut.
- `CustomerCatRepository.addCustomer` dan `addCat` juga tidak menerima sesi, tidak memvalidasi sesi aktif, dan tidak menulis audit event untuk penambahan data.
- UI `MainActivity.kt` memiliki `currentUser` untuk tampilan dan akses layar, tetapi pemanggilan repository customer/kucing serta transaksi yang diperiksa tidak meneruskan aktor tersebut.
- Boarding memiliki pola yang lebih kuat: repository menerima `AuthenticatedUser`, pemeriksaan sesi, dan DAO terotorisasi yang menulis audit atomik. Namun bill POS hasil checkout masih perlu konsistensi atribusi transaksi dan pembayaran.
- Test Room untuk transaksi dan customer/kucing menguji validasi serta persistensi, tetapi belum menguji aktor aktif/nonaktif, penolakan sesi palsu/kedaluwarsa, atau audit event create bill/payment/customer/cat.

### Rencana perbaikan terkoordinasi

1. Menetapkan aktor wajib di boundary repository untuk create bill, pembayaran lanjutan, customer, dan cat; sesi divalidasi menggunakan `AuthRepository.isCurrentSession`.
2. Memperluas DAO/use case agar pemeriksaan akun aktif dan role dilakukan ulang dalam transaksi Room, sehingga tidak hanya bergantung pada validasi UI.
3. Menyimpan `recordedByUserId` pada setiap pembayaran dan mencatat audit event create bill, payment received, customer created, dan cat created secara atomik bersama data bisnis.
4. Menjaga checkout boarding + bill + audit dalam satu transaksi database; pastikan actor/snapshot terhubung ke bill dan pembayaran tanpa memecah atomicity.
5. Menambah test: sesi valid, logout/sesi stale, aktor tidak aktif, aktor/role tidak cocok, audit dan data bisnis commit bersama, rollback jika audit gagal, serta audit tidak terduplikasi.
6. Perbarui seluruh pemanggil UI dan fixture test sebagai satu perubahan terintegrasi; jalankan JVM tests/CI dan cek migrasi bila skema berubah.

### Status dan batas

Ini temuan audit dan rencana, bukan klaim implementasi. Belum ada perubahan enforcement keamanan pada commit ini. Karena enforcement sesi/aktor menyentuh kontrol akses dan operasi uang, perubahan kode lengkap perlu keputusan/otorisasi eksplisit sebelum dilakukan. Validasi CI diperbarui 2026-12-18: Android Build #310 pada commit `7e8bca9f5cc0f49b5f6ee4f5ca913331e00ae3c5` berstatus **success**, dan langkah JVM unit tests selesai **success**. Langkah `assembleDebug` serta upload APK sengaja **skipped** karena run dipicu push, bukan `workflow_dispatch` dengan `build_apk=true`. Head branch saat audit ulang adalah `78b2be390f0ed4b195f2021ae2ece45a28e6dbf4`; tidak ditemukan workflow run pada head ini. Maka bukti CI lulus hanya berlaku untuk commit `7e8bca9`, bukan otomatis untuk head branch terbaru. Build APK dan acceptance visual perangkat tetap belum terverifikasi.

## Boundary review: AuthRepository session token vs business repositories — 2026-12-18

Read-only code review at head `5591e62aa78694a51be648dc6f69aa76e431d73c` confirms the current session guard is object-identity based: `AuthRepository.isCurrentSession(actor)` accepts only the exact `AuthenticatedUser` instance issued by login, and `logout()` clears that in-memory reference. This is a useful session boundary, but business repositories currently do not receive that repository/session token, so it is not enforced on those write paths.

### Confirmed write-path boundaries

- `TransactionRepository` has no `AuthRepository` dependency or actor parameter on bill creation/payment methods; `TransactionDao` validates bill/payment data but cannot verify a live staff session.
- `TransactionPaymentEntity.recordedByUserId` is nullable; the normal POS payment repository path does not assign it.
- `CustomerCatRepository` inserts customer/cat records directly through `CustomerCatDao` without actor/session validation or audit insertion.
- `AuditEventDao` provides insertion/query access, but these write paths do not currently call it.
- UI-level `currentUser` visibility is not equivalent to enforcement at the repository/database write boundary.

### Safe implementation order for the authorized security batch

1. Add explicit actor/session dependency to the repository construction boundary and pass the login-issued object from UI/use-case calls. Avoid accepting a newly reconstructed actor DTO as proof of login.
2. Add Room-side authorized write operations that re-check persisted account active state and permitted role inside the same transaction as business writes; define behavior for Creator/Admin/Kasir/Karyawan by operation rather than assuming one universal role.
3. Record the acting staff ID for initial and subsequent payment entries; create bill/customer/cat audit events atomically with data writes. Keep audit details free of credentials and sensitive customer information.
4. Preserve boarding checkout's single-transaction stay + bill + audit behavior and make actor attribution consistent without weakening its existing authorization.
5. Add failure/rollback and stale-session tests before wiring all UI callers. Cover valid actor, forged/copied actor, logout/stale session, deactivated account, role denial, correct actor attribution, audit rollback, partial/full payment, and boarding checkout atomicity.
6. Update constructors/callers/test fixtures as one coherent change; run focused tests then one full JVM suite checkpoint. Review Room schema/migration only if fields or constraints actually change. APK build remains deferred until device checkpoint.

**Status:** this is a reviewed implementation blueprint, not a code change or proof of enforcement. No business write-path security code was altered in this documentation-only step.

## Reconciliation of recent main-side business-rule commits — 2026-12-18

Compared the 7 commits on `main` after the shared merge base with the feature branch. Five are documentation decisions enforcing customer-first cat registration; two are read-only Autonomous Engineering A1/A2 workflow/document additions. The feature branch already contains the A1/A2 files and corresponding autonomy docs, so those two workflow commits do not need to be blindly cherry-picked/merged.

The customer-first rule was missing/less explicit in feature-branch copies of three business documents. It has now been aligned in:
- `RULES.md` — section 12.1 requires customer selection/registration before cat entry, valid customer_id, and rejection of orphan cat saves.
- `BUSINESS_RULES_PENDING.md` — records the same rule as settled business behavior, not an open decision.
- `SYSTEM_FLOW.md` — flow directs the user to create/select a customer first and rejects cat save without valid customer_id.

The rule was consolidated to avoid duplicate numbering in RULES.md. This is documentation reconciliation only; no database/UI enforcement is claimed from these doc commits. Runtime implementation still needs tests verifying the repository/Room write boundary rejects missing or invalid customer relations.

## Customer/cat Room write-boundary regression tests — 2026-12-18

Added focused regression tests in `CustomerCatRepositoryRoomTest.kt`:
- blank cat name is rejected and leaves the cats table unchanged;
- direct DAO insertion with a nonexistent customer ID is rejected by the Room foreign-key constraint and leaves no cat row.

Existing tests also cover repository rejection of nonexistent customer IDs, successful cat/customer linkage, and blank customer-name rejection. These tests strengthen the runtime data-integrity evidence beyond documentation. They do not add actor/session authorization or audit attribution to customer/cat creation; that remains a separate security implementation batch.

Commit: `42d3d8ebc21f26e38dd9d0b3f3a9147f0b287ba7`. No CI result is claimed until a workflow run for this commit is observed.

## Customer-first runtime flow source inspection — 2026-12-18

Further read-only inspection of `MainActivity.kt` confirms the Customer & Cat UI only renders the cat-registration form when `selectedCustomer` resolves from the local customer list. Otherwise it shows: “Pilih atau tambahkan customer terlebih dahulu.” The add-cat action passes that selected customer's persisted ID to `CustomerCatRepository.addCat`. The repository rejects blank cat names and checks `dao.getCustomer(customerId)` before inserting; the `cats.customerId` Room foreign key additionally protects direct DAO writes against nonexistent parent IDs.

**Current customer-first rule status:** UI gate + repository parent lookup + database foreign key + regression tests are present in source. A device/UI acceptance run and current-head CI result remain unverified. This does not solve the separate actor/session enforcement and audit attribution gap for customer/cat writes.
