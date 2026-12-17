# Aturan Kerja Proyek — LuckyPet POS

Tanggal pembaruan: 2026-12-17
Repositori: `denzumaru9/POS-LUCKYBATHGROOMING`
Dokumen ini merangkum aturan pengerjaan lintas-fase. Detail bisnis dan acceptance tetap bersumber pada dokumen acuan yang disebut di bawah.

## Identitas dan batas proyek
- Nama produk: LuckyPet POS.
- Aplikasi Android native Kotlin/Jetpack Compose, operasional offline-only, database lokal Room/SQLite.
- Tidak menambahkan server, cloud, sinkronisasi online, atau permission jaringan tanpa keputusan eksplisit pemilik.
- Saat instruksi menyebut POS/LuckyPet POS, kerjakan repositori ini saja; jangan mencampur AIComp/ENCEP.

## Sumber kebenaran
- Aturan bisnis: `RULES.md` dan `BUSINESS_RULES_PENDING.md`.
- Roadmap dan acceptance: `ROADMAP.md`.
- Flow dan perilaku: `SYSTEM_FLOW.md`.
- Peta layar, pemilik file, entry point, status UI: `UI_IMPLEMENTATION_MAP.md`.
- Pencegahan UI duplikat dan kontrak UI: `UI_STAGE_IMPLEMENTATION_RULES.md`.
- Strategi build/CI: `BUILD_EFFICIENCY.md` dan `DEVELOPMENT_ACCELERATION.md`.
- Dokumen keamanan: `SECURITY_MODEL.md`.
- Bila dokumen bertentangan, jangan memilih diam-diam. Identifikasi konflik, gunakan keputusan bisnis terbaru yang eksplisit dari pemilik, dan tahan implementasi yang belum jelas.

## Perintah proyek
- `P/p`: lanjutkan pekerjaan nyata pada repo; fokus jalur kritis, integrasi, blocker, bug, CI, tes, dan acceptance.
- `S/s`: periksa status CI terbaru.
- `G/g`: laporan rinci fase aktif dengan progres, file/fitur, tes, CI/commit, blocker, acceptance, dan langkah berikutnya.
- `F/f`: tampilkan grafik roadmap resmi dengan fase dan status yang ada di `ROADMAP.md`.
- `R/r`: tampilkan roadmap.
- `C/c`: tampilkan daftar perintah dan aturan.
- `L/l`: audit saja; tidak mengubah file, kode, branch, atau repo.
- Perintah kerja umum tidak memberi izin merge, release, deploy, tindakan destruktif, perubahan keamanan kritis, atau biaya berbayar.

## Alur aman sebelum mengubah repo
1. Periksa branch aktif/target, PR, HEAD SHA, status dan hasil CI terbaru, serta perubahan yang belum tervalidasi.
2. Baca peta UI dan dokumen terkait fase; cari screen, navigation, component, entity, DAO, repository, use case, migration, dan test yang sudah ada.
3. Tentukan file owner dan batch perubahan. Hindari dua pekerjaan menulis file/API/schema yang sama secara paralel.
4. Untuk file yang saling bergantung, lakukan berurutan. Perubahan file berbeda boleh paralel hanya jika dependensi dan risiko sudah diperiksa.
5. Ambil versi file/branch terkini sebelum update; jangan menimpa commit baru atau isi yang berubah di antara audit dan penulisan.
6. Setelah commit, catat SHA, file yang berubah, alasan, test, dan CI run. Jangan menyebut CI lulus sebelum hasil sukses cocok dengan HEAD yang diperiksa.

## Pencegahan file dan fitur tumpang tindih
- `UI_IMPLEMENTATION_MAP.md` adalah indeks utama layar/entry point; perbarui setelah perubahan layar.
- Tambah atau perluas screen/hub existing; jangan membuat hub, navigasi, bill, transaksi, form, atau repository kedua untuk fungsi yang sama.
- `PendingStagesScreen.kt` adalah hub draft tahap 4 dan 6–12; `PendingStageDraftScreen.kt` memuat draft UI; Tahap 5 tetap menggunakan alur transaksi existing.
- `PosAppContainer.kt` adalah composition root lokal; jangan membuat database/repository/auth container kedua tanpa alasan arsitektural yang diuji.
- Draft UI harus jelas bertanda “Rancangan UI — belum terhubung”; tidak boleh menyimulasikan persistence, perhitungan bisnis, approval, refund, backup/restore, export, atau cetak sebagai fungsi operasional.
- Aksi operasional hanya boleh diaktifkan setelah role enforcement, validasi domain, persistence aman/atomik, audit yang relevan, error handling, dan test tersedia.
- Setiap batch harus menyatakan file yang disentuh, area yang sengaja tidak disentuh, dependensi, risiko overlap, serta status implementasi/validasi.

## Aturan bisnis dan kualitas
- Jangan mengarang atau mengubah aturan bisnis, tarif, rumus, atau hak akses.
- Pertahankan transaksi gabungan, snapshot historis, relasi customer-kucing, pembayaran parsial, approval Admin untuk cancel/refund, audit append-only, tarif penitipan, upah tetap dan saldo kekurangan carry-forward, serta aturan pickup/HPP yang sudah ditetapkan di dokumen bisnis.
- Room adalah sumber data operasional lokal; aplikasi tetap dapat digunakan tanpa internet.
- Tes tidak boleh dilemahkan atau dilewati untuk mempercepat pekerjaan.
- Docs-only: tidak perlu JVM test. UI/resource-only: review diff dan pemeriksaan relevan. Logic kecil: tes terfokus. Batch logic/security/database koheren: seluruh suite JVM dan tes migration/integrasi terkait. Milestone: APK checkpoint bila perlu runtime/device. Pra-rilis: full tests, release APK, dan acceptance perangkat.
- Jangan build APK penuh pada setiap edit kecil; kelompokkan perubahan dan gunakan checkpoint. Optimasi waktu tidak boleh menghapus quality gate.
- CI sukses tidak otomatis berarti APK berhasil, UI runtime benar, offline acceptance lulus, atau perangkat kompatibel.

## Batas tindakan
- Tidak merge PR, release, deploy, mengubah branch protection/secret, menghapus data, menulis ulang history, atau mengaktifkan infrastruktur berbayar tanpa persetujuan eksplisit.
- Tidak menggunakan TinyFish WebView/browser controller untuk proyek ini.
- Jika kemungkinan bentrok ditemukan, hentikan penulisan pada file terkait, audit keadaan terbaru, laporkan konflik dan rencana konsolidasi terlebih dahulu.

## Status dan laporan
- Status fase hanya boleh berubah berdasarkan implementasi dan bukti acceptance, bukan keberadaan draft UI.
- Laporan harus membedakan: dibuat, terhubung, diuji, CI terverifikasi, APK dibangun, dan acceptance perangkat selesai.
- Catat commit SHA dan URL CI/PR jika tersedia; pending/in-progress bukan success.
