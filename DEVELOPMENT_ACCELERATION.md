# Development Acceleration & Tooling Policy

## Objective
Shorten LuckyPet POS development time by using the available ChatGPT tools, GitHub integration, and CI efficiently, without weakening correctness, offline operation, data integrity, security, or release quality.

## Operating principles
1. **Critical path first.** Prioritize blockers, dependencies, business-rule correctness, data integrity, security, and acceptance gates over cosmetic improvements.
2. **Parallelize independent work.** Documentation review, repository audits, test review, and independent module analysis may run concurrently. Do not parallelize conflicting edits to the same file or dependent schema/API changes.
3. **Batch coherent changes.** Group related code changes into small reviewable commits. Avoid one-commit-per-line and unrelated mega-commits.
4. **Use evidence, not assumptions.** Inspect the current branch, source files, tests, workflow runs, and commit diff before changing or reporting.
5. **No false completion claims.** A commit is not proof of correctness; unit tests are not device acceptance; a successful APK build is not proof of vivo Y16 compatibility.
6. **Keep the product offline-only.** Do not add runtime cloud dependencies, remote databases, hosted authentication, or required internet services to the POS.
7. **Preserve approval boundaries.** Do not merge, deploy, spend money, provision paid infrastructure, change critical security policy, delete data, or perform destructive operations without explicit approval.

## Tool and plugin selection

### Primary tools
- **GitHub connector:** source-of-truth for repository inspection, edits, commits, branches, pull requests, and GitHub Actions status/logs. Fetch the current file and blob SHA before editing; target the feature branch explicitly.
- **GitHub Actions:** automated JVM tests on relevant code changes; manual workflow dispatch for debug APK build/artifact checkpoints. Inspect the actual run and job steps before reporting success.
- **Project Files tools:** use for attached Project documents and knowledge; do not replace private repository files with web searches.
- **Code execution / Python:** use for isolated calculations, test-data generation, log parsing, and static analysis when useful. Do not claim these checks compile Android unless they actually run the project's Gradle tasks.

### Specialist tools, only when relevant
- **Code Tytor / Python:** use for independent algorithm reasoning, small reproducible examples, and test-data analysis. Repository source changes still go through GitHub and project validation.
- **Firecrawl:** use for targeted research of official Android, Kotlin, Jetpack Compose, Room, Gradle, or library documentation when a version-specific question needs current evidence.
- **Canva:** use only for requested editable visual assets or presentation materials; it is not a code/build tool.
- **TinyFish:** do not use WebView/browser-controller automation for this project. Do not use browser automation as a substitute for GitHub repository and Actions APIs.
- **Railway, Render, Supabase, Cloudflare:** not part of LuckyPet POS runtime architecture because the product is offline-only. Do not provision or connect them for ordinary POS development. They may be considered only for a separately approved, non-runtime engineering utility.
- **Other plugins:** do not install or invoke a plugin unless it provides a concrete capability needed for the current task. Avoid overlapping tools and unnecessary external services.

## Efficient implementation loop
1. Read relevant rules/specification and inspect current source, related tests, latest commit, and active CI run.
2. Identify the smallest safe critical-path batch and its acceptance criteria.
3. Analyze independent concerns in parallel; serialize changes to shared files, APIs, and database schema.
4. Implement one coherent batch on branch `feature/android-ui-foundation`; preserve business rules and existing data.
5. Run focused tests/checks where available. Do not run full APK assembly for every small edit.
6. Keep useful CI validation running. New workflow runs queue instead of cancelling in-progress jobs; minimize redundant commits so queued work remains short.
7. At a meaningful checkpoint, manually dispatch the workflow to assemble the debug APK and upload the artifact.
8. Test the APK on vivo Y16 and record device/OS/APK/commit, scenarios, outcomes, and defects. Physical-device testing cannot be replaced by CI.
9. Review diff, test evidence, workflow result, and remaining blockers before declaring a task complete.

