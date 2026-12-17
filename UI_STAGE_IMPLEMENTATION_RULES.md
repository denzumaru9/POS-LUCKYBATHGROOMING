# Aturan Implementasi UI Tahap Menunggu — LuckyPet POS

Dokumen ini adalah aturan wajib sebelum menambah atau mengaktifkan UI pada roadmap Tahap 4–12. Tujuan: mempercepat pengerjaan paralel saat CI berjalan, menghindari layar/komponen berulang, dan mencegah implementasi menyimpang dari keputusan bisnis.

## Prinsip pengerjaan paralel CI
- Selama CI untuk batch sebelumnya berjalan, lanjutkan pekerjaan UI yang independen dan aman. Jangan mengubah file/API/database yang sedang menjadi dependency langsung dari batch yang diuji tanpa inspeksi hasil dan risiko.
- UI boleh dibuat sebagai draft visual/form state lokal, tetapi wajib diberi label **Rancangan UI — belum terhubung** jika belum memakai repository/use case nyata.
- Jangan membuat aksi simpan, pembayaran, approval, hitung, cetak, export, backup atau restore seolah-olah berfungsi bila belum terhubung ke domain, database, role, audit, dan test.
- UI draft tidak boleh membuat data dummy menjadi data operasional, mengubah transaksi historis, atau mengarang harga/aturan bisnis.
- Pengerjaan paralel tidak berarti menggabungkan semua perubahan ke satu branch/file secara sembarang. Gunakan komponen dan batch yang koheren, periksa head branch terkini sebelum setiap update file.

## Single source of truth
- Business decisions: `RULES.md`, `BUSINESS_RULES_PENDING.md`.
- Roadmap dan acceptance gates: `ROADMAP.md`.
- Daftar layar, entry point, komponen existing, status integrasi, serta file pemilik: `UI_IMPLEMENTATION_MAP.md`.
- Flow dan algoritma: `SYSTEM_FLOW.md`.
- Kecepatan/build cadence: `BUILD_EFFICIENCY.md`, `DEVELOPMENT_ACCELERATION.md`.
- Sebelum membuat UI baru, cari apakah screen, hub, card, form, navigation route, entity, DAO, repository atau test sejenis sudah ada. Tambahkan ke struktur existing, jangan duplikasi.
- Jika dokumen berbeda, jangan memilih aturan secara diam-diam: tandai konflik, ikuti keputusan pemilik terbaru yang sudah jelas, dan tahan implementasi bagian yang belum pasti.

## Kontrak setiap modul UI
Setiap layar/fitur wajib mendokumentasikan:
1. Tahap roadmap dan nama layar/entry point.
2. Aktor dan role yang boleh melihat/mengubah.
3. Sumber data/repository dan use case.
4. Field wajib, validasi, status kosong/loading/error/sukses.
5. Aturan bisnis dan snapshot historis yang berlaku.
6. Audit event untuk perubahan sensitif.
7. Test unit/domain/repository/UI yang relevan.
8. Status: Draft UI / UI terhubung sebagian / Terhubung / Teruji / Acceptance selesai.
9. Commit SHA, CI run dan hasil aktual; uji perangkat dicatat terpisah.

## Gate aktivasi tombol
Tombol proses baru boleh aktif bila role enforcement, validasi domain, persistence atomik/aman, audit bila relevan, error handling, serta test tersedia. Draft UI boleh memakai tombol navigasi atau preview saja. Jangan memberi label “Simpan/Setujui/Refund/Restore” pada aksi inert tanpa keterangan draft.

## Urutan kerja UI menunggu
- Tahap 4: master katalog, tarif/HPP, kamar/kapasitas, pekerja/upah, profil usaha, printer, metode pembayaran — satu master hub, screen reusable, Admin only.
- Tahap 6: reservasi, check-in, checkout, bill penitipan, detail kucing/customer.
- Tahap 7: penerimaan, pengeluaran menunggu approval, modal, alokasi Kasir, rekonsiliasi.
- Tahap 8: kalender bulan/kamar, okupansi, bentrok dan detail reservasi.
- Tahap 9: profil pekerja, rincian hak upah, pengambilan, biaya pickup per kejadian, saldo kekurangan carry-forward.
- Tahap 10: laporan operasional, laporan keuangan Admin, cashflow/modal, filter periode, drill-down dan ekspor.
- Tahap 11: status backup, pilih lokasi, validasi restore, konfirmasi dan laporan hasil.
- Tahap 12: checklist acceptance, bukti tes, versi/commit/checksum dan status release.
Tahap 5 tetap memakai layar transaksi yang ada; jangan membuat transaksi kedua atau alur bill terpisah.

## Anti-regresi bisnis
- Offline-only; Room adalah sumber data operasional utama.
- Satu transaksi induk/bill gabungan; item memiliki kategori dan snapshot harga/nama/HPP.
- Customer dipilih sebelum kucing; cat terikat customer_id.
- Pembayaran diakui saat diterima, partial payment terpisah tanggalnya.
- Refund/cancel membutuhkan approval Admin dan audit, tidak menghapus payment history.
- Penitipan dihitung dari timestamp check-in; 24 jam per hari, sisa >=6 jam tambah hari.
- Upah harian tetap; kekurangan dibawa sebagai saldo berjalan.
- Pickup Rp15.000 per kejadian/bill dan dibagi hanya kepada pekerja yang ikut.
- HPP grooming hanya untuk layanan grooming, bukan add-on, dan snapshot tidak berubah surut.
- Harga/tarif belum dikonfirmasi tidak boleh dikarang atau hardcode dari workbook lama.

## Definition of done untuk batch UI
- Diff diperiksa terhadap UI map dan aturan bisnis.
- UI compile/CI diverifikasi ketika workflow tersedia; jika belum, status “belum diverifikasi”.
- Test relevan ditambah/diupdate jika ada logic.
- ROADMAP dan UI map diperbarui tanpa menyatakan tahap selesai prematur.
- Tidak merge, release, atau build APK penuh tanpa checkpoint/approval yang berlaku.


## Pemeriksaan package Kotlin sebelum CI

- Package aplikasi yang benar adalah `com.luckybathgrooming.pos` (tanpa sisipan `room` setelah `bath`).
- Pada setiap file UI/data baru, cocokkan deklarasi `package` dan semua `import` dengan file target yang sudah ada di tree repo; jangan mengandalkan nama package dari ingatan atau path yang ditebak.
- Lakukan pemeriksaan typo import lintas file sebelum commit. Salah satu import di `ServiceCatalogScreen.kt` sempat memakai `com.luckybathroomgrooming.pos`; import lokal dan repository sudah diperbaiki berurutan pada commit `3c8c88e` dan `7cff38a`. CI tetap menjadi pemeriksaan compile yang menentukan.
