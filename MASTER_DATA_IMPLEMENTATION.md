# Implementasi Master Data — LuckyPet POS

Tanggal: 2026-12-17  
Branch: `feature/master-service-catalog-room`

## Batch awal: katalog layanan/item lokal

Implementasi awal Tahap 4 mencakup fondasi Room untuk katalog item yang dikelola Admin:
- Kode unik, nama, kategori, satuan, harga Rupiah, status aktif, dan timestamp pembuatan/perubahan.
- DAO menyediakan Flow daftar katalog dan daftar item aktif, pencarian berdasarkan ID/kode, insert, update, serta nonaktifkan/aktifkan.
- Repository menormalisasi kode ke uppercase dan memangkas teks, menolak field wajib kosong, harga negatif, dan kode duplikat.
- Item tidak dihapus secara fisik lewat API katalog; status nonaktif menjaga referensi dan jejak katalog.
- Perubahan katalog tidak boleh mengubah transaksi lama. Transaksi tetap wajib menyimpan snapshot nama dan harga.

## Batas batch

- Belum ada UI CRUD, kontrol role Admin di layar, atau integrasi pemilihan item di transaksi.
- Belum ada konfigurasi HPP, tarif penitipan, master kamar, pekerja/upah, identitas usaha, atau printer.
- Kategori disimpan sebagai teks untuk menjaga fleksibilitas awal; enum dan daftar kategori resmi perlu dipastikan sebelum UI diaktifkan.
- Migration 5→6 dan Room schema validation masih harus dibuktikan lewat CI/migration test.
- Batch tidak mengubah login/role, transaksi yang sudah ada, aturan bisnis, atau APK rilis.
