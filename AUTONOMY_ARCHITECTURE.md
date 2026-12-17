# Arsitektur Full Autonomous Development — LuckyPet POS

Tanggal: 2026-12-17
Status: Desain teknis tahap awal; belum mengaktifkan eksekusi agen AI otomatis.
Cakupan: repository `denzumaru9/POS-LUCKYBATHGROOMING` saja.

## 1. Tujuan

Membangun siklus pengembangan berbasis peristiwa agar pekerjaan rutin yang aman dapat berjalan tanpa menunggu perintah `P` pada setiap langkah:

1. Mendeteksi perubahan repository dan hasil CI.
2. Membuat atau memperbarui antrean tugas yang dapat ditelusuri.
3. Memilih tugas yang dependensinya sudah terpenuhi.
4. Mengerjakan tugas dalam lingkungan terisolasi pada branch khusus.
5. Menjalankan pemeriksaan dan tes yang relevan.
6. Memperbaiki kegagalan yang berada dalam ruang lingkup aman, dengan batas percobaan.
7. Membuat draft Pull Request beserta bukti perubahan dan validasi.
8. Melanjutkan ke tugas aman berikutnya tanpa menunggu interaksi manual.

Sasaran akhirnya adalah mempercepat waktu menuju POS offline yang teruji, bukan memperbanyak commit atau menghindari quality gate.

## 2. Batas arsitektur

- Aplikasi LuckyPet POS tetap offline-only: Room/SQLite lokal adalah sumber data operasional.
- GitHub Actions hanya menjadi infrastruktur rekayasa perangkat lunak; tidak menjadi dependensi runtime aplikasi.
- Tidak ada provisioning server, layanan cloud POS, langganan, atau API berbayar pada tahap ini.
- Agen AI eksternal belum diaktifkan. Eksekusi AI memerlukan worker dan kredensial yang sah; integrasi tersebut harus menjadi adapter terpisah dan tidak boleh diam-diam menimbulkan biaya.
- TinyFish/WebView tidak digunakan untuk mengendalikan repository atau browser.
- Tidak ada merge otomatis ke `main`, deployment, publikasi APK, atau tindakan destruktif.

## 3. Komponen

### A. Event intake
Sumber peristiwa yang direncanakan:
- `push` ke branch pengembangan.
- `pull_request` opened, synchronize, reopened, dan ready_for_review.
- `workflow_run` completed untuk menerima hasil CI.
- `workflow_dispatch` untuk pemicu manual dan pemulihan.
- `schedule` sebagai pemeriksaan rekonsiliasi berkala, bukan pengganti event real-time.

Event harus dinormalisasi menjadi satu payload berisi repository, branch, commit SHA, workflow/run ID, status, dan korelasi task ID jika tersedia.

### B. Coordinator
Coordinator memvalidasi event, memeriksa apakah event duplikat, mengunci pekerjaan yang konflik, membaca kebijakan, lalu menentukan tindakan berikutnya. Coordinator tidak mengubah kode aplikasi secara langsung.

### C. Task queue
Antrean awal disimpan sebagai issue GitHub berlabel atau berkas task terstruktur yang ditinjau di repository. Setiap task minimal memiliki:
- ID stabil dan judul.
- Tujuan serta kriteria penerimaan.
- Area/file yang boleh disentuh.
- Dependensi dan prioritas.
- Risiko: low, medium, atau high.
- Pemeriksaan wajib.
- Status: queued, ready, running, blocked, review, done.

Task tidak boleh dibuat dari tebakan aturan bisnis. Ketidakjelasan aturan keuangan, harga, upah, atau otorisasi harus menjadi blocker untuk keputusan pemilik.

### D. Worker
Worker berjalan pada runner GitHub Actions yang bersifat sementara dan terisolasi. Worker mengambil satu task pada satu waktu per area konflik, membuat branch kerja, memeriksa konteks kode/dokumen, melakukan perubahan terbatas, lalu mengirim hasil ke branch tersebut.

Desain worker memakai adapter agar mesin eksekusi deterministik dan agen AI dapat dipisahkan. Adapter agen AI belum aktif sampai tersedia persetujuan penggunaan provider, pengelolaan secret, batas biaya, dan kebijakan data.

