# Model Keamanan dan Matriks Otoritas — LuckyPet POS

Status: keputusan pemilik yang telah ditetapkan sebagai standar lintas-modul. Dokumen ini melengkapi RULES.md, SYSTEM_FLOW.md, dan ROADMAP.md.

## 1. Hierarki peran

**CREATOR → ADMIN → KASIR / KARYAWAN**

- **CREATOR:** otoritas sistem tertinggi, mengendalikan administrasi tingkat sistem dan perlindungan Creator. Tidak dibuat dari menu Admin atau alur staf biasa; hanya melalui bootstrap khusus yang dilindungi. Tidak dapat dinonaktifkan melalui pengelolaan staf biasa.
- **ADMIN:** pengelola bisnis, konfigurasi, data master, laporan, keuangan, serta akun Kasir/Karyawan. Tidak memiliki hak untuk menghapus atau mengubah diam-diam audit trail.
- **KASIR:** menjalankan transaksi, pembayaran, customer/kucing, dan pengajuan pengeluaran/refund sesuai izin. Tidak boleh menyetujui refund yang diajukan atau diproses sendiri.
- **KARYAWAN:** menjalankan tugas operasional yang ditugaskan dan melihat data pribadi sendiri. Tidak memiliki akses ke seluruh data bisnis.

## 2. Matriks otoritas minimum

| Area | CREATOR | ADMIN | KASIR | KARYAWAN |
|---|---|---|---|---|
| Dashboard | Sistem & bisnis | Bisnis | Operasional terbatas | Data pribadi/tugas |
| Transaksi & pembayaran | Semua | Semua | Buat/proses sesuai alur | Tidak |
| Customer/kucing | Semua | Semua | Tambah/pilih sesuai alur | Hanya data yang diperlukan untuk tugas |
| Master harga/HPP/tarif | Semua | Kelola | Tidak | Tidak |
| Refund | Semua/override terlindungi | Setujui | Ajukan; tidak menyetujui sendiri | Tidak |
| Pengeluaran/alokasi | Semua | Kelola/periksa | Ajukan sesuai alokasi | Tidak, kecuali penugasan eksplisit kelak |
| Laporan keuangan | Semua | Semua bisnis | Tidak | Tidak |
| Akun pengguna | Kelola semua peran melalui jalur khusus | Kasir/Karyawan | Tidak | Tidak |
| Backup/restore | Semua | Sesuai izin Admin | Tidak | Tidak |
| Audit trail | Baca seluruh; kelola kebijakan sistem | Baca sesuai bisnis; tidak menghapus | Tidak | Tidak |
| Data pribadi & tugas | Semua sesuai kebutuhan | Kelola operasional | Tidak seluruhnya | Milik sendiri/tugas sendiri |

Hak Creator bukan hak yang otomatis diwariskan kepada Admin. Akses override Creator harus tetap melalui autentikasi dan audit.

## 3. Kontrol wajib

### Creator bootstrap
- Kredensial debug dibaca dari `creator.local.properties` di root repository (file lokal yang di-ignore Git) atau environment `LUCKYPET_CREATOR_USERNAME` dan `LUCKYPET_CREATOR_PASSWORD`; environment mengambil prioritas.
- Repository hanya menyimpan `creator.local.properties.example` dengan nilai kosong. Jangan menambahkan kredensial ke contoh, dokumentasi, workflow, atau commit.
- Bila kredensial tidak tersedia, debug build tidak membuat akun Creator dan aplikasi menggunakan alur pembuatan Admin pertama. Bila hanya salah satu nilai tersedia, bootstrap ditolak sebagai konfigurasi tidak lengkap.
- Nilai yang dipakai pada debug build tetap tertanam di BuildConfig/APK debug dan dapat diekstrak dari APK. Karena itu gunakan hanya untuk pengujian lokal, jangan bagikan APK debug berisi Creator, dan jangan gunakan sebagai kredensial produksi.
- Dilarang menyediakan opsi pembuatan Creator dari menu Admin, menu staf, atau endpoint/use case umum.
- Hanya jalur bootstrap khusus yang terlindungi dan dibatasi untuk provisioning Creator.
- Kredensial tidak boleh ditanam sebagai teks biasa dalam source/repository atau log.
- Pengelolaan staf biasa tidak dapat menonaktifkan atau menghapus Creator.

