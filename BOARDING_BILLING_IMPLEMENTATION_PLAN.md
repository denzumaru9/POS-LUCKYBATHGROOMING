# Rencana Integrasi Billing Penitipan

Status: domain + Room + atomic checkout-to-POS-bill integration and first Compose boarding workflow implemented; CI and device acceptance are pending.

## Tujuan

Menghubungkan master tarif VIP/Normal lokal Room ke alur penitipan dari check-in sampai checkout, lalu menghasilkan rincian tagihan yang bisa dimasukkan ke bill POS. Tarif harus disnapshot agar perubahan master tidak mengubah transaksi/stay yang sudah berjalan atau selesai.

## Aturan bisnis yang menjadi acuan

- Tarif VIP dan Normal per hari dikonfigurasi Admin/Creator; nilai 0 berarti belum diatur dan transaksi tidak boleh diam-diam memakai tarif default.
- Durasi dihitung dari timestamp check-in sampai checkout.
- Satu hari dihitung per 24 jam penuh; sisa durasi minimal 6 jam menambah satu hari tagihan. Sisa di bawah 6 jam tidak menambah hari.
- Penitipan harus terkait customer dan kucing yang terdaftar milik customer tersebut.
- Jangan mengasumsikan tarif, metode rounding, diskon, atau kebijakan perubahan kelas VIP/Normal selama stay; keputusan bisnis yang belum tersedia harus ditandai sebagai blocker, bukan ditebak.
- Perubahan master tarif hanya berlaku untuk stay/transaksi baru, bukan mengubah snapshot stay lama.
- Operasi sensitif wajib memeriksa sesi aktif dan role di lapisan repository/DAO; mutasi serta audit harus atomik.

## Rancangan domain dan alur

1. Check-in membuat record stay dengan customerId/catId, kategori VIP/Normal, timestamp check-in, status aktif, dan snapshot tarif harian yang berlaku saat check-in.
2. Validasi bahwa tarif kelas yang dipilih sudah dikonfigurasi (> 0), customer dan kucing aktif/valid, dan kucing terkait customer.
3. Checkout menetapkan timestamp checkout; hitung elapsed duration secara konsisten, jumlah hari tagihan berdasarkan aturan 24 jam + ambang sisa 6 jam, dan total = hari tagihan × snapshot tarif harian.
4. Simpan timestamp checkout, durasi, jumlah hari, tarif harian snapshot, total snapshot, dan referensi bill/line jika bill dibuat. Stay yang sudah checkout tidak boleh dihitung ulang memakai tarif master terkini.
5. Integrasikan sebagai line Penitipan dalam bill gabungan POS, pertahankan snapshot nama customer/kucing dan referensi stay untuk audit serta penelusuran.
6. Semua operasi check-in/checkout/billing dan audit ditulis atomik. Cegah checkout ganda, stay aktif ganda untuk cat yang sama jika aturan bisnis mengharuskan satu stay aktif, dan tagihan duplikat akibat retry.

## Tes minimum sebelum fitur dinyatakan terhubung

- Tarif 0/unconfigured memblokir check-in dengan pesan yang jelas.
- VIP dan Normal mengambil tarif yang benar dan menyimpan snapshot.
- Durasi 24 jam, 24 jam + 5 jam 59 menit, dan 24 jam + 6 jam menghasilkan jumlah hari sesuai aturan.
- Perubahan master setelah check-in tidak mengubah snapshot stay.
- Kucing milik customer lain ditolak.
- Sesi invalid, kasir tanpa hak konfigurasi, atau Admin nonaktif tidak dapat mengubah master tarif.
- Checkout ganda dan retry tidak membuat bill/line duplikat.
- Check-in/checkout, bill dan audit rollback bersama saat terjadi kegagalan.
- Upgrade Room dari versi lama mempertahankan transaksi legacy dan data customer/kucing.
- CI JVM tests lulus; APK/runtime/device acceptance dicatat terpisah sebagai checkpoint manual.

## Status saat ini

Master tarif Room v11 dan screen Admin/Creator sudah ada. CI #274 sukses pada commit `b1d591c626b6259e7bf66ded65a5502deffd8c4d`; JVM unit tests lulus, sedangkan build APK dan upload artifact dilewati sesuai workflow manual checkpoint. Kalkulator durasi billable murni telah ditambahkan pada `app/src/main/java/com/luckybathgrooming/pos/domain/BoardingDurationCalculator.kt` dengan test ambang 24 jam/6 jam, timestamp invalid, dan checkout non-positif. Commit kalkulator `9bb599dc94ff2737764267f6acdad8c9015b3e96`; commit test `2d58b3d0e42200c267f4a8ba3fb53789b00b2e73`. Fitur ini belum terhubung ke check-in, checkout, stay snapshot, Room, atau bill POS; test baru belum dijalankan CI. Minimum billing day untuk stay di bawah 6 jam belum ditentukan, sehingga kalkulator tidak mengasumsikan tarif minimum.


