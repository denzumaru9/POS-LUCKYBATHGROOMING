# Aturan Kerja — POS Luckybathgrooming

## 1. Sumber kebenaran
1. Workbook `RINCIAN LAPORAN JUNI.xlsx` adalah sumber proses bisnis awal.
2. Enam lembar: ORDER GROOMING, ORDER PENITIPAN, RINCIAN KEUANGAN, HARIAN, KALENDER JADWAL, UPAH KERJA PENITIPAN.
3. Bedakan fakta workbook, keputusan pemilik, rekomendasi teknis, dan hal yang belum diketahui.
4. Jangan mengarang tarif atau menganggap angka historis masih berlaku.
5. Jika formula/angka bertentangan, catat konflik dan minta keputusan.

## 2. Ketentuan bisnis yang diputuskan
- Grooming: HPP 30%, income 70%.
- Penitipan: tarif berbeda menurut tipe kamar VIP/Normal.
- Operasional aplikasi: offline-only.
- Harga layanan workbook hanya referensi historis dan harus dapat dikonfigurasi.
- Tarif pekerja Rp5.000/ekor adalah referensi workbook, belum dianggap tarif aktif.

## 3. Arsitektur
1. Fungsi utama harus berjalan tanpa internet.
2. Jangan menambah server/cloud/sinkronisasi online tanpa persetujuan.
3. Database utama lokal menggunakan Room/SQLite.
4. Backup lokal dan restore wajib tersedia.
5. Jangan menyimpan transaksi hanya di memori.
6. Nilai uang disimpan sebagai integer rupiah.
7. Tanggal/waktu ditangani konsisten.
8. Perhitungan bisnis berada di domain layer, bukan tersebar di UI.

## 4. Integritas data dan keuangan
1. Nomor transaksi unik.
2. Penyimpanan transaksi, detail, dan pembayaran harus atomik.
3. Pembayaran parsial memiliki riwayat.
4. Hindari pencatatan ganda antara transaksi dan buku kas.
5. Jangan menghapus transaksi keuangan terposting tanpa jejak; gunakan reversal dan audit log.
6. Rumus diuji dengan nilai normal, batas, dan kosong.
7. Tampilkan total, sudah dibayar, dan sisa secara terpisah.

## 5. Keamanan dan privasi
1. Terapkan autentikasi lokal dan hak akses.
2. Jangan menaruh kredensial/token/data sensitif di repository.
3. Jangan mengumpulkan data pribadi berlebihan.
4. Backup dapat dipulihkan.
5. Penghapusan, pembatalan, restore, dan koreksi keuangan meminta konfirmasi.

## 6. Aturan pengerjaan asisten
1. Dahulukan blocker, dependensi, integritas database, rumus keuangan, dan acceptance criteria.
2. Kerjakan tugas independen paralel bila aman.
3. Jangan mengulang pemeriksaan yang masih valid.
4. Setelah satu tugas selesai, evaluasi pekerjaan aman berikutnya.
5. Jangan klaim implementasi, pengujian, commit, atau push berhasil tanpa bukti.
6. Laporkan blocker, dampak, dan langkah yang diperlukan.
7. Hindari perluasan scope dan kosmetik yang tidak mendukung tahap aktif.
8. Perubahan kode disertai pengujian relevan.
9. Jangan ubah aturan bisnis tanpa persetujuan pemilik.
10. Jangan lakukan tindakan berbayar, publikasi, distribusi APK, atau penghapusan data tanpa persetujuan eksplisit.

## 7. Definition of Done
Implementasi sesuai spesifikasi, pengujian relevan lulus, blocker kritis dilaporkan, dokumentasi diperbarui, perubahan tercatat di Git, dan status verifikasi dilaporkan.

## 8. Kebijakan offline
Offline-only berarti operasional tidak mengandalkan internet. Backup lokal bukan backup cloud; backup pada perangkat yang sama tetap berisiko jika perangkat hilang/rusak.