## Build and CI optimization
- Keep Gradle dependency/build caching enabled through the Gradle setup action.
- Keep docs-only changes out of Android build triggers.
- Run focused tests during rapid iteration; run the JVM unit-test suite after each coherent logic/security batch.
- Build the debug APK only at agreed feature/milestone checkpoints and before device acceptance; build release APK at release checkpoint.
- Avoid redundant workflow runs; do not cancel an in-progress workflow merely to check a newer status.
- Measure workflow durations and cache hit behavior before changing CI setup.
- Consider splitting fast JVM validation from Android SDK/build-tool installation only after verifying which SDK components the unit-test task actually requires. Never remove required SDK packages based on assumption.
- Never skip failed tests, migrations, security checks, or final acceptance testing to make progress appear faster.

## Work tracking and reporting
- Keep business rules in `RULES.md` and implementation sequence in `ROADMAP.md`.
- Keep detailed build cadence and CI policy in `BUILD_EFFICIENCY.md`.
- Keep tool selection, parallel-work rules, and approval boundaries in this document.
- Report concrete commit SHAs, workflow run URLs/results, and exact unverified gates. Do not equate queued/in-progress CI with success.

## Full Autonomous Development

Desain bertahap otomasi pengembangan repository ada di `AUTONOMY_ARCHITECTURE.md`. Dokumen tersebut menjadi acuan untuk event intake, task queue, coordinator, isolated worker, validasi, draft PR, dan approval gate. Jangan mengaktifkan AI execution adapter, layanan berbayar, merge otomatis, deployment, atau perubahan keamanan kritis tanpa persetujuan eksplisit. Aplikasi POS tetap offline-only.

## Success measure
Optimize elapsed time to a verified, usable offline POS—not number of commits, lines changed, tools called, or APK builds avoided.

## JVM testing cadence (required)

Apply the shared policy in `BUILD_EFFICIENCY.md`: docs-only edits do not need JVM tests; UI/resource-only edits use focused review/checks; small logic edits run focused JVM tests; each coherent logic/security/database batch runs the full JVM unit-test suite; milestones run the full suite plus relevant integration/migration tests; pre-release runs the full suite, release APK build, and vivo Y16 acceptance. Do not build a full APK for every small edit. Never suppress a relevant failing test to accelerate delivery, and never treat JVM success as proof of APK/device acceptance.


## UI parallelism while CI is running — 2026-12-17

- Continue independent UI drafts while a prior CI run is active to reduce wall-clock time; avoid touching shared dependencies or files under validation unless reviewed.
- Follow `UI_STAGE_IMPLEMENTATION_RULES.md` and `UI_IMPLEMENTATION_MAP.md` to prevent duplicated screens and inconsistent business behavior.
- Clearly label unconnected drafts and never fake persistence, calculations, permissions, approvals, backup/restore, or exports.
- Batch related UI work; keep role/security/business logic gates and tests intact. Record actual CI results, not pending status as success.


## Development Fast Lane — aturan kerja aktif (2026-12-17)

Tujuan: mempercepat waktu sampai fitur LuckyPet POS benar-benar selesai dan terverifikasi, bukan sekadar mempercepat jumlah commit. Aturan ini melengkapi cadence di `BUILD_EFFICIENCY.md`.