### Audit trail
- Catat setidaknya perubahan harga/master, HPP/tarif, refund, pengeluaran/alokasi dana, perubahan akun/peran/status, serta tindakan restore.
- Event menyimpan aktor, peran, waktu, jenis tindakan, objek/ID, alasan, hasil, dan nilai sebelum/sesudah bila relevan.
- Audit bersifat append-only dari sisi aplikasi. Admin tidak dapat menghapus atau mengedit kejadian historis melalui UI atau use case bisnis.
- Koreksi dilakukan dengan event koreksi/reversal baru yang merujuk event asal.
- Jangan merekam password, token, atau rahasia autentikasi.

### Refund segregation of duties
- Simpan identitas pemohon, pelaksana, approver, alasan, nominal, waktu, metode, dan referensi pembayaran asal.
- Tolak persetujuan bila approver sama dengan pemohon atau pelaksana Kasir yang mengajukan/memproses permintaan.
- Persetujuan memerlukan Admin/otoritas berbeda dan autentikasi ulang.

### Pembatasan data Karyawan
- Query data pribadi harus dibatasi dengan ID akun yang sedang login.
- Daftar tugas hanya memuat penugasan yang terkait dengan karyawan tersebut.
- Tolak akses ke daftar customer global, transaksi, pembayaran, pendapatan, saldo, dan laporan keuangan kecuali ada kebutuhan tugas yang secara eksplisit diotorisasi dan dibatasi datanya.

### Lifecycle akun
- Nonaktifkan akun dengan status, jangan hard-delete akun yang memiliki histori.
- Akun nonaktif tidak dapat login atau melakukan operasi baru.
- Referensi akun pada transaksi, pembayaran, tugas, dan audit historis harus tetap valid dan dapat ditampilkan.
- Perubahan status/peran dicatat dalam audit trail.

### Enforcement dan re-authentication
- Periksa izin di UI untuk pengalaman pengguna, tetapi wajib ulangi pemeriksaan pada use case/domain dan repository/data layer.
- Default deny: izin yang tidak didefinisikan dianggap ditolak.
- Restore, perubahan password, dan persetujuan refund meminta verifikasi kredensial terkini sebelum tindakan dijalankan.
- Sesi kedaluwarsa, akun nonaktif, peran tidak valid, atau verifikasi gagal harus menggagalkan operasi.

## 4. Kriteria pengujian keamanan

1. Admin tidak dapat membuat Creator melalui UI, use case, atau repository staf biasa.
2. Creator tidak dapat dinonaktifkan melalui pengelolaan staf biasa.
3. Admin tidak dapat menghapus/mengubah audit event lama; koreksi hanya menambah event baru.
4. Perubahan harga, HPP/tarif, refund, pengeluaran/alokasi, dan perubahan akun selalu menghasilkan audit event.
5. Kasir tidak dapat menyetujui refund yang diajukan atau diprosesnya sendiri; permintaan dengan approver berbeda dapat diproses setelah autentikasi ulang.
6. Karyawan tidak dapat membaca data karyawan lain, daftar transaksi global, pembayaran, atau laporan keuangan melalui UI maupun akses langsung use case/repository.
7. Akun nonaktif gagal login, tetapi histori transaksi, pembayaran, penugasan, dan audit tetap tersimpan serta dapat direferensikan.
8. Restore dan perubahan password gagal tanpa autentikasi ulang yang valid.
9. Uji semua izin dalam keadaan login, logout, sesi kedaluwarsa, akun nonaktif, dan peran tidak dikenal.

## 5. Catatan implementasi

Dokumen ini menetapkan kebijakan, bukan bukti bahwa seluruh kontrol sudah selesai diimplementasikan. Status implementasi dan hasil uji harus dilaporkan terpisah. Jangan menandai kontrol sebagai lulus sebelum ada pengujian yang membuktikannya.


