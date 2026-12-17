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

- UI CRUD katalog lokal kini tersedia dari menu Lainnya khusus Admin/Creator: tambah, edit, aktif/nonaktif, dan aktifkan kembali. Akses menu mengikuti role pada navigasi utama; layar katalog hanya dipanggil dari jalur Admin/Creator.
- Repository transaksi kini menyediakan `createBillFromCatalog(...)`: hanya menerima ID katalog aktif, mengambil nama/kategori/harga dari Room, dan meneruskan nilai ke alur bill yang menyimpan snapshot. UI transaksi belum menggunakan API katalog ini; input manual masih tersedia sehingga integrasi end-to-end belum selesai.
- Belum ada konfigurasi HPP, tarif penitipan, master kamar, pekerja/upah, identitas usaha, atau printer.
- Kategori disimpan sebagai teks untuk menjaga fleksibilitas awal; enum dan daftar kategori resmi perlu dipastikan sebelum UI diaktifkan.
- Migration 5→6 dan Room schema validation masih harus dibuktikan lewat CI/migration test.
- Batch tidak mengubah login/role, transaksi yang sudah ada, aturan bisnis, atau APK rilis.

## UI katalog — batch lanjutan 2026-12-17

Layar `ServiceCatalogScreen.kt` terhubung ke DAO dan repository katalog. Form memvalidasi lewat repository saat simpan; daftar menampilkan item aktif maupun nonaktif; edit mengisi form; status dapat dinonaktifkan/diaktifkan kembali tanpa hard delete. Akses tersedia di menu Lainnya untuk Admin/Creator. Harga yang diedit tidak mengubah snapshot transaksi terdahulu. API transaksi berbasis katalog dan wiring DAO masuk ke composition root; test repository baru menguji harga snapshot serta penolakan item nonaktif. UI transaksi belum memilih katalog dan CI untuk commit integrasi ini masih berjalan. Kategori tetap teks bebas.


## Tes migrasi katalog 5→6 — 2026-12-17

- `ServiceCatalogMigrationTest` membuka database SQLite pada versi 5 lalu menjalankan `MIGRATION_5_6` melalui callback upgrade versi 6.
- Tes memeriksa tabel `service_catalog`, sembilan kolom entity, indeks unik `itemCode`, indeks `category/active`, dan insert/read record setelah migrasi.
- Tes ini menguji SQL migrasi katalog secara terisolasi; belum membuktikan upgrade penuh database Room v5 produksi dengan semua tabel lama, validasi schema Room, atau preservation data transaksi/customer. Gate tersebut tetap perlu tes upgrade end-to-end sebelum rilis.
