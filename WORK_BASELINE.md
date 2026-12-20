# WORK BASELINE — LUCKYPET POS

Dokumen ini adalah patokan wajib sebelum setiap sesi pengerjaan LuckyPet POS. Baca dokumen ini, `RULES.md`, dan bagian terkait di `ROADMAP.md` sebelum mengubah kode. Setelah pekerjaan nyata selesai, perbarui dokumen ini dengan commit terbaru, file yang berubah, keputusan, temuan, dan pekerjaan tersisa.

## Identitas dan posisi repository
- Repository: `denzumaru9/POS-LUCKYBATHGROOMING`
- Branch kerja: `feature/android-ui-foundation`
- HEAD implementasi terakhir saat baseline diperbarui: `cc1a15772ada754ee45e94549c0a2debcb136a8e`
- Commit dokumentasi roadmap terakhir: `974d0d298eb3ddbe563d4958c73b4cde6cafdc05`
- Jangan menganggap branch/HEAD tetap sama; selalu baca branch ref sebelum menulis.
- Jangan merge, force-push, deploy, atau mengubah konfigurasi security kritis tanpa persetujuan eksplisit.

## Instruksi pemilik yang sedang berlaku
- Prioritas: selesaikan struktur dan implementasi kode seluruh 12 tahap roadmap sebelum pengujian.
- Lewati seluruh test, unit/integration/UI/acceptance/device test, benchmark, emulator, CI validation/test workflow, dan build APK sampai pemilik secara eksplisit mengizinkan pengujian.
- Pemeriksaan source secara statis dan perubahan kode diperbolehkan.
- Jangan mengirim laporan kemajuan sementara. Laporan operasional hanya setelah pengujian diizinkan dan APK terbukti siap.
- Setelah seluruh struktur dan kode selesai, berhenti dan tunggu instruksi pengujian.
- Jangan mengklaim pekerjaan berjalan di latar belakang ketika percakapan tidak aktif.
- Setiap perintah `p/P`: baca patokan ini dahulu, lanjutkan dari HEAD terbaru, lakukan perubahan kode nyata, jangan mengulang pekerjaan yang sudah selesai, dan jangan berhenti hanya karena satu modul selesai.

## Roadmap 12 tahap
0. Inisialisasi dan spesifikasi.
1. Analisis proses bisnis dan aturan.
2. Fondasi Android.
3. Database lokal dan keamanan.
4. Master data.
5. Item Grooming.
6. Item Penitipan.
7. Keuangan dan kas.
8. Kalender dan okupansi.
9. Pengupahan dan kasbon karyawan.
10. Dashboard dan laporan.
11. Backup, restore, ketahanan offline.
12. Pengujian penerimaan dan rilis APK (tetap ditunda).
Status tahap harus mengacu ke `ROADMAP.md` dan `roadmap.txt`; jangan menyatakan acceptance lulus tanpa pengujian yang diizinkan.

## Catatan pekerjaan yang sudah masuk ke branch
Periksa ulang source pada HEAD terkini sebelum melanjutkan; daftar berikut catatan perubahan, bukan pengganti pemeriksaan kode.

### Dashboard
- `TransactionDao.kt`: query ringkasan transaksi harian dan model `DashboardDailySummary` untuk jumlah transaksi, omzet, grooming, dan penitipan.
- `MainActivity.kt`: dashboard mengambil ringkasan Room harian; angka finansial disembunyikan dari role KARYAWAN.

### Pengupahan dan kasbon
- `PayrollManagementScreen.kt`: layar admin untuk data karyawan, upah harian, komponen ledger, pembayaran upah, kasbon, cicilan, dan histori.
- `MainActivity.kt`: rute/menu admin menuju modul pengupahan.
- `PayrollDao.kt`: operasi transaksional dengan pemeriksaan Admin aktif, karyawan aktif, validasi nominal, audit; pencatatan upah harian dibatasi sekali per karyawan per hari lokal.
- `PayrollRepository.kt`: validasi sesi Admin/Creator, upah harian, komponen upah, pembayaran, kasbon, dan cicilan.
- Potongan kasbon melalui upah membuat catatan pembayaran upah `POTONGAN_KASBON` agar saldo upah ikut berkurang.
- Perubahan terbaru pada `PayrollManagementScreen.kt` (commit `d25c074e0e7e8972c2cd042f591773c9c4e2a7d5`): pilihan kasbon memakai dropdown dari data kasbon karyawan, menampilkan sisa saldo per kasbon, menyembunyikan kasbon lunas dari pilihan, dan menampilkan sisa saldo pada histori. Input ID kasbon manual dihapus.