### E. Validation
Validator menjalankan pemeriksaan sesuai jenis perubahan:
- Dokumentasi saja: pemeriksaan diff/tautan; tanpa tes JVM yang tidak relevan.
- UI/resource saja: review diff dan pemeriksaan compile/static yang sesuai.
- Logika, repository, keamanan, atau database: tes terfokus dan suite JVM sesuai kebijakan.
- Perubahan skema: validasi migrasi dan data lama.
- Milestone: suite lengkap dan build APK debug pada checkpoint.
- Rilis: build release dan acceptance test fisik vivo Y16.

Status sukses harus terkait ke commit SHA yang sama dengan commit yang diuji. Workflow queued/in-progress bukan sukses.

### F. PR publisher
Hasil yang lolos validasi dipublikasikan sebagai draft PR dengan ringkasan, daftar file, risiko, hasil tes, commit SHA, dan pekerjaan yang belum diverifikasi. PR bukan izin untuk merge.

### G. State dan observability
Setiap siklus mencatat event ID, task ID, commit SHA, workflow/run ID, jumlah percobaan, hasil tes, alasan blocked, dan tautan PR. Log tidak boleh berisi password, token, secret, atau data pelanggan.

## 4. Alur kerja

```mermaid
flowchart TD
  A[GitHub event] --> B[Event intake]
  B --> C[Validate and deduplicate]
  C --> D[Coordinator and policy]
  D --> E{Task ready?}
  E -- No --> F[Mark blocked / wait for dependency]
  E -- Yes --> G[Isolated worker branch]
  G --> H[Implement bounded task]
  H --> I[Run validation]
  I --> J{Checks pass?}
  J -- No --> K[Classify failure]
  K --> L{Safe retry remains?}
  L -- Yes --> H
  L -- No --> M[Mark blocked and report]
  J -- Yes --> N[Create draft PR]
  N --> O[Queue next independent task]
```

Satu kegagalan tidak boleh membuat retry tanpa batas. Retry hanya untuk kegagalan yang dapat diperbaiki dalam ruang lingkup task; kegagalan infrastruktur dapat dicoba ulang dengan batas yang ditetapkan.

## 5. Model otorisasi

### Otomatis boleh dilakukan
- Membaca repository, issue, PR, workflow, dan log.
- Menganalisis serta menyusun task dari roadmap/dokumentasi yang sudah disetujui.
- Mengubah dokumentasi dan kode non-kritis dalam allowlist task.
- Menambah atau memperbaiki tes.
- Menjalankan CI dan validasi lokal pada runner.
- Membuat branch kerja dan draft PR.
- Memperbaiki kegagalan tes yang jelas dan terbatas, dengan batas retry.

### Wajib persetujuan eksplisit
- Merge PR ke `main`.
- Deployment, publikasi, distribusi APK, atau rilis.
- Pengeluaran biaya, provider/API berbayar, runner berbayar, atau infrastruktur baru.
- Mengubah secret, permission GitHub App/token, proteksi branch, atau kebijakan keamanan kritis.
- Perubahan autentikasi/otorisasi, enkripsi, backup/restore, migrasi destruktif, atau penghapusan data.
- Mengubah aturan bisnis, tarif, HPP, upah, pembukuan, refund, atau kebijakan transaksi yang belum diputuskan.
- Menambahkan dependensi eksternal yang berdampak pada keamanan, privasi, lisensi, atau biaya.

### Larangan mutlak
- Membocorkan secret ke log, commit, prompt, atau artefak.
- Menyalin data pelanggan/transaksi nyata ke layanan eksternal.
- Menonaktifkan atau melemahkan tes/check agar pipeline hijau.
- Menghapus histori audit atau transaksi.
- Mengubah aplikasi menjadi bergantung pada jaringan/cloud.

## 6. Kebijakan concurrency dan CI

Workflow Android yang ada menggunakan `cancel-in-progress: true`. Sebelum otomasi aktif, kebijakan ini harus dievaluasi dan diganti dengan serialisasi/penjadwalan yang tidak membatalkan validasi berguna secara tidak sengaja.

