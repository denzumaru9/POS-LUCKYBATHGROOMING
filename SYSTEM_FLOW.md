# SYSTEM_FLOW.md — Flowchart dan Algoritma POS Luckybathgrooming

Dokumen ini adalah rancangan alur sistem dan pseudocode berdasarkan keputusan pemilik. Ini merupakan spesifikasi, bukan bukti bahwa fitur telah diimplementasikan.

## 1. Aktor dan hak akses

### Admin
- Mengatur aplikasi, akun pengguna, master customer/kucing, layanan, produk, item, tarif, HPP grooming, konfigurasi pembayaran, laporan, printer, backup, dan restore.
- Menetapkan tarif grooming, penitipan VIP/Normal, ongkos kirim/biaya tambahan, produk, dan layanan lainnya.
- Mengatur metode pembayaran yang tersedia: cash, transfer, dan QRIS beserta detailnya.
- Mengatur jumlah kamar dan kapasitas tiap tipe kamar, tarif upah dan alokasi pekerja, serta profil usaha.

### Kasir
- Login menggunakan akun individual.
- Menambahkan data customer dan kucing.
- Membuat transaksi gabungan, memilih item aktif, menerima/mencatat pembayaran, melihat dan mencetak nota.
- Tidak dapat mengubah pengaturan admin, master data/harga, laporan administratif, backup/restore, atau akun/hak akses pengguna lain.
- Identitas kasir disimpan pada transaksi dan pembayaran.

## 2. Flowchart login dan hak akses

~~~mermaid
flowchart TD
  A([Mulai]) --> B[Buka aplikasi offline]
  B --> C[Masukkan username dan password]
  C --> D{Akun valid dan aktif?}
  D -- Tidak --> E[Tampilkan pesan gagal]
  E --> C
  D -- Ya --> F{Role}
  F -- Admin --> G[Dashboard Admin]
  F -- Kasir --> H[Dashboard Kasir]
  G --> I[Kelola master, harga, pengguna, pengaturan, laporan, backup]
  G --> J[Transaksi]
  H --> K[Transaksi dan pembayaran]
  H --> L[Tambah customer dan kucing]
  J --> M([Keluar / kembali ke dashboard])
  K --> M
  L --> M
~~~

## 3. Flowchart relasi customer dan kucing

Relasi: satu customer memiliki nol atau banyak kucing; setiap data kucing terhubung ke satu customer.

~~~mermaid
flowchart TD
  A([Mulai]) --> B[Cari atau pilih customer]
  B --> C{Customer ditemukan?}
  C -- Tidak --> D[Kasir/Admin input data customer]
  D --> E[Simpan customer dan Customer ID]
  C -- Ya --> F[Pilih customer]
  E --> G[Tampilkan profil customer]
  F --> G
  G --> H[Tampilkan daftar kucing milik customer]
  H --> I{Tambah kucing?}
  I -- Ya --> J[Input profil kucing]
  J --> K[Validasi Customer ID]
  K --> L[Simpan kucing dengan Customer ID]
  L --> H
  I -- Tidak --> M[Pilih satu atau beberapa kucing]
  M --> N([Kembali ke transaksi])
~~~

## 4. Flowchart transaksi gabungan

~~~mermaid
flowchart TD
  A([Mulai transaksi]) --> B[Catat Transaction ID dan kasir]
  B --> C[Pilih customer]
  C --> D[Tampilkan kucing milik customer]
  D --> E[Pilih kucing yang terkait]
  E --> F[Tambah item]
  F --> G{Kategori item}
  G -- Grooming --> H[Pilih layanan grooming aktif]
  G -- Penitipan --> I[Pilih kucing, tanggal, tipe kamar]
  G -- Lainnya --> J[Pilih produk/layanan/ongkos aktif]
  H --> K[Ambil harga dan HPP dari konfigurasi Admin]
  I --> L[Validasi kapasitas dan hitung kalender]
  L --> K
  J --> K
  K --> M[Masukkan kuantitas dan hitung jumlah item]
  M --> N{Tambah item lagi?}
  N -- Ya --> F
  N -- Tidak --> O[Hitung subtotal, diskon, biaya tambahan, total]
  O --> P[Tampilkan preview faktur]
  P --> Q{Konfirmasi?}
  Q -- Tidak --> F
  Q -- Ya --> R[Simpan transaksi dan item secara atomik]
  R --> S[Catat snapshot harga, HPP, dan deskripsi]
  S --> T[Masuk ke pembayaran]
  T --> U([Selesai / kembali ke dashboard])
~~~

Catatan:
- Item umum/produk/ongkos dapat tidak memiliki cat_id.
- Item grooming dan penitipan harus menyimpan relasi kucing bila relevan.
- Item penitipan juga membuat/memperbarui record operasional untuk reservasi, check-in, checkout, kamar, dan kalender.
- Satu transaksi induk memiliki satu nomor dan satu faktur gabungan, meskipun item berasal dari beberapa kategori.

## 5. Flowchart pembayaran, pembatalan, dan refund

