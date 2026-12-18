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
- Repository dan UI transaksi kini memakai `createBillFromCatalog(...)`: draft bill menyimpan ID item katalog, tetapi saat disimpan repository memvalidasi item masih aktif dan mengambil nama/kategori/harga terbaru dari Room. Nilai nama/harga disimpan sebagai snapshot.
- Belum ada konfigurasi HPP, tarif penitipan, master kamar, pekerja/upah, identitas usaha, atau printer.
- Kategori katalog memakai pilihan baku `Grooming`, `Penitipan`, dan `Lainnya`; alias historis `Produk` dinormalisasi menjadi `Lainnya`. Repository menolak kategori yang tidak dikenal. HPP grooming tidak boleh diterapkan ke kategori `Lainnya`/add-on tanpa aturan eksplisit terpisah.
- Tes baru membuka database Room lengkap versi 5 dan menjalankan migrasi 5→6→7, lalu memvalidasi schema Room versi 7 serta preservation data operasional lama; hasil CI untuk tes terbaru masih menunggu.
- Batch tidak mengubah login/role, transaksi yang sudah ada, aturan bisnis, atau APK rilis.

## UI katalog — batch lanjutan 2026-12-17

Layar `ServiceCatalogScreen.kt` terhubung ke DAO dan repository katalog. Form memvalidasi lewat repository saat simpan; daftar menampilkan item aktif maupun nonaktif; edit mengisi form; status dapat dinonaktifkan/diaktifkan kembali tanpa hard delete. Akses tersedia di menu Lainnya untuk Admin/Creator. Harga yang diedit tidak mengubah snapshot transaksi terdahulu. API transaksi berbasis katalog dan wiring DAO masuk ke composition root; test repository baru menguji harga snapshot serta penolakan item nonaktif. UI transaksi sudah memilih item aktif dari katalog; harga tidak dapat diedit manual. Tes CI sebelumnya memverifikasi harga snapshot, penolakan item nonaktif, dan identitas ID katalog tetap berbeda walau nama tampil sama. Kategori kini dibatasi ke Grooming, Penitipan, dan Lainnya.


## Tes migrasi katalog 5→6 — 2026-12-17

- `ServiceCatalogMigrationTest` membuka database SQLite pada versi 5 lalu menjalankan `MIGRATION_5_6` melalui callback upgrade versi 6.
- Tes memeriksa tabel `service_catalog`, sembilan kolom entity, indeks unik `itemCode`, indeks `category/active`, dan insert/read record setelah migrasi.
- Tes isolasi ini tetap menjadi pemeriksaan migrasi katalog; tes tambahan `fullRoomUpgradeFromVersion5To7PreservesLegacyBusinessData` sekarang membuka database melalui Room dengan migrasi 5→6→7, sehingga validasi schema Room versi 7 dan preservation data customer/kucing/transaksi/line/pembayaran/staf/audit ikut diperiksa. Hasil CI terbaru tetap menjadi syarat sebelum dinyatakan lulus.


## Identitas item katalog pada rincian transaksi — 2026-12-17

- Setiap rincian transaksi baru yang berasal dari katalog menyimpan `catalogItemId` selain snapshot nama dan harga. Dua master item dengan nama sama tetap dapat dibedakan berdasarkan ID sumber dan harga masing-masing.
- Kolom baru nullable agar transaksi lama tetap utuh dan terbaca; migrasi Room 6→7 menambahkan kolom tanpa mengubah data historis.
- Validasi kategori Grooming/Penitipan pada lapisan DAO kini tidak peka huruf besar-kecil dan mengabaikan spasi tepi, sebagai pertahanan tambahan selain validasi repository.
- ID katalog merupakan referensi historis non-FK: snapshot transaksi tetap dapat dibaca jika kelak master katalog diarsipkan atau dibersihkan melalui prosedur pemeliharaan.


## Validasi kategori katalog — 2026-12-17

- UI memakai pilihan kategori baku `Grooming`, `Penitipan`, dan `Lainnya`, bukan input teks bebas.
- Repository menormalisasi kapitalisasi/spasi dan alias historis `Produk` menjadi `Lainnya`; kategori tidak dikenal ditolak saat tambah maupun edit.
- Grooming dan Penitipan tetap mewajibkan relasi kucing pada repository dan DAO; kategori Lainnya tidak otomatis diperlakukan sebagai jasa Grooming/Penitipan.
- Klasifikasi HPP grooming tetap belum diimplementasikan. Jangan menerapkan HPP grooming pada add-on atau item Lainnya hanya berdasarkan nama item.


- Pengetatan tambahan: `TransactionRepository` dan `TransactionDao` menormalisasi kategori setiap bill baru, termasuk jalur pemanggilan non-UI. `Produk` disimpan sebagai `Lainnya`; kategori tak dikenal ditolak sebelum transaksi dibuat. Grooming/Penitipan wajib memiliki kucing terkait.
