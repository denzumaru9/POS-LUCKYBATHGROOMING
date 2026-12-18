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


## Audit tambahan — identitas aktor transaksi POS (2026-12-18)

Basis pemeriksaan tambahan: branch `feature/android-ui-foundation`, commit `532723ae2a7d7619274c86e962c374d3b8ca7125`. Pemeriksaan ini statis; belum menjadi hasil runtime/CI.

### Temuan

- `TransactionRepository.createBill(...)` tidak menerima `AuthenticatedUser` atau callback pemeriksaan sesi aktif. Jalur ini tidak dapat menetapkan aktor pembuat bill dari sesi login pada batas repository.
- `TransactionRepository.addPayment(...)` juga tidak menerima aktor. Pembayaran lanjutan berpotensi tersimpan tanpa `recordedByUserId` yang terisi.
- `checkoutAndCreateBill(...)` pada `BoardingStayRepository` menerima aktor dan mengaudit checkout stay, tetapi pembuatan bill Penitipan diteruskan ke repository transaksi tanpa konteks aktor. Audit checkout stay tidak menggantikan audit pembentukan bill POS.
- Entity pembayaran menyediakan `recordedByUserId` nullable, sehingga skema dapat merekam aktor, tetapi jalur repository saat ini belum memastikan nilainya terisi.

### Risiko / acceptance yang dibutuhkan

- Bill baru harus merekam aktor sesi yang valid dan menolak sesi yang sudah berakhir atau staff nonaktif.
- Pembayaran awal dan lanjutan harus menyimpan ID aktor; audit event harus atomik bersama mutasi pembayaran.
- Checkout penitipan dan bill POS harus tetap satu transaksi Room: jika validasi aktor, checkout, audit, atau pembuatan bill gagal, seluruh perubahan terkait harus rollback.
- Uji peran Kasir/Admin/Creator sesuai aturan, sesi logout/kedaluwarsa, staff nonaktif, pembayaran parsial multi-kasir, serta kegagalan atomik/rollback.
- Jangan menganggap dokumentasi atau JVM test yang belum dijalankan sebagai bukti acceptance. Perubahan ini memerlukan implementasi dan CI baru, lalu uji alur pada perangkat.

### Status

- [x] Gap teridentifikasi melalui source review.
- [x] Temuan dan acceptance criteria didokumentasikan.
- [ ] Implementasi actor/session enforcement dan audit transaksi.
- [ ] JVM tests dijalankan pada commit perubahan.
- [ ] APK/device acceptance.


## Audit tambahan — pencatatan aktor customer dan kucing (2026-12-18)

### Temuan source review

- `CustomerCatRepository.addCustomer(...)` dan `addCat(...)` tidak menerima aktor login atau validator sesi; keduanya menulis langsung melalui `CustomerCatDao`.
- Validasi nama customer/kucing dan relasi customer-kucing sudah ada, tetapi belum mengikat operasi tambah master data pada sesi pengguna yang sah.
- `CustomerCatDao.insertCustomer(...)` dan `insertCat(...)` adalah operasi insert langsung tanpa audit event atau actor ID.
- UI dapat membatasi tampilan berdasarkan role, tetapi repository/DAO tanpa actor check tidak menjadi enforcement boundary yang kuat jika dipanggil dari jalur lain.

### Kriteria acceptance

- Tambah customer dan kucing harus menerima aktor sesi aktif; sesi tidak valid/nonaktif ditolak di repository.
- Role policy (Kasir boleh tambah customer/kucing; role lain mengikuti matriks akses resmi) harus diperiksa pada jalur domain/repository, bukan hanya UI.
- Mutasi data dan audit actor/action/target/timestamp harus atomik; kegagalan audit tidak boleh meninggalkan insert tanpa jejak.
- Regression test meliputi actor valid, sesi logout/invalid, user nonaktif, role tidak diizinkan, dan rollback ketika audit gagal.

### Status

- [x] Gap ditemukan melalui source review.
- [x] Kriteria acceptance dicatat.
- [ ] Implementasi enforcement aktor dan audit master data.
- [ ] JVM CI pada commit implementasi.
- [ ] Acceptance test perangkat.


## Audit tambahan — konsistensi validasi sesi AuthRepository (2026-12-18)

### Temuan source review

- `AuthRepository.isCurrentSession(actor)` memeriksa identitas objek sesi (`activeSession === actor`), sehingga sesi hasil login yang tepat dapat dibedakan dari objek `AuthenticatedUser` yang dibuat ulang.
- Namun `requireManager(actor)` saat ini hanya memeriksa keberadaan akun, status aktif, role tersimpan yang sama dengan role pada objek, dan role Admin/Creator. Fungsi tersebut tidak memanggil `isCurrentSession(actor)`.
- Jalur `listStaff`, `createStaff`, dan `setUserActive` menggunakan `requireManager`; karena itu pemeriksaan sesi aktif yang ketat belum konsisten pada jalur pengelolaan akun.
- `changePassword` memvalidasi akun aktif dan role serta meminta kata sandi saat ini, tetapi tidak memeriksa identitas objek sesi aktif secara langsung. Password re-auth membantu, tetapi tidak menggantikan aturan sesi konsisten yang diharapkan.

### Kriteria acceptance

- Semua operasi yang memerlukan sesi harus menggunakan validator sesi yang sama dan menolak objek sesi rekonstruksi, logout, serta akun nonaktif.
- Operasi manager harus mengecek role dari data tersimpan dan sesi aktif, bukan mempercayai role dari data caller saja.
- Tambahkan regression tests untuk objek `AuthenticatedUser` yang dibuat ulang dengan ID/role sama, sesi setelah logout, akun yang dinonaktifkan, dan role berubah.
- Jangan ubah auth/session enforcement secara massal tanpa review migrasi API pemanggil dan approval perubahan keamanan spesifik.

### Status

- [x] Ketidakkonsistenan ditemukan melalui source review.
- [x] Kriteria acceptance dicatat.
- [ ] Implementasi dan regression tests setelah review/approval keamanan.
- [ ] JVM CI pada commit implementasi.
- [ ] Acceptance test perangkat.
