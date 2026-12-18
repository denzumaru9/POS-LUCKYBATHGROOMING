# Audit Implementasi HPP — LuckyPet POS

Tanggal: 2026-12-18  
Branch: `feature/android-ui-foundation`

## Status yang sudah ada
- Katalog layanan/item memakai Room dan terhubung ke pemilihan item pada form transaksi.
- Item katalog memiliki flag `hppEligible`; repository membatasi eligibility hanya pada kategori Grooming. Add-on/non-Grooming tidak boleh ditandai eligible.
- Baris transaksi menyimpan `hppEligibleSnapshot` saat bill dibuat dari katalog. Item manual default tidak eligible.
- Migration Room menambahkan flag eligibility ke katalog dan snapshot eligibility ke transaction line. Test migrasi mencakup upgrade versi lama dan default `false` untuk data historis.
- CI Run #248 pada commit `9175becf274e9d8dd5d1d8901a7257726bbde055` dilaporkan sukses; perbaikan compile yang dicakup adalah state Compose `hppEligible` yang sebelumnya hilang.

## Gap kritis sebelum perhitungan HPP dianggap operasional
1. Belum ada master setting persentase HPP grooming tersimpan di Room dan dikelola Admin.
2. Belum ada snapshot persentase HPP per transaksi/baris yang menjaga histori saat setting berubah.
3. Belum ada nominal HPP hasil perhitungan yang disimpan dan direkonsiliasi ke laporan.
4. Basis hitung yang telah ditetapkan: harga jasa grooming inti sebelum diskon. Add-on/treatment tambahan dikecualikan kecuali aturan terpisah ditetapkan Admin.
5. Snapshot harus merekam persentase, basis, dan nominal. Perubahan setting hanya berlaku untuk transaksi baru.
6. Kebijakan pembulatan Rupiah belum dipastikan; jangan mengarang aturan pembulatan atau mengklaim hasil final sebelum keputusan tersebut dicatat dan diuji.

## Rekomendasi urutan implementasi
1. Tambahkan entity/DAO/repository setting HPP dengan validasi nilai dan kontrol Admin di domain/repository, serta audit perubahan.
2. Tambahkan migration Room dan tes upgrade database lama.
3. Saat transaksi katalog dibuat, hitung HPP hanya untuk item grooming inti eligible menggunakan harga sebelum diskon; simpan rate, basis, dan amount snapshot atomik bersama transaksi.
4. Tambahkan test persentase 0, perubahan setting hanya memengaruhi transaksi baru, add-on/non-grooming tidak dikenai HPP, harga sebelum diskon menjadi basis, dan transaksi lama tetap konsisten.
5. Integrasikan nominal HPP ke laporan setelah validasi finance/ledger; jangan menghitung ulang transaksi historis dari setting terbaru.

## Batas klaim
CI compile/unit test bukan bukti runtime UI, instalasi APK, offline acceptance, atau pengujian fisik vivo Y16. Tahap 4 tetap berjalan; Tahap 5 belum selesai end-to-end.