~~~mermaid
flowchart TD
  A([Tagihan transaksi]) --> B[Tampilkan total dan total dibayar]
  B --> C[Input pembayaran]
  C --> D[Pilih metode aktif: Cash / Transfer / QRIS]
  D --> E[Validasi nominal dan detail metode]
  E --> F[Simpan payment entry dengan waktu dan user]
  F --> G[Hitung ulang total dibayar dan sisa]
  G --> H{Sisa tagihan = 0?}
  H -- Ya --> I[Status Lunas]
  H -- Tidak --> J[Status DP / Sebagian / Belum Lunas]
  I --> K{Ada tindakan pembatalan/refund?}
  J --> K
  K -- Tidak --> L[Terbitkan/perbarui bukti pembayaran]
  K -- Ya --> M[Kasir ajukan tindakan dan alasan]
  M --> N{Admin menyetujui?}
  N -- Tidak --> L
  N -- Ya --> O[Simpan pembatalan/refund sebagai catatan terpisah dengan approver]
  O --> P[Hitung status dan saldo setelah penyesuaian]
  P --> L
  L --> Q([Selesai])
~~~

Kasir hanya dapat memproses pembatalan/refund setelah persetujuan Admin. Simpan identitas pemohon/pelaksana dan approver, alasan, nominal, waktu, metode/referensi. Jangan menghapus pembayaran awal ketika refund dilakukan.

## 6. Flowchart nota dan pencetakan

~~~mermaid
flowchart TD
  A([Transaksi tersimpan]) --> B[Buat snapshot faktur dari data transaksi]
  B --> C[Preview nota gabungan]
  C --> D{Pilihan pengguna}
  D -- Cetak --> E{Printer tersedia?}
  E -- Ya --> F[Kirim ke printer]
  E -- Tidak --> G[Tampilkan kegagalan dan opsi coba lagi/PDF]
  D -- PDF --> H[Simpan/ekspor PDF]
  D -- Nanti --> I[Simpan status nota untuk cetak ulang]
  F --> J([Selesai])
  G --> J
  H --> J
  I --> J
~~~

Printer tidak menjadi syarat penyimpanan transaksi/pembayaran. Cetak ulang hanya menggunakan snapshot transaksi dan tidak membuat transaksi atau pembayaran baru.

## 7. Algoritma utama (pseudocode)

~~~text
MULAI APLIKASI
  Buka database Room/SQLite lokal.
  Tampilkan login.

LOGIN(username, password)
  Validasi akun lokal dan status aktif.
  Jika gagal: tampilkan kesalahan dan ulangi login.
  Jika berhasil: muat role dan user_id.
  Jika ADMIN: tampilkan dashboard Admin.
  Jika KASIR: tampilkan dashboard Kasir dengan akses terbatas.

KELOLA CUSTOMER
  Cari customer berdasarkan nama/nomor kontak.
  Jika belum ada dan pengguna berhak:
    Input data customer.
    Buat Customer ID unik.
    Simpan customer.

KELOLA KUCING
  Pilih Customer ID.
  Input data kucing.
  Pastikan Customer ID valid.
  Buat Cat ID unik.
  Simpan cat dengan Customer ID.
  Saat customer dipilih, tampilkan seluruh kucing miliknya.

BUAT TRANSAKSI
  Buat Transaction ID dan nomor transaksi unik.
  Simpan user_id kasir/admin pembuat.
  Pilih customer.
  Pilih satu atau beberapa kucing terkait.
  Ulangi sampai pengguna selesai menambah item:
    Pilih kategori: GROOMING / PENITIPAN / LAINNYA.
    Ambil hanya item aktif dari master yang dikelola Admin.
    Ambil harga dan HPP yang berlaku dari konfigurasi Admin.
    Jika PENITIPAN:
      Pilih kucing, jadwal check-in/check-out, dan tipe kamar.
      Validasi kapasitas/ketersediaan.
      Hitung durasi dari timestamp check-in yang dicatat.
      Setiap 24 jam penuh yang telah berlalu dihitung sebagai 1 hari tagihan.
      Jangan gunakan pergantian tanggal kalender sebagai dasar durasi tagihan.
    Masukkan kuantitas.
    Hitung line_total = harga_snapshot * quantity.
    Simpan rincian item sementara.
  Hitung subtotal = jumlah seluruh line_total.
  Tambahkan biaya/ongkos yang dipilih dari master Admin.
  Kurangi diskon yang sah.
  Hitung total transaksi.
  Tampilkan preview faktur.
  Jika dibatalkan: jangan posting transaksi final.
  Jika dikonfirmasi:
    Simpan transaksi, semua item, snapshot harga/HPP,
    relasi customer/kucing, dan identitas pembuat secara atomik.

PEMBAYARAN
  Muat metode pembayaran yang diaktifkan Admin.
  Terima satu atau beberapa pembayaran:
    Input nominal.
    Pilih CASH / TRANSFER / QRIS.
    Validasi metode aktif.
    Catat referensi/detail jika berlaku.
    Simpan payment entry terpisah, waktu, dan user pencatat.
  Hitung total_paid dari payment entries yang sah.
  Hitung outstanding = total - total_paid + penyesuaian yang tercatat.
  Tentukan status: BELUM BAYAR / DP-SEBAGIAN / LUNAS
  sesuai saldo dan aturan status yang ditetapkan.

