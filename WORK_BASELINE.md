# WORK BASELINE — LUCKYPET POS

Dokumen ini adalah patokan wajib sebelum setiap sesi pengerjaan LuckyPet POS. Baca dokumen ini, `RULES.md`, dan bagian terkait di `ROADMAP.md` sebelum mengubah kode. Setelah pekerjaan nyata selesai, perbarui dokumen ini dengan commit terbaru, file yang berubah, keputusan, temuan, dan pekerjaan tersisa.

## Identitas dan posisi repository
- Repository: `denzumaru9/POS-LUCKYBATHGROOMING`
- Branch kerja/PR konsolidasi aktif: `security/auth-audit-current-base` (PR #9 menuju `main`).
- HEAD/checkpoint historis sebelum konsolidasi: `91ba6ed7e6989b37e5f62137500b957098c3a62e`; lihat bagian catatan terbaru untuk HEAD aktual.
- Commit dokumentasi roadmap historis: `91ba6ed7e6989b37e5f62137500b957098c3a62e`; lihat catatan konsolidasi terbaru.
- Jangan menganggap branch/HEAD tetap sama; selalu baca branch ref sebelum menulis.
- Pemilik memberi izin merge pada 2026-12-26; merge hanya setelah PR siap, sinkronisasi/conflict resolution selesai, dan tidak ada blocker yang diketahui. Force-push, deploy, serta perubahan security kritis tetap memerlukan persetujuan terpisah.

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

### Reservasi: reschedule Admin/Creator (implementasi baru)
- `BoardingReservationDao.kt`: `rescheduleAuthorized` memvalidasi aktor aktif Admin/Creator, reservasi BOOKED, konflik kucing, stay aktif, dan kapasitas kamar pada rentang baru; audit denial/sukses ditulis atomik.
- `BoardingReservationRepository.kt` menegakkan tanggal baru valid dan tidak di masa lalu; tarif snapshot awal tidak berubah.
- `BoardingReservationScreen.kt` menampilkan input tanggal baru dan aksi simpan khusus Admin/Creator.
- DP khusus reservasi belum tersedia; jangan menghitung otomatis kelebihan/kekurangan pembayaran atau refund untuk alur reservasi yang belum memiliki pembayaran.

### Backup workbook otomatis (Tahap 11 — implementasi parsial)
- File baru `data/backup/BackupWorkbookWriter.kt` membentuk XLSX (Open XML/ZIP) lokal dari snapshot konsisten Room. Menulis file sementara di cache, baru menyalin ke URI dokumen SAF yang dipilih.
- Workbook memiliki sheet customer, cats, transaksi, transaction lines, payments, finance entries, audit, service catalog, HPP/tarif/kamar, stay/reservasi, employee, advance/repayment, wage ledger, dan wage payouts. `staff_users` sengaja tidak diekspor agar salt/hash password tidak tersebar.
- File baru `data/backup/BackupWorkbookRepository.kt` mengelola URI SAF, antrean `backup_jobs`, status WAITING_DESTINATION/PENDING/RETRY/COMPLETED, retry, mutex ekspor, dan validasi sesi Admin/Creator untuk pengaturan tujuan/ekspor manual.
- File baru `data/backup/BackupExportWorker.kt` + dependency WorkManager menjalankan retry persisten saat aplikasi tidak berada di foreground.
- File baru `BackupManagementScreen.kt` terhubung di `MainActivity.kt`; hanya menu Admin/Creator yang menampilkan kontrol pemilihan workbook, ekspor manual, status dan retry.
- Hook backup pasca-mutasi ditambahkan ke `TransactionRepository.kt` (bill, pembayaran, append item), `CustomerCatRepository.kt` (customer/kucing), `FinanceEntryRepository.kt` (buku kas/approval), `PayrollRepository.kt`, `BoardingStayRepository.kt`, dan `BoardingReservationRepository.kt`. `PosAppContainer.kt` memasang callback. Jika tidak ada tujuan, job disimpan WAITING_DESTINATION; memilih tujuan memicu retry.
- `BackupJobDao.kt` menyediakan job pending/recent. `app/build.gradle.kts` menambahkan WorkManager 2.10.1.
- Restore sudah diimplementasikan melalui `BackupWorkbookReader.kt` + `BackupWorkbookRestorer.kt`: validasi format v1/schema database melalui konstanta `POS_DATABASE_VERSION`/kolom identik, batas ukuran arsip dan rasio ekspansi, parse XML dengan DTD nonaktif, mapping user ID ke akun lokal berdasarkan username, autentikasi ulang kata sandi Admin/Creator, backup kondisi saat ini ke URI terpisah, restore atomik dalam Room transaction, foreign-key check, dan rollback otomatis saat gagal.
- Restore tidak mengimpor `staff_users`/hash/salt. Akun lokal dipertahankan; referensi aktor yang wajib harus cocok dengan username lokal. Audit append-only tidak dihapus; event backup digabung dengan deduplikasi berdasarkan event type/details/timestamp/actor/subject, lalu event `BACKUP_RESTORED` dicatat.
- UI restore mewajibkan file sumber dan file pre-restore terpisah serta kata sandi ulang. Setelah restore berhasil, pilihan customer/kucing aktif di UI direset.
- Risiko belum terverifikasi: workbook dibuka oleh Excel/Sheets, restore data nyata dan foreign-key integrity, provider SAF, worker retry saat proses dihentikan, restore lintas perangkat dengan akun yang berbeda, izin SAF setelah restart/reinstall, dan performa workbook saat data membesar. Tahap 11 belum acceptance sampai pengujian diizinkan.

### Persediaan product lot dan POS stock integration (implementasi baru, schema v19)
- File baru `InventoryProductEntity.kt` dan `InventoryMovementEntity.kt`: satu product ID memiliki modal tetap, harga jual, stok sendiri; movement ledger menyimpan purchase-in/sale-out, snapshot modal, sumber dana, referensi transaksi, aktor dan waktu.
- File baru `InventoryDao.kt`: otorisasi Admin/Creator untuk membuat lot, menerima stok, edit harga jual, aktivasi; validasi sumber transaksi, saldo penerimaan belum dialokasikan, stok tidak negatif, serta audit mutasi. Product lot dengan nama+satuan+modal sama tidak boleh dibuat duplikat; gunakan ID yang sama untuk restock. Modal berbeda membuat ID baru.
- File baru `InventoryRepository.kt` + `InventoryManagementScreen.kt`: UI master product lot, penerimaan stok dari kas/rekening atau hasil transaksi, pengeluaran ke finance ledger, perubahan harga jual/status, dan histori. Finance entry kategori `PEMBELIAN_PERSEDIAAN` dikecualikan dari beban operasional; sumber hasil transaksi ditautkan ke transactionId dan dibatasi sebesar penerimaan yang belum dialokasikan.
- `TransactionLineEntity.kt` menyimpan `inventoryProductId` dan `inventoryUnitCostSnapshotRupiah`. `TransactionRepository.kt` + `MainActivity.kt` mendukung bill campuran katalog dan barang stok; pengurangan stok dan penyimpanan bill berada dalam transaksi Room yang sama. Kasir hanya menerima DTO opsi jual tanpa harga modal; harga modal hanya terlihat pada layar Admin/Creator.
- `FinanceReportDao.kt` + `FinanceReportScreen.kt` menampilkan modal barang terjual berdasarkan product ID secara terpisah dari hasil operasional terukur; belum diakui sebagai HPP final sampai kebijakan akuntansi disahkan.
- `PosDatabase.kt`: schema v19 dan `MIGRATION_18_19` menambahkan inventory_products, inventory_movements, dan kolom snapshot inventory pada transaction_lines. `PosAppContainer.kt` menghubungkan repositori.
- Backup/restore XLSX diperbarui agar menyertakan InventoryProducts dan InventoryMovements, validasi skema v19, serta urutan pemulihan foreign-key.
- `TransactionDao.kt` + `TransactionRepository.kt` + `InventoryDao.kt` + `MainActivity.kt`: Admin/Creator dapat membatalkan bill UNPAID tanpa pembayaran dengan alasan wajib. Status CANCELLED, audit, dan reversal semua product ID tersimpan atomik; product lot inactive pun dapat menerima reversal. Bill PARTIAL/PAID tetap terkunci karena refund memerlukan alur persetujuan dan pencatatan uang keluar tersendiri.
- Gap: refund bill PARTIAL/PAID dan kebijakan stok untuk barang yang benar-benar dikembalikan belum tersedia. Stock adjustment/write-off/retur pembelian juga belum tersedia. Jangan membatalkan/menghapus bill barang langsung melalui database.
- Belum ada tes/build/CI untuk modul ini; pengujian tetap ditunda sesuai instruksi.

### Hasil operasional terukur (implementasi baru)
- `FinanceReportDao.kt`: `ProfitLossSummary` dan query Room untuk pendapatan per kategori dari item bill, HPP Grooming/Penitipan berdasarkan snapshot numerik transaksi, jumlah transaksi, dan beban operasional terposting pada rentang periode.
- `FinanceReportScreen.kt`: menampilkan pendapatan Grooming/Penitipan/item lain, total pendapatan, HPP snapshot, beban terposting, serta hasil operasional terukur; ekspor CSV juga menyertakan rincian ini.
- Batasan ditampilkan langsung di UI: belum merupakan laba-rugi final karena HPP persediaan, biaya yang belum dicatat, pajak, penyusutan, dan alokasi payroll per karyawan belum tercakup. Jangan menghapus peringatan ini sebelum komponen-komponen tersebut diintegrasikan.
- Pendapatan memakai waktu bill dibuat; beban memakai waktu pengeluaran dicatat. Laporan kas tetap dibedakan dari laporan hasil operasional.

### Penyesuaian stok manual (implementasi baru)
- `InventoryDao.kt`: `adjustStockAuthorized` hanya menerima Admin/Creator aktif, menolak delta nol/overflow, memastikan stok akhir tidak negatif, memperbarui kuantitas secara atomik, mencatat `ADJUSTMENT_IN`/`ADJUSTMENT_OUT` dengan snapshot modal, alasan, actor, waktu, dan audit.
- `InventoryRepository.kt`: `adjustStock` menjaga sesi aktif dan menjadwalkan backup setelah mutasi.
- `InventoryManagementScreen.kt`: Admin/Creator dapat memilih product lot, menambah/mengurangi jumlah, dan wajib memberi alasan; histori mutasi menampilkan label Indonesia.
- Mutasi manual tidak membuat arus kas atau beban otomatis karena koreksi stok opname belum tentu pembelian/biaya. Write-off rusak/hilang dengan klasifikasi beban dan retur supplier/customer dengan pembalikan HPP masih belum tersedia.
- Tidak ada schema migration baru; menggunakan tabel `inventory_movements` yang sudah ada.

### Profil usaha, faktur, dan printer (implementasi baru)
- `BusinessProfileScreen.kt`, `BusinessProfileRepository.kt`, `BusinessProfileDao.kt`, `BusinessProfileEntity.kt`: profil usaha lokal untuk nama, alamat, telepon, email, dan rekening; akses Admin/Creator; perubahan diaudit dan data ikut backup/restore.
- Nilai awal fresh install mengikuti referensi `nota vanilla.pdf`: Lucky Cat Care; Jl. Situdarma No. 2, Kel. Cijagra, Kec. Lengkong; 083820592907; Luckybathgrooming@gmail.com. Migration seed juga disesuaikan. Admin dapat mengubah detail dan rekening.
- `InvoicePdfExport.kt`: PDF faktur memakai identitas profil, header bergaya Lucky Cat Care, customer/kucing, nomor/tanggal, tabel No/Kode/Nama/Satuan/Qty/Harga/Jumlah, subtotal, total, riwayat pembayaran, dan sisa tagihan; PDF dapat disimpan atau dikirim ke dialog cetak Android.
- `TransactionLineEntity.kt`: snapshot `itemCodeSnapshot` dan `unitSnapshot` ditambahkan. `TransactionRepository.kt` mengambil kode/satuan dari katalog atau product lot dan memberi satuan dasar untuk grooming/penitipan/item lain. Snapshot tidak bergantung pada perubahan katalog setelah transaksi.
- `PosDatabase.kt`: schema v21 dengan `MIGRATION_20_21` menambah kedua kolom snapshot secara non-destructive.
- `data/printer/InvoicePrinter.kt`: interface printer dan `AndroidPrintFrameworkPrinter` sebagai adapter Android Print Framework; layar invoice menerima dependency melalui kontrak.
- Batasan tersisa: header logo PDF adalah ilustrasi vektor sederhana, belum artwork final yang dapat diunggah/dikelola; belum ada pratinjau khusus, field biaya antar-jemput terpisah di header transaksi, pilihan lebar thermal 58/80 mm, jumlah salinan, auto/manual print, atau ESC/POS Bluetooth/USB. Android Print Framework A4 tidak membuktikan printer thermal kompatibel.
- `ROADMAP.md`, `roadmap.txt`, dan `BUSINESS_RULES_PENDING.md` diperbarui untuk mencatat implementasi dan batasannya.

### Refund dan pembatalan bill PARTIAL/PAID (implementasi baru, schema v22)
- `TransactionRefundEntity.kt`: catatan refund terpisah dari pembayaran awal, tertaut ke bill, nominal, metode, referensi, alasan, approver Admin/Creator, dan waktu refund.
- `TransactionDao.kt`: refund sebagian/penuh dibatasi oleh pembayaran bersih yang masih diterima; status bill dihitung ulang berdasarkan pembayaran setelah refund. Pembatalan bill PARTIAL/PAID mengembalikan seluruh pembayaran bersih, menandai bill CANCELLED, dan menulis audit.
- `TransactionRepository.kt`: `refundPayment`, `cancelBillWithFullRefund`, `getRefunds`, dan `getNetPaidAmount`. Pembatalan + refund + pemulihan product lot stok dilakukan dalam transaksi Room yang sama; kegagalan pemulihan stok me-rollback operasi.
- `MainActivity.kt`: Admin/Creator dapat menyetujui refund sebagian/penuh atau membatalkan bill dengan refund penuh; alasan wajib, metode/referensi, riwayat refund, dan pembayaran bersih ditampilkan. Kasir belum memiliki antrean permintaan refund; akses Kasir ditutup sampai pemohon/approver berbeda tersedia.
- `InvoicePdfExport.kt`: invoice menyertakan pembayaran masuk, refund, pembayaran bersih, dan sisa tagihan.
- `FinanceReportDao.kt` / `FinanceReportScreen.kt`: refund dicatat sebagai arus kas keluar; outstanding dihitung setelah refund; laporan operasional mengurangi refund pada tanggal persetujuan dan mengecualikan bill CANCELLED.
- `TransactionDao.kt` dashboard: omzet bersih harian menampilkan gross omzet dikurangi refund aktif, serta refund harian terpisah.
- `InventoryDao.kt`: hasil transaksi yang dapat dialokasikan untuk pembelian stok dihitung setelah refund; bill CANCELLED dikecualikan.
- `BackupWorkbookWriter.kt`, `BackupWorkbookReader.kt`, `BackupWorkbookRestorer.kt`: sheet Refunds ikut backup/restore; reader/restorer menerima workbook schema v21 tanpa sheet Refunds dengan sheet kosong sintetis untuk kompatibilitas.
- `PosDatabase.kt`: schema v22 dan `MIGRATION_21_22` membuat tabel refund serta indeks tanpa destructive migration.
- Batasan bisnis tersisa: Kasir belum dapat mengajukan permintaan refund/cancel untuk persetujuan Admin; belum ada pemisahan requestor/approver dalam UI. Jangan buka hak Kasir sampai alur tersebut tersedia. Kebijakan barang retur fisik/stock adjustment/write-off masih perlu modul terpisah.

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
5. Reservasi penitipan: implementasi dasar dan reschedule Admin/Creator sudah masuk (konflik tanggal, kapasitas, snapshot tarif, cancel, check-in, kalender); DP khusus reservasi dan audit integrasi masih tersisa.
6. Persediaan: product lot dengan modal tetap per ID, penerimaan dana, pengurangan stok atomik pada bill, snapshot modal, backup, reversal stok pada pembatalan/refund, dan penyesuaian stok manual Admin/Creator sudah masuk. Write-off terklasifikasi sebagai beban serta retur supplier/customer dengan pembalikan HPP masih tersisa.
7. Master data/profil usaha: profil usaha dan PDF faktur sudah terhubung; lengkapi konfigurasi layanan/tarif/kapasitas/metode pembayaran serta artwork logo final dan field biaya antar-jemput.
8. Printer: abstraksi Android Print Framework A4 sudah masuk; lengkapi preferensi printer, 58/80 mm, salinan, auto/manual, dan ESC/POS Bluetooth/USB.
9. Backup/restore offline: ekspor XLSX otomatis dan restore tervalidasi sudah diimplementasikan, termasuk refund, profil usaha, product lot, dan inventory movement; reader mendukung backup schema v21/v22. Tunggu otorisasi pengujian SAF, WorkManager, lintas perangkat, dan uninstall/reinstall.
10. Refund: buat antrean permintaan Kasir, approval oleh Admin/Creator yang berbeda dari pemohon, autentikasi ulang, dan penolakan dengan alasan; saat ini refund hanya dapat langsung dilakukan Admin/Creator.
11. Retur/write-off: buat alur retur pemasok dan pelanggan yang terhubung ke mutasi, refund, dan pembalikan HPP; bedakan dari penyesuaian stok opname biasa.
12. Integrasi lintas modul: audit otorisasi Admin/Kasir/Karyawan, audit trail, snapshot harga/transaksi, pembayaran DP/multi-metode, offline persistence, dan navigasi.
13. Pertahankan isu UI acceptance historis: logo/branding, splash screen, launcher icon; jangan klaim lolos perangkat.
14. Setelah seluruh kode selesai, tunggu instruksi eksplisit untuk tes dan build APK.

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


## Implementasi terbaru — rekap upah per periode (2026-12-21)
- Commit kode: `00218e102d2e4413f41ca00b8d26e9d26fed83b6`, `8c5e3931fbc5904013b058ceaebf01fdfd778452`, `66c05cdc51364bc2aaf29b3fecbb2349a614367f`.
- `PayrollDao.kt`: query rekap rentang waktu untuk upah harian, HPP Grooming, HPP Penitipan, ongkos antar-jemput, penyesuaian, dan payout. Subquery terpisah mencegah penggandaan nominal akibat join.
- `PayrollRepository.kt`: expose Flow rekap periode per karyawan.
- `PayrollManagementScreen.kt`: pilihan harian, mingguan (awal pekan Senin), bulanan; rincian upah kotor, pembayaran/pengambilan, dan sisa periode. Saldo akumulasi ditampilkan terpisah.
- Rekap hanya membaca ledger/payout yang benar-benar tercatat; tidak mengarang alokasi HPP, ongkos, atau kehadiran. Batas periode memakai timestamp lokal dan akhir eksklusif.
- Pilihan komponen awal UI diperbaiki menjadi `HPP_GROOMING`, nilai yang diterima endpoint komponen manual.
- Tidak ada test, build, CI, emulator, atau APK dijalankan.

## Sinkronisasi catatan lama terhadap HEAD 2026-12-21
- HEAD sebelum batch rekap adalah `5e417e629dbcfc62c1c18334eb1b744ef691ae24`; tiga commit kode di atas menyusul.
- Catatan lama tentang antrean refund Kasir dan write-off sudah superseded: implementasi keduanya tercatat pada commit sebelum HEAD tersebut. Verifikasi kode aktual melalui `TransactionRefundRequestEntity.kt`, DAO/repository/UI refund, dan movement `WRITEOFF_OUT`.
- Sisa: carry-forward defisit upah harian dengan definisi omzet/funding yang belum cukup terumus; alokasi HPP/ongkos per karyawan hanya melalui input Admin yang tertaut sumber; retur pemasok/pelanggan beserta perlakuan kas/refund dan pembalikan HPP; pajak/penyusutan; printer thermal/ESC-POS setelah perangkat ditentukan; audit integrasi lintas modul.


### Auth audit PR rebase/consolidation — 2026-12-21
- Original PR #4 branch `feature/auth-audit-completeness` was 590 commits behind `feature/android-ui-foundation` and GitHub reported it as non-mergeable (`dirty`); avoid merging its stale branch directly.
- Current base already includes transactional audit coverage for debug Creator bootstrap and an unknown-username login audit test, but uses event name `LOGIN_FAILED_UNKNOWN_USER` and terse details.
- Fresh branch `security/auth-audit-current-base` from current working branch standardizes event type to `LOGIN_FAILED_UNKNOWN_USERNAME` and details to `Unknown username login attempt`; aligned existing Room test assertions. This is a minimal current-base port, not the original outdated PR's whole diff.
- No tests/build/CI were run per owner instruction; do not merge until the owner authorizes testing and required validation is reviewed.


## Konsolidasi PR #9 ke main — 2026-12-21

- PR #9 diarahkan menjadi satu PR konsolidasi seluruh progres LuckyPet POS dari `feature/android-ui-foundation` terkini ke `main`; tidak membuat PR paralel untuk progres yang sama.
- PR: https://github.com/denzumaru9/POS-LUCKYBATHGROOMING/pull/9
- Head saat checkpoint: `security/auth-audit-current-base` @ `92c18c10fd77942592953bf95709f5d0ef85eb58`; base: `main` @ `76559881d2e5748e8ae666aa6fda66de2e252452`.
- Snapshot GitHub setelah retarget: 825 commits, 145 changed files, +18,091/-26; PR tetap Draft dan belum di-merge.
- GitHub melaporkan `mergeable=false` setelah retarget. Jangan merge dan jangan menganggap konflik terselesaikan. Langkah berikutnya adalah mengidentifikasi serta menyelesaikan konflik secara terkontrol dengan mempertahankan seluruh progres branch pengembangan dan perubahan main yang relevan.
- Tidak ada test, build APK, CI, atau acceptance yang dijalankan. Tetap tunda sampai seluruh implementasi tahap selesai dan pemilik memberi instruksi pengujian.

## Audit dan rekonsiliasi PR #9 — 2026-12-21
- PR #9 tetap satu-satunya jalur konsolidasi: https://github.com/denzumaru9/POS-LUCKYBATHGROOMING/pull/9. Base `main`, head `security/auth-audit-current-base`; jangan merge sebelum GitHub menyatakan mergeable dan pemilik mengizinkan.
- Audit menemukan `PosDatabase.kt` sudah pada schema v23, sedangkan `scripts/verify-room-schema.sh` dan artefak workflow sebelumnya masih menunjuk v17. Script dan path artefak kini diselaraskan ke v23.
- Workflow Android kini hanya berjalan melalui `workflow_dispatch`; trigger otomatis push/pull_request dihilangkan agar tidak menjalankan CI/test/build selama mode implementasi-terlebih-dahulu. JVM test dan APK tetap hanya tersedia sebagai input manual pada checkpoint setelah izin pemilik.
- Konflik dokumentasi terhadap perubahan `main` direkonsiliasi dengan mempertahankan aturan relasi customer-kucing, alur validasi, serta panduan workflow pengembangan pada `RULES.md`; mode implementasi-terlebih-dahulu di Bagian 13 tetap menjadi override aktif dari pemilik.
- File yang diubah pada batch ini: `.github/workflows/android-build.yml`, `scripts/verify-room-schema.sh`, `RULES.md`, `BUSINESS_RULES_PENDING.md`, `SYSTEM_FLOW.md`, `roadmap.txt`, dan `WORK_BASELINE.md`.
- Commit batch: `99e0efdb072b80441bf53e9af1964b47248140c2` (workflow manual-only), `62516b3fc4e442bfeecf84a3eb14ff4690747b20` (schema guard v23), `2f642feb2b68f2f88261eef82d8edfaea1aa4116` (RULES), `eb40b22b7bc128a1b54b08cd6ae8f5a6d6d04a46` (business rules), `8e6bc743eed5ac89ca9e68ffc16470dcc9a605dc` (system flow), `77dc5918498a050a844e34b9d68a2295e97d9359` (roadmap).
- Semua commit batch memakai penanda `[skip ci]`. Tidak ada test, build, APK, CI, emulator, atau acceptance yang dijalankan.
- Risiko tersisa: GitHub masih melaporkan PR `mergeable=false` / `dirty` setelah pembaruan file; jangan merge atau membuat merge commit tanpa persetujuan. 16 commit dari main perlu dipastikan seluruhnya terwakili oleh merge PR. Audit kode lintas modul masih berlangsung. Implementasi retur pemasok/pelanggan belum boleh dibuat dengan asumsi perlakuan kas/refund yang belum disepakati.
- HEAD setelah pembaruan baseline: `9b84a74cc1cec86ada77a1c78c0df2283fadffbd`.


## Pembaruan sesi 2026-12-22 — laporan keuangan dan rekonsiliasi refund
- HEAD sebelum pembaruan ini: `5502bd9131a6e32af1784b8d4e0d5693c5ea91b5`.
- Commit implementasi: `9e61adad5ae1d7bea770ecb9807cccc456a66d73`.
- File kode diubah: `app/src/main/java/com/luckybathgrooming/pos/FinanceReportScreen.kt`.
- Laporan sebelumnya menampilkan nilai bill menurut tanggal pembuatan sebagai “Pendapatan” dan menghitung “Hasil operasional terukur”, padahal keputusan pemilik menetapkan pengakuan pendapatan basis kas berdasarkan tanggal pembayaran diterima. Karena satu pembayaran dapat mencakup beberapa kategori dan aturan alokasi penerimaan ke kategori belum diputuskan, angka bill/HPP tersebut tidak boleh ditampilkan sebagai laba-rugi.
- Perbaikan: label UI dan CSV sekarang membedakan nilai bill menurut tanggal dibuat, snapshot biaya transaksi, refund menurut tanggal refund, beban terposting, dan akrual payroll. Kartu hasil operasional gabungan dihapus agar tidak memberi kesan sebagai laba-rugi basis kas. Penerimaan kas tetap ditampilkan terpisah menurut tanggal dan metode.
- Pekerjaan lanjutan laporan: definisikan/implementasikan alokasi penerimaan per kategori hanya setelah kebijakan pemilik jelas; rekonsiliasi HPP dan beban sesuai basis pengakuan; jangan menyatakan laporan laba-rugi final sebelum komponen dan aturan lengkap.
- Koreksi audit baseline: alur permintaan refund Kasir sebenarnya sudah ada pada HEAD ini, bukan sekadar gap. `TransactionRefundRequestEntity.kt`, migrasi Room 22→23, DAO otorisasi pemohon Kasir dan approver Admin/Creator berbeda dari pemohon, repository approve/reject atomik, UI riwayat/aksi keputusan di `MainActivity.kt`, serta sheet `RefundRequests` pada backup/restore telah terhubung. Backup v21/v22 tetap membuat sheet kosong sintetis untuk kompatibilitas. Jangan mengulang implementasi modul tersebut; lanjutkan audit autentikasi ulang persetujuan dan integrasi sumber data.
- PR #9 tetap Draft, base `main`, head `security/auth-audit-current-base`; pada pemeriksaan sesi ini PR masih `mergeable=false`, `mergeable_state=dirty`. Tidak dibuat merge commit, tidak merge, dan tidak force-push.
- Tidak menjalankan test, build APK, CI, emulator, atau acceptance. Seluruh larangan pengujian tetap berlaku.


## Pembaruan batch 2026-12-26 — reschedule reservasi dan aturan batch repository

### Posisi GitHub sebelum/selama batch
- Repository: `denzumaru9/POS-LUCKYBATHGROOMING`; branch kerja tetap `security/auth-audit-current-base`; satu-satunya PR terbuka adalah PR #9 menuju `main`.
- HEAD setelah batch: `7182dc0cd05bb0dacc46290e0a1a2403201f01a8`.
- PR #9 tetap Draft/Open, 145 changed files dan 836 commits pada head PR. Perbandingan `main...security/auth-audit-current-base` menunjukkan status `diverged`, 836 commit ahead dan 16 behind; merge base `84f64837332766dc012b07766e7a075a44fa68cb`. GitHub melaporkan `mergeable=false`; status check endpoint menunjukkan 0 status checks, bukan bukti CI hijau.
- Pemilik secara eksplisit mengizinkan merge pada 2026-12-26. Izin ini dicatat, tetapi PR belum aman di-merge karena masih Draft dan branch divergen/tidak mergeable. Jangan force-push atau menganggap konflik terselesaikan. Lanjutkan implementasi dan rekonsiliasi branch secara terkendali sebelum merge.
- Hanya PR #9 yang terbuka; jangan membuat PR kedua selama jalur konsolidasi ini masih aktif. Cakupan PR yang sudah ada mencakup lebih dari 10 task/domain: fondasi Android/auth, master data, katalog layanan, transaksi gabungan, pembayaran/refund, penitipan/reservasi, kalender, keuangan, inventory, payroll, dashboard/laporan, backup/restore, dan dokumentasi/roadmap.

### Implementasi reschedule reservasi
- File: `app/src/main/java/com/luckybathgrooming/pos/data/repository/BoardingReservationRepository.kt`, `data/local/BoardingReservationDao.kt`, dan `BoardingReservationScreen.kt`.
- UI Admin/Creator sekarang mempratinjau estimasi nilai reservasi lama dan baru berdasarkan durasi billable 24 jam + ambang sisa 6 jam serta tarif snapshot saat reservasi dibuat; menampilkan perubahan nilai saat tanggal diedit.
- Repository mengembalikan `BoardingReservationRescheduleQuote` (hari lama/baru, nilai lama/baru, delta). Perhitungan dan pembaruan tanggal kini berada dalam satu `database.withTransaction` agar quote/audit menggunakan snapshot reservasi yang sama dan tidak stale terhadap reschedule bersamaan.
- DAO mencatat rentang tanggal baru, nilai lama/baru, dan delta dalam audit `BOARDING_RESERVATION_RESCHEDULED`; denial audit tetap disimpan karena pemeriksaan hasil DAO dilakukan setelah transaksi selesai.
- UI secara eksplisit menyatakan pembayaran/DP, kredit, dan refund tidak disesuaikan otomatis. Model reservasi belum memiliki relasi pembayaran/DP; alur pencatatan keputusan pembayaran setelah reschedule tetap pekerjaan tersisa dan tidak boleh diasumsikan.
- Tarif snapshot awal tidak berubah ketika tanggal diubah. Tidak ada migration/schema change.
- Commit kode: `1874fb6be97af54c4905f0906b352913f182bbea` (quote repository), `e01634a56e8b190ae4386c2e16aa5e90bfd1cc29` (audit DAO), `1e5c94618bf4152540292cf7572c6c1d6dc8fa97` (preview UI), `6b11c0a789cbae4e8d8ff51711c74c406a652390` (atomic quote/update refinement).
- Dokumentasi: `ROADMAP.md` mencatat preview/delta dan batas DP; `roadmap.txt` menyelaraskan status write-off yang sudah terintegrasi sebagai beban non-kas; `RULES.md` bagian 18 mencatat aturan batch 1.000 langkah, satu PR aktif, minimal 10 task, izin merge, dan larangan build/test sementara. Commit dokumentasi: `efd9d489efb0f9e30089b68ca41c6e2d951fb5e3`, `46587510b20b8add9ab917f704ff564b7555dc0c`, `6ad79391cfcb9dd9d1bb40e49255ae759f1929ae`, `7182dc0cd05bb0dacc46290e0a1a2403201f01a8`.

### Audit status write-off
- `InventoryDao.adjustStockAuthorized` already writes `WRITEOFF_OUT` movement, `InventoryRepository.adjustStock` atomically writes finance entry `STOCK_WRITEOFF` / `PENYESUAIAN_STOK`, and FinanceReportDao includes posted write-off in measured operating expense; FinanceReportScreen labels it as non-cash. UI already exposes Write-off and movement history. Do not duplicate this implementation.
- Retur pemasok/pelanggan dan pembalikan HPP untuk barang yang benar-benar kembali masih belum dikerjakan karena perlakuan kas/refund dan stok belum cukup diputuskan. Jangan mengarangnya.

### Batas validasi dan langkah berikutnya
- Tidak menjalankan build APK, JVM tests, test lain, emulator, acceptance, atau CI. Tidak ada status check baru yang dibuat; 0 status checks tidak sama dengan CI lulus.
- Langkah berikutnya: lanjut audit/implementasi domain yang belum lengkap; terutama integrasi relasi DP/pembayaran dengan perubahan tanggal penitipan hanya setelah aturan transaksi/refund dapat dipenuhi tanpa otomatis mengubah kredit/refund. Audit carry-forward upah dan keterlacakan komponen HPP/ongkos tanpa alokasi otomatis yang belum disetujui; audit laporan kas/finance serta backup restore; audit navigasi dan faktur/printer. Setelah PR siap, sinkronkan 16 commit main secara aman dan baru pertimbangkan merge.
- Perintah `p/P` sekarang memberi satu batch hingga 1.000 langkah konkret; lanjutkan task independen sebanyak mungkin tanpa meminta `p` di tengah batch. Tetap satu PR aktif, minimal 10 task per PR selama CI tidak merah. Pemilik melarang build APK dan tes JVM sampai instruksi baru.


### Perbaikan navigasi Android — system Back (2026-12-26)
- File: `app/src/main/java/com/luckybathgrooming/pos/MainActivity.kt`.
- Menambahkan `BackHandler` pada root navigasi: tombol Back sistem menutup modul yang sedang terbuka terlebih dahulu; jika tidak ada modul terbuka dan pengguna berada di tab selain Beranda, kembali ke Beranda. Pada Beranda, handler nonaktif sehingga perilaku keluar aplikasi bawaan tetap berlaku.
- Urutan penutupan mengikuti prioritas layar yang sedang dirender pada tab Lainnya; tidak mengubah role, hak akses, atau navigasi dashboard.
- Commit: `c449023a4ffc8883c39893db789f7c6ce9c95e30`.
- Tidak menjalankan build, tes JVM, tes lain, CI, emulator, atau APK.


### Perbaikan sumber data akrual payroll laporan keuangan (2026-12-26)
- File: `app/src/main/java/com/luckybathgrooming/pos/data/local/FinanceReportDao.kt`.
- Audit statis menemukan `ProfitLossSummary` dan `FinanceReportScreen` memiliki field `wageAccrual` dan `manualHppPayroll`, tetapi query `revenueAndHpp` sebelumnya tidak memilih kolom tersebut. Akibatnya dua rincian payroll yang ditampilkan berpotensi selalu nol/tidak terpetakan.
- Query sekarang menambahkan scalar subquery terpisah (tidak ikut join transaksi/baris bill): `wageAccrual` menjumlah `UPAH_HARIAN`, `ONGKOS_ANTAR_JEMPUT`, `PENYESUAIAN`; `manualHppPayroll` menjumlah `HPP_GROOMING` dan `HPP_PENITIPAN`, masing-masing berdasarkan rentang `occurredAtEpochMillis`. Komponen manual HPP tetap ditampilkan sebagai referensi dan tidak dimasukkan otomatis ke laporan laba-rugi.
- Commit: `7bf075deced1023a2a0eec96cb6edad642554044`.
- Tidak menjalankan test, build, CI, emulator, acceptance, atau APK. Perlu verifikasi Room query/JVM pada tahap pengujian setelah diizinkan.


### Validasi sumber dan batas alokasi komponen payroll (2026-12-26)
- File diubah: `data/local/PayrollDao.kt`, `data/repository/PayrollRepository.kt`, `PayrollManagementScreen.kt`.
- Alokasi manual `HPP_GROOMING` dan `HPP_PENITIPAN` kini wajib menyertakan ID bill aktif; DAO memvalidasi bill tidak dibatalkan, memvalidasi adanya baris kategori yang sesuai, dan memastikan jumlah seluruh alokasi HPP untuk bill/komponen tersebut tidak melebihi total HPP snapshot bill. Perhitungan sumber memakai rumus pembulatan yang sama dengan ringkasan HPP transaksi.
- Komponen `ONGKOS_ANTAR_JEMPUT` kini wajib tertaut ke bill sumber aktif; `PENYESUAIAN` tetap dapat tanpa bill. Bila ID sumber untuk komponen opsional diisi, ID tersebut tetap harus menunjuk bill aktif. Audit denial mencatat employee/source/component tanpa data sensitif.
- UI menandai ID sumber wajib/opsional sesuai komponen dan menjelaskan batas alokasi HPP. Tidak ada distribusi otomatis ke karyawan, tidak ada migration.
- Commits: `7852938a1d686d4117965ad15de67961903ea391` (DAO source/cap validation), `72af416a08a28254b8f31233f6554e64c91ff18c` (repository guard), `0a9ad04a55b8c3642f95e750fb756eb8e5c7fd6e` (UI input guidance), `188922d58a44bd91a39d71cf984d7ff1bfbcc3d4` (roadmap detail).
- Tidak menjalankan tes JVM/tes lain/build/CI/APK. Payroll source validation masih harus diverifikasi pada checkpoint pengujian yang diizinkan.

### Checkpoint repository setelah batch aktif
- HEAD branch saat pencatatan ini: `188922d58a44bd91a39d71cf984d7ff1bfbcc3d4`.
- PR #9: state `open`, Draft `true`, mergeable `false`, 145 changed files, 836 commits. Perbandingan branch: `diverged`, `854` ahead / `16` behind main. Izin merge sudah diberikan tetapi PR tetap belum mergeable; jangan merge sebelum branch disinkronkan dan konflik selesai.
- PR #9 tetap satu-satunya PR aktif. Jangan menjalankan build APK, tes JVM, test lain, CI, emulator, atau acceptance sampai ada instruksi baru.


### Pembatasan query dashboard untuk role KARYAWAN (2026-12-26)
- File: `app/src/main/java/com/luckybathgrooming/pos/MainActivity.kt`.
- Sebelumnya `DashboardScreen` tetap mengumpulkan `observeDashboardDailySummary` untuk semua role, walaupun angka finansial disembunyikan pada role KARYAWAN. Kini Flow Room hanya dibuat/dikumpulkan ketika `showFinancials == true`; KARYAWAN menerima ringkasan nol dan label terbatas tanpa query ke tabel ringkasan transaksi.
- Commit kode: `9947f532b29d1c2078365ea7a3bace8718e994fc`; dokumentasi roadmap: `1cd8ac828216fd378534575c0d95362193d83bf1`.
- Tidak menjalankan tes, build, CI, emulator, atau APK.


### Ekspor laporan keuangan PDF offline (2026-12-26)
- File baru: `app/src/main/java/com/luckybathgrooming/pos/FinanceReportPdfExport.kt`; integrasi UI: `FinanceReportScreen.kt`.
- Admin/Creator kini dapat menyimpan laporan kas/keuangan sebagai PDF melalui Storage Access Framework, selain CSV yang sudah ada. Writer memakai `PdfDocument`, membuat halaman A4 tambahan saat isi melewati batas halaman, membungkus teks, dan menulis file ke URI lokal yang dipilih pengguna.
- PDF mencakup tagihan dan nilai bill berdasarkan tanggal dibuat, snapshot HPP, refund, beban terposting + write-off, penerimaan dan arus kas, modal, kasbon, pembayaran upah, akrual payroll, penerimaan/refund per metode, buku kas per jenis/status, serta catatan bahwa laporan bukan laba-rugi final.
- Tidak ada server/cloud dan tidak ada perubahan skema. Commit kode: `c609b6699caaf32f784b89d48b51f82c31697fd8` (writer PDF), `1482e22224bb2c9e29ba05a4be50d97aee7e9434` (integrasi screen). Dokumentasi: `15a5f59ff6c39f531bb1c949fa955d1c9e0324ec` dan `6922766fa0cc87ab68df9513e5ba69f73fc04bf5`.
- Tidak menjalankan tes, build, CI, emulator, acceptance, atau APK. Perlu verifikasi hasil PDF multi-halaman dan SAF pada tahap pengujian yang diizinkan.


### Pratinjau faktur sebelum cetak (2026-12-26)
- File: `app/src/main/java/com/luckybathgrooming/pos/InvoicePdfExport.kt`; dokumentasi: `ROADMAP.md`.
- Aksi cetak sekarang membuka dialog pratinjau terlebih dahulu. Dialog memuat profil usaha (nama/alamat/kontak bila tersedia), customer, tanggal dan nomor faktur, setiap item beserta kode/qty/satuan/harga/subtotal, kucing terkait, pembayaran masuk, refund, pembayaran bersih, sisa tagihan, dan status. Cetak baru dimulai setelah pengguna menekan `Lanjut cetak`; pengguna dapat menutup pratinjau tanpa mencetak. Simpan PDF tetap tersedia sebagai aksi terpisah.
- Commits: `7b50d37fd217cbf1c0d229c97ee5c4ee13f74d6d` (dialog preview), `5df2d6449769c017a833bc6d4482152d98650c0a` (rincian profil/item), `7395d0d409cbd231e4110097f2e74c1b56065c83` (roadmap).
- Tidak menjalankan tes, build, CI, emulator, atau APK; preview/cetak belum diverifikasi pada perangkat atau printer fisik.

### Checkpoint HEAD setelah batch
- Branch `security/auth-audit-current-base` HEAD: `7395d0d409cbd231e4110097f2e74c1b56065c83` (baseline ini akan menjadi commit berikutnya).
- PR #9 masih satu-satunya PR aktif, Draft/Open, 146 changed files, 869 commits ahead dan 16 behind main sebelum pembaruan baseline ini, GitHub mergeable=false. Pemilik sudah mengizinkan merge, tetapi branch belum siap; tidak ada merge/force-push dilakukan.


### Guard kesiapan ekspor laporan (2026-12-26)
- File: `FinanceReportScreen.kt`. Tombol ekspor CSV dan PDF kini nonaktif sampai periode laporan selesai dimuat (`rangeLabel` tersedia) dan proses refresh tidak sedang berjalan, sehingga file kosong/placeholder tidak bisa diekspor dari state awal.
- Commit: `03d7e09c0613d5b84dbb04437fba228df1cfed38`.
- HEAD sebelum update baseline: `03d7e09c0613d5b84dbb04437fba228df1cfed38`.
- Tidak menjalankan tes, build, CI, emulator, acceptance, atau APK.


### Verifikasi metadata PR pada akhir batch
- PR #9 tetap satu-satunya PR terbuka, Draft/Open, 146 changed files, head `43ae74bd5e9e9daa2e2e5641006d06d63eae219c`, GitHub `mergeable=false`.
- Branch divergen; perbandingan `security/auth-audit-current-base` terhadap `main` menunjukkan main masih 16 commit di depan dan branch 869 commit di depan sebelum commit baseline ini. Status checks pada head berjumlah 0; ini bukan bukti CI hijau.
- Pemilik mengizinkan merge, namun tidak dilakukan karena PR masih Draft dan GitHub menyatakan tidak mergeable. Tidak ada force-push.
- Tidak ada tes/build/CI/APK yang dijalankan.


### Isolasi input upah karyawan — 2026-12-26
- File: `app/src/main/java/com/luckybathgrooming/pos/PayrollManagementScreen.kt`.
- Input upah saat membuat karyawan dipisahkan dari input perubahan upah karyawan yang dipilih. Sebelumnya kedua aksi memakai satu state `dailyWage`, sehingga nilai yang sedang diketik untuk karyawan baru juga dapat mengaktifkan tombol perubahan upah pada karyawan terpilih; ini berisiko mengubah data karyawan yang salah.
- Saat pilihan karyawan berubah, input perubahan upah dibersihkan agar nilai untuk karyawan sebelumnya tidak terbawa ke karyawan berikutnya.
- Commit kode: `8c521edccb6e5f9c3a65e5f749b50aad69c2b00b`.
- Tidak menjalankan tes, build, CI, emulator, acceptance, atau APK.

### Checkpoint repository setelah perubahan input payroll
- Branch: `security/auth-audit-current-base`; HEAD sebelum commit baseline: `8c521edccb6e5f9c3a65e5f749b50aad69c2b00b`.
- PR #9 tetap satu-satunya PR aktif, Open/Draft, head sebelum update baseline `8c521edccb6e5f9c3a65e5f749b50aad69c2b00b`, 146 changed files, GitHub mergeable=false/dirty. Compare `main...security/auth-audit-current-base`: diverged, 870 commits ahead dan 16 behind. Tidak merge atau force-push.
- Tahap 2 tetap aktif dan belum lulus acceptance; seluruh pengujian/build/CI tetap ditunda sesuai instruksi pemilik.


### Final HEAD batch payroll — 2026-12-26
- Baseline commit sebelumnya: `c1005aa755526b6a18b27c1cdab3edd6721e8df0`; PR #9 head terverifikasi `c1005aa755526b6a18b27c1cdab3edd6721e8df0` saat pemeriksaan akhir.
- PR #9 Open/Draft, 146 changed files, 872 commits; GitHub mergeable=false dan compare branch masih divergen dari `main` (872 ahead, 16 behind pada pemeriksaan akhir).
- Hanya PR #9 yang terbuka. Tidak merge, tidak force-push, tidak menjalankan tes/build/CI/APK.


## Sinkronisasi PR #9 dengan main — 2026-12-26
- Main `76559881d2e5748e8ae666aa6fda66de2e252452` digabung ke branch `security/auth-audit-current-base` melalui merge commit `3b07ddc9a20739c3d142f40b9144facf0c414f66` dengan parent branch sebelumnya `77a9584c4fbe51b5df1ad90d08cbbd7e4c666106` dan main. Ref diperbarui fast-forward/non-force dengan expected SHA; tidak ada force-push.
- Tree merge mempertahankan 146 file perubahan PR. Untuk file yang berubah di kedua sisi, versi branch dipertahankan karena memuat aturan implementasi terbaru dan workflow validasi manual tanpa trigger push/pull_request; konten customer-kucing, payroll, serta alur terkait sudah terkonsolidasi pada dokumen branch.
- Pemeriksaan pasca-merge sebelum pembaruan baseline: compare main...branch `ahead`, ahead 874, behind 0; GitHub PR mergeable=true, state=clean. Status final harus dibaca ulang setelah baseline commit.
- Tidak menjalankan test, build APK, JVM, CI, emulator, atau acceptance.


## Audit keamanan input kata sandi akun — 2026-12-26

- HEAD sebelum perubahan: `9ce1cf131bda7caaec16f0db1a8d9550ea0094e8`; PR #9 tetap satu-satunya PR aktif menuju `main` dan belum merge.
- Audit statis `app/src/main/java/com/luckybathgrooming/pos/security/AuthRepository.kt` menemukan `createUserInternal` baru mengosongkan buffer `CharArray` kata sandi pada blok `finally` di sekitar insert DB. Validasi nama/username/kebijakan password, pemeriksaan username duplikat, atau derivasi PBKDF2 yang gagal sebelum blok itu dapat meninggalkan buffer password tidak dihapus.
- Perbaikan commit `52249efcbe76c0ad5b9449ff94b94e4dd4cd66d4`: seluruh validasi, lookup, salt/hash, dan insert sekarang berada di dalam satu `try/finally`, sehingga `password.fill('\\u0000')` selalu dijalankan untuk semua jalur keluar.
- Ini perbaikan keamanan source statis; tidak ada test, build, CI, APK, emulator, atau acceptance dijalankan sesuai instruksi pemilik. Belum tervalidasi runtime.
- HEAD branch perlu diperbarui setelah baseline commit dokumentasi berikutnya; pekerjaan selanjutnya: audit statis lintas modul untuk temuan keamanan/keuangan/backup nyata, jangan mengubah aturan bisnis yang belum disetujui.


## Hardening password lifecycle after PR #9 merge — 2026-12-26

- Main sudah menerima PR #9 pada merge commit `2e90dcac48c76c8b583564316180f83f2415c77e`; tidak ada PR terbuka yang tersisa pada verifikasi sesudah merge.
- Audit statis lanjutan menemukan `AuthRepository.login()` menghapus buffer password pada beberapa jalur eksplisit, tetapi exception dari lookup akun, database transaction, atau audit sebelum cabang penghapusan dapat melewatkan cleanup. Commit `39b22cba022de23784554159bbe4b61d79805751` membungkus keseluruhan login dengan `finally` untuk memastikan buffer caller selalu dihapus.
- UI `AuthGateScreen` sebelumnya hanya mengosongkan kata sandi setelah jalur normal; bila autentikasi/penyiapan awal melempar exception, state Compose masih menyimpan teks password. Commit `a4ff05236d198fdad103fb34ba752d00c62a2f46` mengosongkan password dan konfirmasi pada semua hasil melalui `finally`.
- UI `StaffManagementScreen` sebelumnya mempertahankan password input saat pembuatan akun gagal. Commit `134d59806393b698eae1383c4100393593cce086` membersihkan field password pada `finally` untuk sukses maupun gagal.
- Ini audit/perbaikan source statis, bukan bukti bahwa semua string password di runtime/heap bisa dihapus (Kotlin String immutable). Tidak ada tes, build, CI, APK, emulator, atau acceptance dijalankan.
- Checkpoint kerja: main sudah memuat tiga perbaikan di atas; tahap 12 acceptance tetap tertunda. Lanjutkan audit statis pada transaksi, backup/restore, dan konsistensi roadmap tanpa mengarang kebijakan bisnis.


## Batch hardening backup/restore — 2026-12-26

- Basis repository: PR #9 sudah merged ke `main` pada `2e90dcac48c76c8b583564316180f83f2415c77e`. Pemeriksaan sebelum batch menemukan tidak ada PR terbuka. Branch kerja batch baru dibuat dari `main`: `hardening/backup-restore-input-guardrails`.
- HEAD kode terakhir sebelum pembaruan dokumentasi: `980b280f3182e64104670b84e24a36fcde407f4d`. Tidak ada force-push, build APK, tes JVM, tes lain, atau CI dijalankan.
- `BackupWorkbookReader.kt` diperkeras: validasi nama ZIP unik, larangan direktori/path traversal/backslash, batas panjang nama entri, penjumlahan ukuran dengan overflow check, rasio kompresi tanpa pembulatan integer, allowlist entri workbook sesuai versi schema, metadata BackupInfo yang ketat, referensi sel A1 yang ketat, batas kolom/baris Excel, nomor baris berurutan, serta konsistensi baris sel.
- `BackupWorkbookRestorer.kt` kini memeriksa ulang identitas sesi dan status akun Admin/Creator aktif langsung melalui database di dalam transaksi restore sebelum penghapusan data dan sebelum commit. Jika sesi berakhir/akun dinonaktifkan saat restore berlangsung, transaksi dibatalkan. Pembacaan stream juga menangani hasil read nol tanpa loop tak berujung dan memakai penambahan ukuran overflow-safe.
- `BackupWorkbookRepository.kt` tidak lagi menelan kegagalan persistensi izin SAF. URI harus berasal dari content provider, izin tulis permanen diverifikasi sebelum URI disimpan, dan worker baru dijadwalkan setelah izin valid.
- `BackupManagementScreen.kt` menampilkan kegagalan izin tujuan workbook sebagai pesan UI, bukan membiarkan exception lolos dari callback picker.
- Ini perubahan source statis. Belum dibuktikan compile, parser terhadap file nyata, ekspor/restore SAF, rollback, atau runtime. Semua pengujian/build tetap ditunda sesuai instruksi pemilik.
- Task implementasi batch yang dikerjakan: (1) archive duplicate guard, (2) path/name validation, (3) overflow-safe archive accounting, (4) exact compression-ratio check, (5) strict ZIP allowlist, (6) strict metadata validation, (7) strict cell reference parser, (8) Excel row/column bounds, (9) ordered row validation, (10) cell-row consistency, (11) restore session identity recheck, (12) active manager DB recheck before destructive restore, (13) active manager recheck before commit, (14) zero-byte stream-read handling, (15) persistent SAF permission requirement, (16) explicit UI error handling.
- Pekerjaan lanjutan: audit static writer memory usage/partial destination overwrite, backup job lifecycle/retry semantics, user-reference mapping dan FK ordering; setelah batch implementasi selesai buat satu PR untuk seluruh task terkait. Jangan menganggap acceptance lulus.


### Lanjutan batch — batas memori ekspor workbook

- `BackupWorkbookWriter.kt` direfaktor agar tidak membangun seluruh sheet XML sebagai String besar di RAM. Setiap sheet ditulis streaming melalui `BufferedWriter` ke file sementara, lalu file sheet dikemas ke ZIP setelah snapshot Room selesai.
- Penulisan sheet sekarang memiliki batas konsisten dengan reader: maksimal 250.000 baris, 16.384 kolom, 40 MiB per sheet, dan 149 MiB total sheet agar metadata ZIP/XML tetap berada di bawah batas total reader 150 MiB. Ukuran arsip terkompresi akhir juga dibatasi 100 MiB.
- Direktori sementara unik dibersihkan pada semua jalur sukses/gagal. Ini mengurangi puncak penggunaan memori; belum menyelesaikan risiko provider SAF yang dapat memotong file tujuan ketika penyalinan akhir gagal.
- Commit writer: `04934cc435245a58fac3a1754efe1ed11ca018eb`; penyesuaian overhead: `10a788d29b04f6d9eb1ced4bcc48115c61e47eb4`.
- Tidak ada build/compile/test/CI/APK dijalankan. Perubahan ini belum diverifikasi pada Android runtime atau workbook nyata.


### Lanjutan batch — persistensi izin sumber restore

- `BackupManagementScreen.kt` tidak lagi menelan kegagalan `takePersistableUriPermission` pada pemilih workbook sumber. URI hanya diterima setelah izin baca persisten benar-benar tercatat; jika gagal, sumber dibatalkan dan pesan kesalahan ditampilkan.
- Ini mencegah UI menganggap file sumber siap dipulihkan padahal akses dapat hilang saat proses aplikasi dibuat ulang. Commit: `2d593e0a6a9d68460115fe47801533dfa9964e10`.
- Belum ada pengujian SAF/runtime; kontrak provider tetap perlu diverifikasi pada tahap acceptance.


## Status PR #10 — hardening backup/restore (2026-12-26)

- Satu-satunya PR aktif saat ini: [PR #10](https://github.com/denzumaru9/POS-LUCKYBATHGROOMING/pull/10), Draft/Open, base `main`, head `hardening/backup-restore-input-guardrails`.
- HEAD terakhir sebelum catatan baseline ini: `10b87b13d44e68a0f0fb4ece49baa825121a0c87`; PR memuat 17 commit, 8 file berubah, 281 additions / 76 deletions. Daftar task PR berisi 19 task konkret.
- GitHub melaporkan PR mergeable=true pada pembacaan terakhir. Status endpoint untuk HEAD terakhir belum memiliki status checks; tidak ada workflow run baru untuk HEAD tersebut. Ini bukan bukti CI lulus.
- PR tetap Draft dan belum merge. Tidak ada build APK, tes JVM, tes lain, CI, emulator, atau acceptance dijalankan. Jangan merge sebelum checkpoint validasi diizinkan dan kesiapan PR dikonfirmasi.
- Risiko tersisa: writer masih menyalin arsip final ke URI SAF yang dipilih secara langsung; kegagalan provider pada tahap copy dapat meninggalkan dokumen tujuan parsial. Audit lifecycle antrean backup, pemetaan referensi akun restore, dan integritas relasi/FK masih perlu dilanjutkan. Uji file XLSX nyata dan restore end-to-end tetap ditunda.
- Batas kerja selanjutnya: lanjutkan audit statis pada backup job lifecycle, restore mapping/FK, dan data integrity. Pertahankan hanya PR #10 aktif; jangan membuka PR paralel.