### Reservasi penitipan dan kalender (implementasi baru)
- `BoardingReservationEntity.kt`: data reservasi masa depan dengan relasi customer, kucing, kamar, akun pembuat, tanggal mulai/selesai, status, tarif snapshot, dan relasi stay.
- `BoardingReservationDao.kt`: query konflik tanggal per kucing, kapasitas kamar berdasarkan reservasi + stay aktif, operasi create/cancel/check-in dalam transaksi Room, serta audit penolakan/perubahan.
- `BoardingReservationRepository.kt`: otorisasi sesi Admin/Creator/Kasir, validasi customer-kucing, rentang tanggal, tarif VIP/Normal, pembatalan Admin/Creator, dan konversi reservasi menjadi stay memakai tarif snapshot awal. Penolakan pembuatan reservasi dicatat dalam transaksi DAO tersendiri agar audit denial tidak ikut rollback.
- `BoardingReservationScreen.kt`: UI lokal untuk membuat, melihat, membatalkan, dan check-in dari reservasi.
- `CalendarOccupancyDao.kt` dan `BoardingCalendarScreen.kt`: reservasi aktif ditampilkan pada kalender bulanan bersama stay.
- `PosDatabase.kt`: schema Room dinaikkan dari versi 17 ke 18 melalui `MIGRATION_17_18`; tidak ada destructive migration.
- `PosAppContainer.kt` dan `MainActivity.kt`: repository dan navigasi reservasi dihubungkan ke aplikasi.
- `CustomerCatDao.kt` / `CustomerCatRepository.kt`: query lokal seluruh nama kucing untuk histori reservasi.
- `ROADMAP.md` dan `roadmap.txt` diperbarui agar status Tahap 6 dan 8 mencerminkan implementasi parsial ini.
- Sisa Tahap 6/8: reschedule/perubahan tanggal reservasi, DP reservasi bila diperlukan oleh alur bisnis, sinkronisasi seluruh perubahan jadwal, dan acceptance (tetap ditunda).

### Hasil operasional terukur (implementasi baru)
- `FinanceReportDao.kt`: `ProfitLossSummary` dan query Room untuk pendapatan per kategori dari item bill, HPP Grooming/Penitipan berdasarkan snapshot numerik transaksi, jumlah transaksi, dan beban operasional terposting pada rentang periode.
- `FinanceReportScreen.kt`: menampilkan pendapatan Grooming/Penitipan/item lain, total pendapatan, HPP snapshot, beban terposting, serta hasil operasional terukur; ekspor CSV juga menyertakan rincian ini.
- Batasan ditampilkan langsung di UI: belum merupakan laba-rugi final karena HPP persediaan, biaya yang belum dicatat, pajak, penyusutan, dan alokasi payroll per karyawan belum tercakup. Jangan menghapus peringatan ini sebelum komponen-komponen tersebut diintegrasikan.
- Pendapatan memakai waktu bill dibuat; beban memakai waktu pengeluaran dicatat. Laporan kas tetap dibedakan dari laporan hasil operasional.

### Laporan keuangan
- `FinanceReportDao.kt`: query pembayaran diterima per metode, ringkasan tagihan/piutang berdasarkan tanggal transaksi dibuat, dan entri kas per jenis/status.
- `FinanceReportScreen.kt`: laporan harian/bulanan/tahunan, penerimaan, pengeluaran terposting/pending, modal masuk/keluar, perubahan kas bersih, serta ekspor CSV melalui Storage Access Framework.
- Laporan menyatakan secara eksplisit bahwa perubahan kas bersih bukan saldo kas akhir dan bukan laporan laba-rugi.

### Navigasi dan status modul
- `MainActivity.kt`: rute/menu admin menuju laporan kas.
- `PendingStagesScreen.kt`: status payroll dan laporan parsial; periksa pemetaan nomor tahap terhadap `ROADMAP.md` sebelum memperbarui.

