# Audit Transaksi dan Acceptance Checklist

Tanggal audit: 2026-12-17  
Branch audit: `feature/android-ui-foundation`  
Basis kode: commit `95248fbe98c895f3a554714ad753b0071a92a541`

> Dokumen ini merupakan audit statis terhadap kode, bukan bukti pengujian runtime atau acceptance test.

## Perilaku yang ditemukan di kode

- `TransactionRepository.createBill()` menolak customer yang tidak ada, bill tanpa item, nama item kosong, kuantitas nol/negatif, harga negatif, dan item Grooming/Penitipan tanpa relasi kucing.
- Jika item terhubung ke kucing, kucing harus benar-benar terdaftar pada customer bill.
- Total dihitung dengan `Math.multiplyExact` dan `Math.addExact` sehingga overflow aritmetika akan melempar error, bukan diam-diam menghasilkan nilai salah.
- Pembayaran awal boleh nol (UNPAID), sebagian (PARTIAL), atau tepat total (PAID); nilai negatif atau melebihi subtotal ditolak.
- Bill, baris item, dan pembayaran awal disimpan melalui DAO `@Transaction` agar operasi penyimpanan keseluruhan atomik.
- Pembayaran lanjutan menolak nominal <= 0, transaksi yang tidak ada, dan jumlah kumulatif di atas total bill; status diperbarui dalam operasi database yang sama.
- Nama customer, telepon customer, nama item, dan nama kucing disimpan sebagai snapshot pada bill/item untuk menjaga rincian historis saat master data berubah.
- Perubahan customer di UI mereset draft transaksi dan informasi pembayaran agar draft tidak tertaut ke customer yang salah.

## Acceptance checklist — belum dieksekusi

### Bill dan item
- [ ] Bill dapat memuat kombinasi Grooming, Penitipan, Produk, dan Lainnya dalam satu transaksi.
- [ ] Customer dengan beberapa kucing dapat memilih kucing berbeda untuk item terkait.
- [ ] Item Grooming/Penitipan wajib terhubung ke kucing customer yang sama.
- [ ] Produk/Lainnya tanpa relasi kucing dapat disimpan.
- [ ] Bill tanpa item, item kosong, qty <= 0, dan harga < 0 ditolak.
- [ ] Total bill dan subtotal konsisten dengan seluruh snapshot item.
- [ ] Kegagalan insert salah satu bagian tidak meninggalkan header/item/payment parsial.
- [ ] Ganti customer saat draft berisi item atau pembayaran: draft lama dibersihkan dan UI memberi penjelasan.

### Pembayaran dan saldo
- [ ] Pembayaran awal 0 menghasilkan UNPAID dan tidak membuat payment record.
- [ ] Pembayaran awal kurang dari total menghasilkan PARTIAL.
- [ ] Pembayaran awal sama dengan total menghasilkan PAID.
- [ ] Pembayaran awal melebihi total atau bernilai negatif ditolak.
- [ ] Pembayaran lanjutan harus > 0 dan tidak boleh melampaui sisa bill.
- [ ] Beberapa pembayaran parsial menghasilkan total terbayar dan status yang benar.
- [ ] Status PAID hanya saat jumlah pembayaran sama dengan total tagihan.
- [ ] Tanggal penerimaan setiap pembayaran dipakai sebagai tanggal pengakuan pendapatan pada laporan.
- [ ] Riwayat metode/reference pembayaran tetap tersimpan.
- [ ] Perhitungan nominal besar dan overflow ditolak dengan aman.

### Integrasi aturan bisnis — perlu modul/validasi berikutnya
- [ ] HPP grooming dari konfigurasi Admin dan snapshot historis; tidak berlaku untuk add-on.
- [ ] Boarding check-in/out dan hitungan durasi 24 jam sejak waktu check-in.
- [ ] Tarif VIP/Normal dan harga snapshot pada bill.
- [ ] Biaya pickup Rp15.000 per bill, hanya bagi pekerja yang melakukan pickup, termasuk pembagian jika bersama.
- [ ] Pendapatan diakui saat pembayaran diterima, termasuk pembayaran parsial.
- [ ] Saldo kekurangan setelah upah harian tetap dicatat sebagai saldo berjalan/carry-forward.
- [ ] Pembatalan/refund memerlukan approval Admin dan menyimpan jejak audit lengkap.

## Catatan risiko untuk tahap berikutnya

- Acceptance checklist di atas belum dijalankan pada emulator/perangkat; CI build sukses tidak menggantikan pengujian perilaku.
- Modul laporan belum boleh mengasumsikan total bill sebagai pendapatan diterima; harus memakai payment records dan tanggal penerimaan.
- Alur refund/cancel, otorisasi Admin/Kasir, serta pengaturan harga/HPP bersifat security/financial-critical dan perlu persetujuan spesifik sebelum implementasi perubahan.
- Hindari hardcode tarif historis workbook sebagai tarif operasional terkini.