1. **Jangan menunggu CI jika masih ada pekerjaan aman.** Saat workflow berjalan, lanjutkan audit, penelusuran dependensi, dokumentasi, review test, atau implementasi lain yang benar-benar independen. Jangan mengubah file/API/schema yang sedang diuji atau menjadi dependency langsung tanpa memeriksa risiko terlebih dahulu.
2. **Satu modul fungsional lebih utama daripada banyak draft.** Prioritaskan menyelesaikan satu alur/modul sampai terhubung ke UI, domain/use case, repository, Room, otorisasi, audit, validasi, dan test yang relevan sebelum memperluas draft layar lain.
3. **Pilih pemeriksaan paling ringan yang tetap memadai.** Untuk edit kecil, review diff dan jalankan pemeriksaan/test terfokus. Untuk batch logic/security/database yang koheren, jalankan test terfokus selama iterasi lalu seluruh JVM unit-test suite pada checkpoint batch. Build APK penuh hanya pada checkpoint fitur/milestone, uji perangkat, dan rilis.
4. **Kelompokkan perubahan terkait.** Hindari commit kecil berulang yang memicu antrean CI. Gabungkan perubahan yang saling terkait menjadi batch yang mudah direview; pisahkan perubahan yang tidak terkait atau berisiko konflik.
5. **Jangan menggandakan pekerjaan validasi.** Periksa workflow aktif dan SHA yang diuji sebelum memicu run baru. Jangan menjalankan build APK kedua atau suite penuh berulang tanpa perubahan yang relevan atau alasan teknis.
6. **Jangan mengurangi standar kualitas.** Tidak boleh menghapus/melemahkan test, melewati migration/security check, memalsukan status selesai, atau menyamakan JVM pass dengan APK/runtime/device acceptance.
7. **Teruskan pekerjaan sampai ada blocker nyata.** Jangan berhenti hanya karena satu CI masih berjalan jika ada langkah independen yang aman. Berhenti untuk keputusan/akses pemilik, risiko yang memerlukan persetujuan, atau blocker teknis yang tidak dapat diatasi dengan aman.
8. **Tutup batch dengan bukti.** Catat ruang lingkup, file/modul, test yang dijalankan, commit SHA, tautan dan hasil CI aktual, serta acceptance gate yang masih belum diverifikasi.

Urutan prioritas saat memakai Fast Lane:
- blocker dan dependency yang menghentikan modul;
- integritas data, aturan bisnis, keamanan/otorisasi, dan audit;
- penyelesaian alur modul end-to-end;
- test dan integrasi;
- dokumentasi dan UI pendukung;
- kosmetik atau perluasan fitur yang belum dibutuhkan (masukkan backlog).

Fast Lane mengurangi waktu tunggu dan pekerjaan ulang; **bukan** alasan untuk melewati pengujian, approval, atau acceptance akhir.


## Enforcement: batch commit lokal + satu push (2026-12-18)

Pola ini wajib dijalankan pada setiap batch pengembangan normal:
- Kerjakan dan review beberapa perubahan terkait, lalu buat commit satu per satu **secara lokal** tanpa push di tiap commit.
- Push hanya setelah batch/checkpoint koheren selesai, agar GitHub Actions menguji branch tip gabungan dan antrean CI tidak membengkak.
- Gunakan `bash scripts/commit-batch.sh` untuk membuat commit lokal dan `bash scripts/push-batch.sh` sebagai gerbang push. Push helper menolak working tree kotor, branch default/main, branch tanpa upstream, dan batch satu commit kecuali ada override eksplisit.
- Satu commit boleh dipush terpisah untuk hotfix/urgensi atau checkpoint mandiri yang memang perlu segera diuji. Pakai `ALLOW_SINGLE_COMMIT_PUSH=1 bash scripts/push-batch.sh` hanya setelah alasan dicatat; jangan jadikan jalan pintas rutin.
- Jika lingkungan hanya menyediakan GitHub connector/API yang menulis commit remote, jelaskan keterbatasannya dan jangan mengklaim local batching atau pengurangan jumlah CI run.
- Setelah push, cek workflow yang memvalidasi SHA terbaru; jangan menunggu pasif bila ada pekerjaan independen yang aman.

Kepatuhan diperiksa pada laporan tiap batch: jumlah commit lokal, satu push batch atau alasan pengecualian, SHA yang dipush, dan CI run/result aktual.


## CI fast lane — compile each push, full JVM suite by checkpoint (2026-12-18)

The Android workflow now uses two validation levels:
1. Relevant push/PR: compile production Kotlin and JVM test sources only. This is a fast compile/API/type gate, not a test pass.
2. Coherent logic/security/database checkpoint: manually dispatch Android Build with Run full JVM tests enabled. Run once per batch, after focused tests and code review.
3. Device-testing checkpoint: enable Build debug APK; the workflow automatically executes the full JVM suite before assembling and uploading the APK.

Do not dispatch the full suite for docs-only or trivial UI/resource edits. Do not declare a logic/database batch validated until its full JVM checkpoint has passed. Compile-only CI must be reported explicitly as compile validation, never as unit-test success.
