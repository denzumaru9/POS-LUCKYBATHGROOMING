# Audit Implementasi HPP — LuckyPet POS

Tanggal: 2026-12-18  
Branch: `feature/android-ui-foundation`

## Status yang sudah ada
- Katalog layanan/item memakai Room dan terhubung ke pemilihan item pada form transaksi.
- Item katalog memiliki flag `hppEligible`; repository membatasi eligibility hanya pada kategori Grooming. Add-on/non-Grooming tidak boleh ditandai eligible.
- Baris transaksi menyimpan `hppEligibleSnapshot` saat bill dibuat dari katalog. Item manual default tidak eligible.
- Migration Room menambahkan flag eligibility ke katalog dan snapshot eligibility ke transaction line. Test migrasi mencakup upgrade versi lama dan default `false` untuk data historis.
- CI Run #248 pada commit `9175becf274e9d8dd5d1d8901a7257726bbde055` dilaporkan sukses; perbaikan compile yang dicakup adalah state Compose `hppEligible` yang sebelumnya hilang.

## Implementasi yang ditambahkan pada commit terbaru
- Room v10 menambahkan tabel singleton `hpp_settings`; default 0% (tidak diasumsikan tarif bisnis) dan pengaturan tersimpan lokal.
- Admin/Creator dapat menyimpan persentase 0–100% melalui menu Lainnya → Pengaturan HPP Grooming. Sesi harus valid; DB mengecek akun aktif dan role Admin/Creator dalam transaksi yang sama dengan simpanan serta audit.
- Setiap baris transaksi katalog eligible Grooming inti menyimpan snapshot eligibility, rate, basis harga sebelum diskon (qty × harga), dan numerator kalkulasi persis (basis × rate). Nilai tersimpan atomik bersama bill. Non-Grooming/add-on dan transaksi manual tidak ikut.
- Test repository memeriksa persistensi rate, audit, validasi range/session, dan snapshot line; CI masih harus dijalankan.

## Gap kritis sebelum HPP dianggap final untuk laporan keuangan
1. CI Run #262 pada commit `2a6dd1079fdfb67dff7e62428b0104c7ce362359` memperluas migration test full upgrade sampai Room v10; hasilnya 62/63 test lulus, satu test `TransactionRepositoryRoomTest.createBillFromCatalogUsesCurrentMasterPriceAndStoresSnapshot` gagal (assertion). Perlu diagnosis sebelum dinyatakan hijau.
2. Kebijakan pembulatan nominal Rupiah belum dipastikan. Saat ini disimpan numerator `basis × persen` (unit 1/100 Rupiah) agar tidak mengarang rounding. Nominal HPP integer Rupiah final perlu keputusan pembulatan dan tes.
3. Perlu verifikasi eksplisit migration database versi 9→10 dan full upgrade historis sebelum acceptance (full-upgrade chain sudah ditambahkan ke test pada commit terbaru, tetapi CI gagal karena satu test transaksi).
4. HPP belum direkonsiliasi ke laporan/finance ledger. Jangan menghitung ulang histori dari rate terbaru.
5. Basis hitung yang ditetapkan: harga jasa grooming inti sebelum diskon; add-on/Penitipan/Lainnya dikecualikan.
6. Perubahan setting hanya berlaku untuk transaksi baru; transaksi lama tetap memakai snapshot.

## Rekomendasi urutan implementasi
1. Tambahkan entity/DAO/repository setting HPP dengan validasi nilai dan kontrol Admin di domain/repository, serta audit perubahan.
2. Tambahkan migration Room dan tes upgrade database lama.
3. Saat transaksi katalog dibuat, hitung HPP hanya untuk item grooming inti eligible menggunakan harga sebelum diskon; simpan rate, basis, dan amount snapshot atomik bersama transaksi.
4. Tambahkan test persentase 0, perubahan setting hanya memengaruhi transaksi baru, add-on/non-grooming tidak dikenai HPP, harga sebelum diskon menjadi basis, dan transaksi lama tetap konsisten.
5. Integrasikan nominal HPP ke laporan setelah validasi finance/ledger; jangan menghitung ulang transaksi historis dari setting terbaru.