### Aturan kerja
- `RULES.md` bagian 13 menetapkan mode implementasi terlebih dahulu tanpa tes/build/CI sampai izin pemilik.
- Branch kerja saat ini adalah `feature/android-ui-foundation`; PR terbuka yang pernah dicatat (#4 dan #8) jangan digabung tanpa audit ulang dan persetujuan.

## Pekerjaan tersisa / audit wajib berikutnya
1. Audit konsistensi nomor tahap dan status pada `ROADMAP.md`, `roadmap.txt`, `PendingStagesScreen.kt`; jangan mengubah status menjadi selesai tanpa implementasi domain penuh.
2. Payroll: sambungkan sumber HPP Grooming/Penitipan dan ongkos pickup ke ledger berdasarkan aturan transaksi yang telah disetujui; implementasikan defisit upah harian carry-forward sesuai `SYSTEM_FLOW.md`; absensi dan kebijakan hari kerja perlu mengikuti spesifikasi yang sudah ada, jangan mengarang aturan.
3. Payroll: tinjau konsistensi potongan kasbon, saldo upah kotor/bersih, pembayaran parsial, serta histori lintas periode. Jangan sampai ada pembayaran negatif atau pengurangan ganda.
4. Laporan: hasil operasional terukur sudah ditambahkan dari pendapatan kategori, HPP snapshot Grooming/Penitipan, dan beban terposting; lanjutkan HPP persediaan, pajak, penyusutan, alokasi payroll, dan rekonsiliasi sebelum menyebutnya laba-rugi final.
5. Reservasi penitipan: implementasi dasar sudah masuk (reservasi, konflik tanggal, kapasitas, snapshot tarif, cancel, check-in, kalender); lanjutkan reschedule, DP reservasi bila dibutuhkan, dan audit integrasi jadwal.
6. Master data/profil usaha: selesaikan pengaturan profil usaha, layanan, tarif, kapasitas, metode pembayaran, dan template nota berdasarkan aturan pemilik.
7. Printer: lengkapi alur nota dan dukungan printer 58/80 mm/Bluetooth bila termasuk scope roadmap.
8. Backup/restore offline: audit `BackupJobDao.kt`, `BackupJobEntity.kt`, repository/worker, URI permission, validasi file, schema/migrasi, relasi, backup sebelum restore, rollback aman, dan audit. Saat ini keberadaan tabel/job saja bukan fitur backup/restore lengkap.
9. Integrasi lintas modul: audit otorisasi Admin/Kasir/Karyawan, audit trail, snapshot harga/transaksi, pembayaran DP/multi-metode, offline persistence, dan navigasi.
10. Pertahankan isu UI acceptance historis: logo/branding, splash screen, launcher icon; jangan klaim lolos perangkat.
11. Setelah seluruh kode selesai, tunggu instruksi eksplisit untuk tes dan build APK.

## Aturan bisnis yang tidak boleh dilanggar
- Offline-first, penyimpanan Room lokal; jangan menambah ketergantungan cloud berbayar.
- Admin mengatur upah harian tetap; saldo kekurangan upah dibawa ke periode berikutnya.
- Kasbon tanpa batas nominal konfigurasi; wajib persetujuan Admin, cicilan/pelunasan, saldo dan audit.
- Rumus payroll mengikuti `RULES.md` dan `SYSTEM_FLOW.md`; potongan kasbon tidak boleh melebihi upah tersedia atau saldo kasbon, pembayaran tidak boleh negatif.
- Ongkos pickup default Rp15.000 per kejadian pickup per bill/lokasi, bukan per jumlah kucing; hanya petugas pickup aktual yang mendapat bagian dan dibagi rata di antara peserta; Admin dapat mengubah tarif; nilai transaksi harus snapshot.
- Jangan membuat formula alokasi upah otomatis baru tanpa dasar aturan pemilik.
- Nama produk sama dengan harga beli berbeda tetap merupakan ID stok/biaya berbeda; jangan menggabungkan otomatis.
- Akses berbasis role dan audit harus dijaga.

## Cara memulai sesi berikutnya
1. Baca file ini, `RULES.md`, `ROADMAP.md`, `SYSTEM_FLOW.md`, lalu `roadmap.txt`.
2. Baca branch ref dan commit terbaru.
3. Cocokkan perubahan terbaru dengan daftar pekerjaan dan file aktual; baca file terkait sebelum edit.
4. Pilih pekerjaan implementasi berikutnya yang paling kritis dan tidak memerlukan keputusan pemilik.
5. Lakukan perubahan kode secara bertahap dan catat commit/file/keputusan baru di dokumen ini.
6. Jangan jalankan tes, CI, atau build APK sampai pemilik mengizinkan.
