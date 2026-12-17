# Audit Implementasi — Fondasi Transaksi Android

Tanggal audit: 2026-12-17
Branch: `feature/android-ui-foundation`
Ruang lingkup: pemeriksaan read-only atas MainActivity, TransactionRepository, TransactionDao, Room entities, dan PosDatabase. Tidak ada perubahan kode bisnis pada audit ini.

## Yang sudah terverifikasi di kode

- Customer dan kucing disimpan di Room; relasi kucing ke customer menggunakan foreign key.
- Bill memiliki header, baris item, dan pembayaran awal yang disimpan dalam satu operasi DAO beranotasi `@Transaction`.
- Validasi bill: tidak boleh kosong; nama item harus diisi; qty positif; harga tidak negatif; nilai subtotal baris dan total bill harus cocok; pembayaran awal tidak boleh melampaui total.
- Item Grooming/Penitipan diwajibkan terkait kucing. Cat ID juga diperiksa agar milik customer bill tersebut.
- Pembayaran lanjutan menggunakan operasi atomik; total pembayaran diverifikasi agar tidak melewati tagihan, lalu status transaksi diperbarui.
- Snapshot customer, nama item, harga, kuantitas, total baris, dan nama kucing dicatat pada transaksi.
- Room database versi 2 menyediakan migrasi 1→2 serta indeks dan foreign key untuk tabel transaksi, baris, dan pembayaran.
- Build GitHub Actions #38 sukses dan menghasilkan artifact debug APK sekitar 17.9 MB. Ini membuktikan build, bukan uji penerimaan runtime di perangkat.

## Gap dan risiko yang perlu ditangani sebelum rilis

1. **Autentikasi dan role belum diimplementasikan.** UI saat ini langsung membuka aplikasi tanpa login; Admin/Kasir dan otorisasi belum ditegakkan. Ini gap keamanan kritis, bukan sekadar UI.
2. **Harga transaksi masih bisa diketik manual oleh UI.** Belum ada master item/harga Admin yang menjadi sumber harga resmi dan membatasi Kasir memilih item aktif.
3. **Atribusi pengguna belum tersambung.** Entity pembayaran memiliki `recordedByUserId` nullable, tetapi alur transaksi/pembayaran belum mengisinya dengan akun aktif.
4. **Modul operasional lain masih placeholder:** kalender/okupansi, stok, absensi/upah, pengeluaran, laporan, dan pengaturan Admin.
5. **Acceptance test belum dibuktikan.** Build sukses tidak membuktikan transaksi gabungan, pembayaran bertahap, migrasi DB, restore, dan alur offline berjalan pada perangkat. Test runtime/unit perlu dijadwalkan dan hasilnya dicatat sebelum rilis.
6. **Skema dan aturan bisnis yang lebih luas belum tersedia pada fondasi saat ini:** HPP snapshot, refund/cancel dengan approval Admin, audit log, stok per product_id, upah harian/carry-forward, alokasi biaya penjemputan, dan ledger keuangan.

## Urutan tindak lanjut yang disarankan

- Lanjutkan implementasi tahap sesuai roadmap dan jangan menganggap placeholder sebagai fitur selesai.
- Login/role, hash password, lockout, pemulihan Admin, dan audit trail harus dirancang sebagai satu jalur keamanan yang konsisten sebelum fitur sensitif dibuka.
- Integrasikan master item dan harga Admin sebelum penggunaan Kasir di lingkungan nyata.
- Tambahkan pengujian DAO/repository dan migrasi; jalankan acceptance test di akhir pada perangkat target.
- Hindari mengubah transaksi historis saat harga atau konfigurasi Admin berubah; pertahankan snapshot.

Audit ini hanya mencatat gap yang ditemukan; tidak mengubah atau melemahkan kontrol keamanan.
