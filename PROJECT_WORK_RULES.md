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


## Perintah pemilik — percepat penyelesaian proyek dengan inisiatif maksimal (2026-12-18)

Instruksi permanen untuk setiap perintah kerja P/p dan seluruh pengerjaan LuckyPet POS:
- Lakukan yang terbaik yang dapat dilakukan secara nyata untuk mempercepat proyek sampai selesai; jangan berhenti pada saran, rencana, audit, atau laporan jika implementasi aman dapat langsung dikerjakan.
- Gunakan seluruh kemampuan dan tool yang tersedia serta relevan, termasuk GitHub connector, GitHub Actions/CI, plugin yang sudah terhubung, skill engineering, analisis repository, dan otomatisasi yang sah. Cari plugin/tool tambahan bila benar-benar membantu; koneksi/instalasi plugin tetap memerlukan tindakan/izin pengguna.
- Prioritaskan jalur kritis dan fitur operasional yang belum selesai; pecahkan blocker, tutup celah integrasi, perbaiki bug, lengkapi tes, dan terus lanjutkan pekerjaan independen yang aman tanpa menunggu laporan/perintah baru.
- Kerjakan tugas independen secara paralel jika tidak saling menulis file, API, atau skema yang sama. Untuk dependensi yang beririsan, urutkan implementasi, gunakan batch koheren, dan lakukan konsolidasi agar tidak terjadi konflik atau duplikasi.
- Sebelum coding, cek branch/HEAD, CI, dokumentasi aturan bisnis dan acceptance, serta implementasi existing. Gunakan kembali screen, repository, komponen, database, dan alur yang ada; hindari membuat fitur/arsitektur duplikat.
- Pilih langkah tercepat yang tetap dapat dipelihara: perubahan terfokus, reuse, tes terarah, cache CI/build, dan checkpoint yang bermakna. Jangan jalankan APK penuh untuk setiap edit kecil; jalankan tes yang tepat selama pengerjaan, full JVM suite dan integrasi pada batch/milestone, serta build APK dan acceptance perangkat pada checkpoint yang sesuai.
- Kecepatan tidak boleh dicapai dengan mengarang aturan bisnis, mengurangi coverage tes, mematikan quality gate, menyembunyikan kegagalan, menandai fitur draft sebagai operasional, atau mengklaim verifikasi yang belum terjadi.
- Setelah setiap batch, laporkan ringkas perubahan konkret, file utama, commit SHA, tes/CI yang benar-benar dijalankan dan hasilnya, batas yang belum diverifikasi, blocker, serta langkah jalur kritis berikutnya. Perbarui roadmap/dokumen progres yang relevan.
- Terus kerjakan ruang lingkup aman yang tersisa; berhenti hanya saat ada blocker nyata, konflik aturan/data, kebutuhan keputusan pemilik, atau tindakan yang memerlukan approval khusus.
- Batas approval tetap berlaku: jangan merge, release, deploy, melakukan tindakan destruktif/keamanan kritis, menambah layanan berbayar, atau mengubah arsitektur offline-only tanpa izin eksplisit. Jangan gunakan TinyFish WebView/browser controller.


## Enforcement batch push — local Git hook

- Setiap workspace Codespaces/local Git harus menjalankan `bash scripts/install-batch-hooks.sh` satu kali untuk memasang hook `.git/hooks/pre-push`.
- `bash scripts/push-batch.sh` otomatis memasang/memeriksa hook sebelum push; hook juga memblokir push langsung satu commit normal agar aturan tidak hanya berupa dokumentasi.
- Hook menolak detached HEAD/main/master, branch tanpa upstream, dan batch <2 commit. Hotfix/checkpoint satu commit memerlukan `ALLOW_SINGLE_COMMIT_PUSH=1` dan alasan dicatat di laporan batch.
- Hook lokal tidak disimpan GitHub; Codespaces baru perlu pemasangan awal. Jangan klaim hook aktif di workspace sebelum installer dijalankan atau push-batch helper dipakai.


## Verifikasi guard batch
- `scripts/test-batch-push-guard.sh` adalah test integrasi lokal untuk pre-push hook: blokir satu commit normal, izinkan exception eksplisit, dan terima batch ≥2 commit.
- Jalankan `bash scripts/test-batch-push-guard.sh` di Codespaces; script menggunakan remote bare temporary dan membersihkan direktori uji saat selesai. Belum ada bukti eksekusi test harness sampai benar-benar dijalankan.


## Status guard push automation
- GitHub Actions `Batch Push Guard Test` run #50233836479 passed on SHA `dea236f5ef185fceb96c625c09e5269b84aeeedf`.
- Validated isolated pre-push guard behavior: normal single commit rejected, explicit exception works, multi-commit push passes. Test uses temporary bare repo and leaves project remote untouched.
- Android HPP/security CI remains a separate pending/in-progress validation gate.