## Checkpoint implementasi berikutnya — Room stay persistence (2026-12-18)
- Added `BoardingStayEntity` untuk record stay per kucing: customer/cat relation, VIP/Normal class, check-in timestamp, snapshot tarif harian, status, checkout timestamp, snapshot hari/total, actor IDs, dan optional transaction reference.
- Added `BoardingStayDao` untuk observe/read, active stay lookup, insert, checkout hanya sekali (guard `status=ACTIVE`), dan bill-link satu kali (guard transactionId masih null). DAO ini fondasi persistence; operasi belum boleh dipakai UI secara langsung sebagai alur bisnis sebelum repository/domain authorization dan audit atomik diselesaikan.
- Room schema dinaikkan v11→v12 melalui `MIGRATION_11_12`; data lama tidak diubah, index/FK untuk customer, cat, transaksi ditambahkan. `PosDatabase` mengekspos DAO dan migrasi legacy test chain diperpanjang.
- Added `BoardingStayDaoRoomTest` untuk snapshot, checkout ganda ditolak, bill link retry ditolak, active status, dan FK customer/cat. Test belum terverifikasi CI sampai workflow selesai.
- Belum selesai: authorized check-in/check-out repository, validasi kelas/rate dan kepemilikan cat, audit transaksi atomik, linking line Penitipan ke bill existing, UI check-in/checkout, test migration dan end-to-end retry/rollback. Tarif dan formula duration tidak diubah/dianggap sudah lengkap.
- Commit batch: `98a2f081` entity, `39b2c1cc` DAO, `01168999` migration v12, `4997df1b` database DAO exposure, `5b7430e1` Room tests, `34a0f198` legacy migration test chain.

### Lanjutan batch — repository check-in/checkout
- Added `BoardingStayRepository` dan wired di `PosAppContainer`: check-in memvalidasi sesi, customer/kucing terdaftar dan hubungan owner, kelas VIP/Normal, tarif > 0, timestamp, serta mencegah stay aktif ganda. Tarif disimpan sebagai snapshot.
- Checkout memakai `BoardingDurationCalculator`, total dihitung dengan `Math.multiplyExact(days, savedRate)`, dan checkout hanya berhasil sekali. DAO memeriksa akun aktif dan menulis mutasi + audit dalam Room transaction; percobaan denied juga tercatat.
- `BoardingStayRepositoryRoomTest` mencakup rate snapshot, duplicate active check-in, ownership/rate missing, invalid session, checkout repeat, total/duration dan audit. `BoardingStayDaoRoomTest` fixture diperbaiki ke named args untuk entity.
- Belum ada UI check-in/checkout dan checkout quote belum membuat atau menautkan POS bill. Itu tetap jalur kritis berikutnya; jangan tampilkan checkout stay sebagai transaksi pelanggan yang sudah ditagih.
- Commit repo/wiring/tests: `1d9a6ea` DAO auth/audit, `a8d52f6` repository, `5a0cf61` container wiring, `1403975` repository tests, `01ed00d` test fixture fix.
- CI untuk commit test terakhir sedang antre/pending; hasil belum dinyatakan sukses. APK build dan perangkat belum diuji.


### Checkpoint — checkout menghasilkan tagihan POS (2026-12-18)
- Implementasi repository `checkoutAndCreateBill` menggabungkan checkout, pembuatan bill POS unpaid dengan satu line Penitipan, dan penautan transactionId ke stay dalam Room transaction; jika billing/link gagal, operasi dibatalkan bersama.
- CI GitHub Actions run `50228575933` sukses pada commit `2d1416208f1cf364ee925892ada9f1589437e96b` (JVM tests). APK build dan uji perangkat tidak termasuk checkpoint ini.
- Test mencakup nilai quote dan bill, status UNPAID, line Penitipan terhubung ke kucing, referensi bill pada stay, serta retry checkout ditolak.
- Perbaikan test lanjutan commit `b1c438853dff7cb08c5441b1a674aab55d3975c6` mengganti assertion dummy jumlah transaksi dengan pembacaan Flow Room nyata sebelum/sesudah retry untuk membuktikan tidak ada bill duplikat; CI untuk commit tersebut sedang berjalan.
- Masih tersisa: UI check-in/active stays/checkout/history, integration UI wiring, validasi rollback/audit failure cases, dan APK/device acceptance. Belum merge ke main.


### Checkpoint — Compose boarding workflow (2026-12-18)
- Added `BoardingStayScreen.kt`: customer and cat selection, VIP/Normal check-in, active-stay listing, checkout action that calls atomic checkout→POS bill repository, and stay history with saved rate/duration/total/bill ID.
- Wired screen into the existing Lainnya navigation for Admin/Creator and Kasir. Kasir sees the boarding operation entry only; Admin/Creator also retain tariff settings and other admin modules.
- Strengthened retry test to read the Room transaction Flow before/after duplicate checkout and assert bill count remains one. Commit `b1c4388`.
- UI commits: `cdbde1e` screen and `7faa9c8` MainActivity navigation wiring. GitHub Actions for these commits is pending; compile/runtime correctness is not yet confirmed. APK and physical device acceptance remain deferred.
- UI note: current stay card displays customer/cat IDs instead of joined names; polish can follow after CI and functional path review. Checkout creates unpaid bill; payment still occurs in the existing POS transaction screen.