## Pengamanan data offline pada fondasi Android — 2026-12-17

- AndroidManifest.xml menetapkan android:allowBackup="false" agar database lokal POS tidak masuk mekanisme backup/transfer Android otomatis yang dapat memindahkan data bisnis keluar dari kontrol aplikasi.
- Aplikasi tidak meminta izin INTERNET; operasi utama tetap lokal dan tidak menyediakan koneksi server/cloud.
- Backup dan restore data bisnis harus dilakukan melalui fitur eksplisit Tahap 11, dengan pilihan tujuan, validasi, audit, dan konfirmasi Admin. Jangan mengaktifkan Android Auto Backup sebagai pengganti backup POS.
- Ini penguatan konfigurasi manifest, bukan bukti uji runtime offline atau backup/restore. Validasi CI dan acceptance perangkat tetap wajib.


## Enforcement master katalog — 2026-12-17

- Setiap mutasi katalog (tambah, edit, aktif/nonaktif) harus membawa objek sesi yang persis diterbitkan oleh login sukses pada `AuthRepository` aktif; objek hasil `copy()`/rekonstruksi ditolak. Logout dan percobaan login baru menginvalidasi sesi sebelumnya.
- Setelah validasi identitas sesi di repository, DAO tetap memverifikasi ulang user ID, status aktif, dan role tersimpan (`ADMIN`/`CREATOR`) di dalam transaksi yang sama dengan mutasi katalog dan audit. Pemeriksaan UI saja tidak cukup.
- Kasir, Karyawan, sesi yang role-nya tidak cocok, akun nonaktif, dan ID akun yang tidak ditemukan ditolak di repository, bukan hanya disembunyikan dari UI.
- Penolakan akses menghasilkan event `SERVICE_CATALOG_ACCESS_DENIED`; mutasi berhasil menghasilkan event `SERVICE_CATALOG_CREATED`, `SERVICE_CATALOG_UPDATED`, `SERVICE_CATALOG_ACTIVATED`, atau `SERVICE_CATALOG_DEACTIVATED` dengan actor ID dan item ID/kode.
- Uji repository mencakup Admin yang diizinkan, Creator yang diizinkan untuk tambah/edit/aktif/nonaktif, Kasir dan Karyawan yang ditolak, akun Admin nonaktif, sesi dengan role tidak cocok, serta audit penolakan. Operasi mutasi katalog dan event sukses tetap satu transaksi Room.
- Kontrol ini hanya membuktikan jalur repository katalog; bukan bukti keamanan seluruh aplikasi atau uji perangkat.


## Konsistensi transaksi dari katalog — 2026-12-17

- `createBillFromCatalog()` menjalankan pembacaan item aktif, resolusi harga/nama, validasi customer/kucing, pembuatan snapshot, serta penyimpanan header, rincian, dan pembayaran dalam satu `PosDatabase.withTransaction`.
- Penulisan katalog dari koneksi Room lain tidak dapat menyela di antara pembacaan master dan commit bill. Harga dan nama yang tersimpan menjadi snapshot transaksi.
- Tes repository mencakup transaksi dari katalog, item nonaktif, snapshot harga, serta integrasi validasi customer/kucing. Kelulusan penuh tetap bergantung pada JVM suite di CI.


## Admin password reset UI — implementation note (2026-12-18; CI pending)
- Staff-management UI now exposes password change/reset for permitted target accounts and requires the managing actor's current password for re-authentication.
- Password validation and role constraints remain in AuthRepository; Admin cannot reset Creator, and all successful changes create append-only PASSWORD_CHANGED audit entries with actor/subject IDs.
- Added Room test verifies wrong actor password is rejected, successful Admin→Cashier reset works, new cashier credential logs in, and audit identifies actor and target.
- CI #50234014110 on SHA `a83dc62a76066d5728c279d7cbb9634ef24fd30b` pending; no APK/device acceptance claim.