Aturan target:
- Satu writer per branch/file area yang saling konflik.
- Event duplikat tidak membuat dua worker untuk commit/task yang sama.
- Hasil CI dikaitkan dengan SHA yang tepat.
- Worker tidak mendorong commit baru ke branch yang sedang diuji tanpa memahami dampak terhadap run aktif.
- Tes JVM tetap menjadi quality gate sesuai `BUILD_EFFICIENCY.md`.
- Build APK penuh tetap pada checkpoint; bukan setiap edit kecil.
- Device acceptance pada vivo Y16 tetap manual/fisik dan tidak dapat digantikan agen.

## 7. Tahapan implementasi

### Tahap A0 — Audit dan desain
- Audit repository, branch, PR, workflow, aturan, dan quality gate.
- Tetapkan diagram, state, permission, risiko, dan acceptance criteria.
- Hasil: dokumen ini dan daftar gap implementasi.

### Tahap A1 — CI event observability
- Perbaiki pemetaan event dan status workflow.
- Tambahkan ringkasan status per SHA dan deduplikasi event.
- Uji hanya pada branch otomasi; tidak mengubah aplikasi.

### Tahap A2 — Task queue dan coordinator deterministik
- Implementasikan task schema, label/status, dependency check, idempotency, dan concurrency lock.
- Belum menjalankan agen AI atau mengubah kode aplikasi secara otomatis.

### Tahap A3 — Isolated worker dan draft PR
- Implementasikan worker dengan allowlist task, batas file, retry terbatas, validasi, dan draft PR.
- Awali dengan tugas dokumentasi/non-kritis dan task deterministik.

### Tahap A4 — AI execution adapter
- Hanya setelah provider, biaya, secret, data handling, dan permission disetujui.
- Default off; batas biaya/permintaan, model allowlist, timeout, dan audit log wajib.
- Agen tidak boleh merge atau melewati approval gate.

### Tahap A5 — Hardening dan operasi
- Uji duplikasi event, retry, kegagalan worker, secret redaction, concurrency, rollback branch, dan pemulihan antrean.
- Pantau akurasi status, waktu siklus, biaya (jika kelak disetujui), dan tingkat regresi.

## 8. Kriteria penerimaan

Arsitektur belum dinyatakan aktif penuh sebelum:
1. Event CI dapat diterima dan dipetakan ke commit SHA yang benar.
2. Event duplikat tidak membuat pekerjaan ganda.
3. Task queue mempertahankan status dan dependensi setelah workflow selesai.
4. Worker hanya menyentuh branch dan file yang diizinkan.
5. Kegagalan tes tidak dapat dilewati untuk menghasilkan PR hijau palsu.
6. Retry memiliki batas dan kegagalan yang tidak aman menjadi blocked.
7. Draft PR memuat bukti tes dan daftar hal yang belum diverifikasi.
8. Tidak ada merge/deploy/rilis otomatis.
9. Tidak ada secret atau data bisnis sensitif di log/artefak.
10. Operasional aplikasi LuckyPet POS tetap berjalan offline tanpa komponen otomasi.

## 9. Temuan audit awal 2026-12-17

- Repository private: `denzumaru9/POS-LUCKYBATHGROOMING`.
- Default branch: `main`; branch pengembangan terdeteksi: `feature/android-ui-foundation`.
- Tidak ditemukan PR terbuka saat audit.
- Workflow yang ditemukan: `.github/workflows/android-build.yml`.
- Workflow saat ini memicu tes JVM pada push/PR dengan path filter Android; build APK dan upload artifact hanya saat `workflow_dispatch`.
- Pada audit awal workflow memakai `cancel-in-progress: true`. Setelah audit, branch `feature/android-ui-foundation` telah diperbarui menjadi `cancel-in-progress: false`, sehingga run validasi yang sedang berjalan tidak dibatalkan oleh commit baru. Perubahan ini belum tentu berlaku pada default branch sampai perubahan branch pengembangan diterima.
- Dokumen `DEVELOPMENT_ACCELERATION.md`, `BUILD_EFFICIENCY.md`, `ROADMAP.md`, `UI_IMPLEMENTATION_MAP.md`, `IMPLEMENTATION_AUDIT.md`, `RULES.md`, dan `COMMANDS.md` sudah menjadi dasar kebijakan.
- Branch `feature/android-ui-foundation` adalah basis desain. Perubahan otomatisasi tahap berikutnya harus tetap terpisah dari perubahan fitur POS.
- Belum ada bukti bahwa agent worker, task queue, webhook/event coordinator, atau AI coding execution telah dipasang.
