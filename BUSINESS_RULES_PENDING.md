# Status Keputusan dan Aturan Bisnis — POS Luckybathgrooming

Dokumen ini membedakan keputusan pemilik yang sudah final dari hal yang masih memerlukan konfirmasi. Jangan mengubah keputusan final menjadi pertanyaan terbuka.

## Keputusan yang sudah ditetapkan

### Operasional dan transaksi
- Aplikasi Android beroperasi offline-only; tidak bergantung pada server/cloud atau sinkronisasi internet.
- Satu transaksi induk dapat memuat item grooming, penitipan, dan item lainnya dalam satu nomor transaksi, satu tagihan, dan satu riwayat pembayaran.
- Satu customer dapat memiliki banyak kucing; setiap kucing terhubung ke satu customer.
- Kasir boleh menambahkan customer dan kucing.
- Harga master dikelola Admin; Kasir hanya memilih item aktif dan memasukkan kuantitas.
- Snapshot harga dan rincian transaksi harus mempertahankan nilai historis.

### Grooming dan penitipan
- HPP grooming dapat dikonfigurasi Admin dan hanya berlaku pada jasa grooming, bukan add-on.
- HPP 30% / income 70% adalah nilai acuan awal, bukan angka permanen yang tidak dapat diubah.
- Tarif penitipan berbeda untuk kamar VIP dan Normal; tarif dikelola Admin.
- Durasi penitipan dimulai dari tanggal dan waktu check-in yang dimasukkan/dicatat.
- Satu hari tagihan dihitung untuk setiap periode 24 jam yang telah selesai sejak check-in.
- Jumlah kamar dan kapasitas per tipe kamar dapat dikonfigurasi Admin; sistem harus memvalidasi ketersediaan.
- Tarif upah dan aturan distribusi/alokasi pekerja dapat dikonfigurasi Admin. Rp5.000/ekor dari workbook adalah referensi historis, bukan tarif aktif yang otomatis berlaku.

### Pembayaran dan otorisasi
- Admin mengatur metode pembayaran Cash, transfer bank, dan QRIS beserta detail konfigurasinya.
- Transaksi mendukung DP, pembayaran lanjutan/pelunasan, dan kombinasi beberapa metode pembayaran.
- Setiap pembayaran dicatat terpisah dengan nominal, metode, waktu, referensi/detail, dan pengguna pencatat.
- Kasir hanya boleh memproses pembatalan/refund setelah persetujuan Admin.
- Catat pemohon/pelaksana, Admin pemberi persetujuan, alasan, nominal, waktu, dan metode/referensi. Pembayaran awal tidak boleh dihapus; refund adalah catatan terpisah.
- Jika tanggal penitipan diubah setelah DP/pembayaran, sistem menghitung ulang biaya. Seluruh perlakuan atas kelebihan pembayaran ditentukan Admin berdasarkan kondisi transaksi. Tidak ada konversi otomatis menjadi kredit atau refund. Keputusan dan alasannya harus memiliki jejak audit.

### Profil usaha
- Admin dapat mengatur nama usaha, alamat, telepon, email, dan nomor rekening bank untuk nota/laporan.
- Nilai aktual dan data privat profil usaha disimpan lokal, tidak ditaruh di repository.

## Hal yang masih perlu dikonfirmasi
1. Tarif grooming dan tarif penitipan VIP/Normal yang berlaku saat ini.
2. Kebijakan pembulatan untuk sisa durasi penitipan yang belum mencapai periode 24 jam berikutnya (contoh: durasi 25 jam).
3. Rumus rinci upah pekerja dan aturan pembagian/alokasi kucing ke pekerja.
4. Kebijakan biaya pembatalan, penalti, atau DP hangus (jika ada); jangan mengasumsikan kebijakan.
5. Detail operasional QRIS yang dapat digunakan secara offline/lokal dan kompatibilitas perangkat/printer terkait.

## Pedoman
- Jangan hardcode nilai atau kebijakan yang masih terbuka.
- Jangan menafsirkan rekomendasi sebagai keputusan pemilik.
- Jika keputusan baru diberikan, pindahkan dari daftar terbuka ke bagian keputusan final dan selaraskan RULES.md, SYSTEM_FLOW.md, ROADMAP.md, serta README.md.
