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