PEMBATALAN / REFUND
  Input transaksi, alasan, nominal, waktu, dan metode/referensi.
  Validasi kewenangan sesuai kebijakan yang disetujui.
  Simpan sebagai record penyesuaian terpisah.
  Jangan menghapus histori pembayaran.
  Hitung ulang saldo/status dan buat bukti jika diperlukan.

NOTA
  Buat faktur dari snapshot transaksi.
  Tampilkan preview.
  Jika cetak: kirim ke printer lokal yang tersedia.
  Jika printer gagal: transaksi tetap tersimpan; izinkan coba lagi/PDF.
  Jika cetak ulang: gunakan faktur tersimpan, tanpa membuat transaksi baru.

SELESAI
~~~

## 8. Rumus dan aturan data

- line_total = unit_price_snapshot × quantity
- subtotal = SUM(line_total)
- grand_total = subtotal + extra_charges - discounts
- net_paid = SUM(valid payment entries) - SUM(refunds recorded); implementasi harus mencegah refund melebihi dana yang diterima dan mengikuti aturan pembatalan yang disetujui.
- outstanding = grand_total - net_paid, dengan penanganan kelebihan bayar/refund sebagai status tersendiri, bukan saldo negatif tanpa penjelasan.
- Semua nilai uang disimpan sebagai integer rupiah.
- Harga/HPP snapshot disimpan pada saat item dikonfirmasi; perubahan master hanya berlaku untuk transaksi berikutnya.
- Durasi tagihan penitipan dihitung dari timestamp check-in yang dicatat: setiap 24 jam penuh yang telah berlalu dihitung sebagai 1 hari tagihan. Sisa durasi yang belum mencapai 24 jam berikutnya tidak dihitung sebagai satu hari penuh tambahan; kebijakan pembulatan/penagihan sisa tersebut tetap perlu keputusan pemilik.
- Pembayaran dapat terdiri dari DP dan pelunasan, dengan metode yang sama atau berbeda (cash, transfer, QRIS) selama diaktifkan Admin.

## 9. Entitas database yang disarankan

- users: akun, username unik, password hash, role, status.
- customers: identitas customer.
- cats: profil kucing dan customer_id (foreign key).
- services: master layanan dan tarif.
- products: master produk/item lainnya.
- rooms: tipe kamar, tarif, kapasitas.
- transactions: nomor transaksi, customer, pembuat, waktu, total, status.
- transaction_items: transaksi, kategori, cat_id nullable, kode/nama/satuan snapshot, qty, harga/HPP snapshot, subtotal.
- boarding_records: kucing, tanggal, tipe kamar, status reservasi/check-in/checkout.
- payments: transaksi, nominal, metode, referensi, waktu, user pencatat.
- refunds_adjustments: transaksi, nominal, alasan, metode, waktu, user, otorisasi.
- payment_settings: metode aktif dan detail konfigurasi lokal.
- business_settings: identitas usaha dan konfigurasi.
- audit_logs: aktivitas penting dan perubahan yang perlu ditelusuri.
- receipts: nomor/versi faktur dan snapshot/metadata cetak.

## 10. Keputusan terbuka sebelum rumus/otorisasi final
1. Kebijakan pembulatan sisa durasi penitipan yang belum mencapai 24 jam berikutnya.
2. Tarif grooming dan tarif penitipan VIP/Normal yang berlaku saat ini.
3. Rumus rinci upah pekerja dan aturan pembagian/alokasi kucing.
4. Kebijakan penalti/pembatalan atau DP hangus, jika ada.
5. Detail teknis QRIS dan kompatibilitas penggunaan offline/lokal.

Jangan mengarang jawaban atas keputusan terbuka. Semua fitur tetap direncanakan offline-only.


## 11. Perubahan tanggal penitipan setelah pembayaran

~~~mermaid
flowchart TD
  A([Customer meminta perubahan tanggal]) --> B[Validasi transaksi dan jadwal baru]
  B --> C[Hitung ulang biaya berdasarkan check-in baru]
  C --> D[Tampilkan total baru dan selisih pembayaran]
  D --> E[Admin menilai kondisi transaksi]
  E --> F[Admin menetapkan perlakuan kelebihan/kekurangan]
  F --> G[Catat keputusan, alasan, nominal, waktu, dan Admin]
  G --> H[Perbarui jadwal tanpa menghapus histori pembayaran]
~~~

Perlakuan kelebihan pembayaran sepenuhnya ditentukan Admin berdasarkan kondisi transaksi. Tidak ada konversi otomatis menjadi kredit atau refund. Jika diputuskan refund, proses refund tetap mengikuti approval Admin dan dicatat sebagai entri terpisah.

## 12. Aturan HPP grooming
HPP yang dikonfigurasi Admin diterapkan hanya pada jasa grooming. Add-on/treatment tambahan tidak otomatis dikenai HPP grooming.
