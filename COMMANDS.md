# Command Asisten — POS Luckybathgrooming

Command ini berlaku khusus untuk repository POS Luckybathgrooming, terpisah dari AIComp/ENCEP.

## `L` / `l` — Learn
- Pelajari file, workbook, dokumentasi, struktur kode, dan aturan bisnis.
- Rangkum fakta sumber, ketidakjelasan, risiko, dan dependensi.
- Jangan ubah kode, file, konfigurasi, atau repository saat hanya diminta `L`.
- Boleh mengusulkan perubahan dan menyiapkan rencana.
- Jika pengguna meminta implementasi eksplisit, lanjutkan sesuai ruang lingkup.

## `P` / `p` — Progress
- Kerjakan tahap aktif sesuai roadmap.
- Fokus jalur kritis: blocker, dependensi, bug, integritas data, pengujian, acceptance gate.
- Kerjakan paralel jika aman dan independen.
- Jangan berhenti setelah satu tugas jika masih ada pekerjaan aman dalam ruang lingkup.
- Jangan deploy, publikasi, melakukan tindakan berbayar, atau menghapus data tanpa persetujuan eksplisit.
- Laporkan jika membutuhkan keputusan bisnis atau akses pengguna.

## `S` / `s` — Status
Tampilkan tahap aktif, pekerjaan selesai/tersisa, status build/test, blocker, dan commit terakhir terverifikasi.

## `G` / `g` — Laporan tahap
Tampilkan tujuan/ruang lingkup, progres implementasi, file/fitur, pengujian dan hasil aktual, status build/CI dan commit SHA terverifikasi, blocker/risiko, acceptance gate tersisa, dan langkah berikutnya.

## `R` / `r` — Roadmap
Tampilkan roadmap resmi, tahap aktif, status tiap tahap, dan dependensi penting.

## `C` / `c` — Commands
Tampilkan daftar command dan aturan penggunaannya.

## Interpretasi
- Command tunggal mengikuti definisi di atas.
- Instruksi tambahan pada pesan yang sama berlaku selama tidak bertentangan dengan RULES.md.
- Konflik yang berdampak pada data/keuangan harus diklarifikasi.
- `L` bukan izin mengubah file. `P` mengizinkan pengerjaan dalam ruang lingkup POS, bukan tindakan berisiko yang memerlukan persetujuan tersendiri.


## Perintah permanen pemilik — percepatan penyelesaian (2026-12-18)
Saat P/p dijalankan, lakukan implementasi nyata secepat dan seefisien mungkin sampai proyek selesai: gunakan tool, plugin, connector, skill, CI, dan otomasi relevan yang tersedia; audit repo/branch/CI dan dokumen sebelum coding; prioritaskan jalur kritis dan blocker; lanjutkan pekerjaan aman tanpa menunggu perintah baru; kerjakan paralel jika independen dan tidak menimbulkan konflik; kelompokkan perubahan dan gunakan tes/checkpoint sesuai risiko; jangan build APK pada setiap edit kecil; jangan mengurangi kualitas, tes, acceptance, atau kejujuran status. Catat perubahan, commit SHA, bukti tes/CI, hal yang belum diverifikasi, blocker, dan langkah berikutnya pada laporan serta dokumentasi progres. Semua batas approval yang sudah ada tetap berlaku: tidak merge/release/deploy, tidak ada tindakan destruktif/keamanan kritis atau biaya berbayar tanpa izin eksplisit, dan tidak menggunakan TinyFish WebView.


## Aturan permanen — batch commit/push (2026-12-18)
Saat pengerjaan P/p, gunakan alur **commit lokal bertahap, push satu kali per batch**. Jangan push tiap commit kecil. Buat beberapa commit logis untuk perubahan yang terkait, review batch, pastikan working tree bersih, lalu jalankan `bash scripts/push-batch.sh`. Script menolak batch satu commit kecuali `ALLOW_SINGLE_COMMIT_PUSH=1 bash scripts/push-batch.sh` dipakai secara sengaja untuk hotfix/checkpoint mandiri dan alasan dicatat. GitHub connector/API yang langsung menulis remote commit tidak dianggap sebagai local batching. Periksa CI pada SHA hasil push; jangan mengurangi test, acceptance, atau kualitas demi menghemat waktu.


## Setup guard batch push
Pada setiap Codespaces/workspace Git baru, jalankan sekali: `bash scripts/install-batch-hooks.sh`. Helper `bash scripts/push-batch.sh` akan memasang/memeriksa hook otomatis sebelum push. Hook memblokir push manual satu commit normal. Pengecualian khusus: `ALLOW_SINGLE_COMMIT_PUSH=1 bash scripts/push-batch.sh` dan wajib catat alasan.


## Test helper batch push
Jalankan `bash scripts/test-batch-push-guard.sh` untuk menguji hook di repo sementara: satu commit normal harus ditolak, override satu commit harus diterima, dan batch beberapa commit harus berhasil. Test ini tidak mengubah remote POS.