## Batas klaim
CI compile/unit test bukan bukti runtime UI, instalasi APK, offline acceptance, atau pengujian fisik vivo Y16. Tahap 4 tetap berjalan; Tahap 5 belum selesai end-to-end.

## Validasi CI terbaru — 2026-12-18

- CI Run #263 pada commit `56982cc9191d94e70d768c3b46d780a05e1104ba` sukses setelah kategori katalog dinormalisasi sebelum penentuan eligibility snapshot.
- CI Run #264 pada commit `caed050c4798c9ae3a6882b4b34410739fb4d50c` sukses. JVM unit tests selesai dengan sukses, termasuk test bahwa perubahan rate HPP hanya memengaruhi bill baru dan snapshot bill lama tetap memakai rate/basis/numerator saat dibuat.
- Run #264 melewati langkah build debug APK dan upload APK karena checkpoint build APK manual saja. Ini bukan bukti APK telah dibangun atau diuji di perangkat.
- Kegagalan test transaksi yang dicatat pada CI #262 telah diperbaiki sebelum #263; migration chain v10 juga kini tercakup pada suite yang lulus.
- Status implementasi HPP: fondasi setting dan snapshot transaksi tervalidasi JVM; nominal HPP integer Rupiah belum difinalkan karena kebijakan pembulatan belum disepakati, dan integrasi finance/reporting serta device acceptance masih pending.


## HPP Penitipan — implementasi checkout snapshot (2026-12-18, CI menunggu)

- HPP Penitipan sekarang memiliki persentase Admin/Creator tersendiri pada singleton `hpp_settings`; rate Grooming dan Penitipan disimpan terpisah.
- Room schema dinaikkan v12→v13. Migration menambah `boardingRatePercent INTEGER NOT NULL DEFAULT 0`, mempertahankan rate Grooming dan metadata lama, serta memberi nilai 0 pada rate Penitipan baru tanpa mengarang tarif.
- Menu HPP yang sama menyediakan input/simpan HPP Grooming dan HPP Penitipan; perubahan rate diaudit dan role/session diverifikasi di repository/DAO.
- Checkout penitipan membuat bill POS per kucing dengan snapshot rate Penitipan, basis total stay, dan numerator basis × rate. Bill lama tidak dihitung ulang ketika rate berubah.
- Test ditambahkan untuk snapshot HPP checkout, rate baru hanya berlaku untuk bill baru, dan migration v12→v13 mempertahankan nilai lama serta default 0.
- Commit kode: `8967c1e`, `b41e969`, `f5cae3e`, `390abc4`. CI #50233283640 pada SHA `390abc48ad9c11653d440ad97ec526399ba5171f` masih pending; belum dinyatakan lulus. APK/device test belum dilakukan.
- Pembulatan nominal HPP tetap belum diputuskan; yang disimpan adalah numerator exact (basis × persen), tidak dibagi 100 atau dibulatkan secara asumsi.


## Koreksi checkpoint CI — 2026-12-18
- Batch HPP Penitipan dan audit login unknown-user kini berada pada commit terakhir `17338afc25ef3bc0955537303f7945f87af15a29`, termasuk deklarasi migration v12→v13 yang sempat belum terpasang pada commit awal.
- Run #50233134932 gagal compile karena deklarasi `MIGRATION_12_13` belum ada; perbaikan telah ditambahkan.
- Run #50233283640 (SHA 390abc4) sedang berjalan pada versi sebelum deklarasi migration final; run #50233468969 pada SHA 17338afc masih pending. CI final batch belum lulus.
- Test checkout dua-rate snapshot telah disesuaikan ke durasi 30 jam agar benar-benar menghasilkan dua billable days menurut aturan 24 jam + sisa minimal 6 jam.
- APK dan uji vivo Y16 belum dilakukan.


## CI/test batch terbaru — 2026-12-18
- Test tambahan mencakup penyimpanan HPP Penitipan oleh Admin, audit event, penolakan nilai >100%, dan sesi tidak valid.
- Commit test terakhir: `6ab3ba74140de2dcf061075b0b96695c800e9323`. Actions #50233655749 pending; belum tervalidasi.
