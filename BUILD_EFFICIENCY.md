# Build Efficiency Workflow

## Goal
Reduce LuckyPet POS development turnaround time without sacrificing correctness, test coverage, data integrity, security, offline operation, or release reliability.

## Active low-wait workflow (2026-12-18)
The default workflow is **code in batches, validate at checkpoints, and avoid CI-triggering pushes during every small iteration**:

1. **Plan one coherent feature batch.** Define its scope, dependencies, acceptance criteria, and tests before implementation. Keep unrelated work separate.
2. **Implement sequential commits locally where local Git is available.** Several logical commits may be created while developing; do not push each one automatically.
3. **Push once per completed batch/checkpoint.** Push the accumulated feature commits together so push-triggered CI validates the combined branch tip. If using GitHub API/connector edits that create remote commits directly, recognize that each remote commit may trigger Actions; do not claim batching reduced CI unless the actual workflow confirms it. Prefer a local staged/commit/push path for multi-commit batching when available.
4. **One JVM suite per batch checkpoint.** Run focused tests while coding; run the full JVM unit-test suite once after the coherent logic/security/database batch is ready. If the branch push already triggers the same suite, inspect that run and avoid a duplicate manual run unless a separate test or workflow is required.
5. **Do not wait idle for CI.** While a run is active, continue independent coding, audit, test review, documentation, or UI work that does not alter the validated dependencies/files. Before the next push, inspect the active run and workflow concurrency behavior.
6. **APK builds are checkpoint-only.** Do not assemble a full APK for every small edit. Build debug APK at major feature/milestone checkpoints and when preparing device acceptance; build release APK only at release checkpoint. If JVM CI fails, stop and fix it before APK assembly.
7. **Preserve quality gates.** No skipped/softened relevant tests, migrations, authorization/security checks, or acceptance requirements. A successful JVM run is not proof of APK build, runtime, or device acceptance.

## Validation cadence
- **Docs-only:** review content/diff; no JVM test.
- **UI/resource-only:** focused review and narrow static/compile checks available; run JVM tests if shared behavior or logic changed.
- **Small logic edit:** run targeted JVM test(s).
- **Coherent logic/security/database batch:** focused tests during implementation, then full JVM suite once at checkpoint.
- **Major feature/integration checkpoint:** full JVM suite plus relevant integration/migration checks; debug APK build and device validation as needed.
- **Pre-release:** all required tests, release APK, and physical-device acceptance on vivo Y16.

## CI and build optimizations
- Keep Gradle dependency/build caching enabled through `gradle/actions/setup-gradle`.
- Keep docs-only changes out of Android build triggers.
- Separate fast JVM validation from APK assembly where the workflow allows it.
- Avoid redundant pushes and manual reruns; inspect the workflow run and commit SHA before triggering another.
- Prefer a single push after a feature batch over one push per small commit, but verify actual workflow triggers/concurrency: batching reduces CI only when the commits are pushed together and the workflow runs on the resulting branch tip.
- Continue safe, independent work while CI is running; do not touch files or dependencies under active validation without checking impact.
- Measure actual CI duration/cache hits before modifying workflow setup. Do not remove required Android SDK packages based on assumption.

## Completion standard
A successful unit-test workflow is not proof that an APK was assembled. An APK build is not proof of runtime behavior or vivo Y16 compatibility. Record tested commit SHA, exact checks, actual workflow result, and remaining acceptance gates.

## Required references
Keep this policy aligned with `DEVELOPMENT_ACCELERATION.md`, `ROADMAP.md`, and the repository's actual GitHub Actions triggers.

## Wajib: local commit batch dan satu push per batch (2026-12-18)

Aturan ini wajib untuk pengerjaan rutin, bukan sekadar rekomendasi:

1. Implementasikan beberapa perubahan yang saling terkait dan simpan sebagai **commit lokal terpisah yang logis**. Commit lokal tidak menjalankan GitHub Actions selama belum dipush.
2. Setelah satu batch fitur/checkpoint siap direview, pastikan working tree bersih, lalu **push seluruh commit batch sekali**. Jangan push setiap commit kecil secara berurutan.
3. Gunakan helper repository:
   - `bash scripts/commit-batch.sh "pesan commit" [path...]` untuk membuat commit lokal; berikan path yang akan di-stage.
   - `bash scripts/commit-batch.sh "pesan commit" --all` untuk stage semua perubahan yang memang sudah direview.
   - `bash scripts/push-batch.sh` untuk memeriksa branch, working tree, upstream, dan jumlah commit lokal yang belum dipush sebelum push batch.
4. Script push secara default menolak push jika hanya ada satu commit lokal yang belum dipush. Pengecualian untuk hotfix, blocker, atau checkpoint mandiri harus disengaja dengan `ALLOW_SINGLE_COMMIT_PUSH=1 bash scripts/push-batch.sh`; alasan pengecualian dicatat pada laporan kerja.
5. Jika tool GitHub API/connector membuat commit langsung di remote, itu bukan local batch dan dapat memicu workflow untuk setiap perubahan. Jangan mengklaim penghematan CI dari batching kecuali commit benar-benar dibuat lokal lalu dipush bersama.
6. Setelah push, periksa Actions untuk SHA branch tip yang diuji. Hindari push baru selama run berjalan jika tidak diperlukan; lanjutkan pekerjaan independen dengan aman.
7. Batch tidak boleh mencampur perubahan tidak terkait hanya demi mengurangi CI. Jangan menunda hotfix kritis, memperlemah test, atau melewati acceptance demi aturan jumlah commit.

Helper script adalah guardrail untuk alur kerja, bukan pengganti review diff, test, approval, atau pemeriksaan CI.


## Push guard otomatis (2026-12-18)

`scripts/install-batch-hooks.sh` memasang Git pre-push hook lokal yang menolak push normal jika batch kurang dari dua commit. `bash scripts/push-batch.sh` otomatis memastikan hook terpasang sebelum menjalankan push. Pasang hook sekali pada setiap workspace baru; hook berada di `.git/hooks` dan tidak ikut clone/push. Override single commit hanya untuk hotfix/checkpoint dengan alasan yang dicatat.


## Test otomatis hook batch push
- Test harness lokal: `bash scripts/test-batch-push-guard.sh` membuat bare remote sementara dan memverifikasi push satu commit ditolak, override eksplisit diterima, serta batch multi-commit berhasil.
- Harness tidak mengubah remote proyek; jalankan di Codespaces untuk verifikasi hook nyata. Hasilnya belum dijalankan oleh GitHub Actions.


## CI checkpoint — batch push guard verified (2026-12-18)
- Lightweight workflow `Batch Push Guard Test` run #50233836479 succeeded on commit `dea236f5ef185fceb96c625c09e5269b84aeeedf`.
- Isolated integration test confirms one-commit normal push is blocked, explicit exception is accepted, and multi-commit batch push succeeds. It used a temporary local bare remote, not the POS repository remote.
- Android JVM CI for the HPP/security batch is separate and still running; guard test success does not validate Android code.


## CI validation split — fast push, full suite at checkpoint (2026-12-18)

The Android Actions workflow separates source compilation from test execution:
- Every relevant push/PR compiles production Kotlin and JVM test sources (compileDebugKotlin, compileDebugUnitTestKotlin, and compileDebugUnitTestJavaWithJavac). This catches compile/API/type errors without executing the slower JVM/Robolectric suite.
- The full testDebugUnitTest suite runs only when a maintainer manually dispatches the workflow with Run full JVM tests enabled, or when Build debug APK is enabled. APK checkpoint always runs the full JVM suite first.
- Documentation-only changes remain outside Android workflow path filters.
- For each coherent logic/security/database batch, run focused tests during implementation and dispatch one full-suite checkpoint before marking that batch validated. A fast compile-only CI result must never be reported as a passing JVM test suite.
- If a fast compile fails, fix it before proceeding to a full-suite checkpoint. Never use compile-only CI as final release evidence.
- The workflow dispatch is a deliberate quality checkpoint; do not run it for every small edit.
