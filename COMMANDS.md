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
