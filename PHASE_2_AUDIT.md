# Audit Tahap 2 — Fondasi Android

Tanggal: 2026-12-18
Repo: `denzumaru9/POS-LUCKYBATHGROOMING`
Branch: `feature/android-ui-foundation`

## Ringkasan bukti
- HEAD sebelum audit dokumen ini: `69670f19a649787af2255771ab00a73bebd5e4bb` (roadmap disinkronkan setelah splash verification commit).
- Android Build run #407 / run ID `50306033878` sukses pada commit `4ba646b487eebe5b5d2aacbf6d4ef8a08e1d8a1c`. Job melaksanakan `compileDebugKotlin`, `compileDebugUnitTestKotlin`, dan `compileDebugUnitTestJavaWithJavac`; full JVM suite dan APK build berstatus skipped. Ini bukti compile source saja dan bukan validasi HEAD terbaru.
- Batch Push Guard Test #4 run ID `50306969593` sukses pada commit `8f12533573901f5ed253b24a8e590f3106b9e2c6`; bukan tes Android.
- Tahap 2 belum memenuhi acceptance: APK build, instalasi/runtime, vivo Y16, first launch/splash, navigasi/layout, restart persistence dan offline operation belum terbukti pada commit terbaru.

## Pemeriksaan struktur/config
- Manifest launcher menunjuk MainActivity, label LuckyPet POS, icon mipmap, SplashTheme dan `android:allowBackup=false`; permission INTERNET tidak terlihat pada manifest.
- Gradle: namespace/applicationId `com.luckybathgrooming.pos`, minSdk 26, target/compileSdk 36, Java/Kotlin target 11; JDK CI 17. Dependencies Room, Compose, core-splashscreen dan Robolectric/JUnit.
- Room database version 17, exportSchema true, migrasi berantai 1→17 terdaftar dan audit event append-only triggers disiapkan. Tes migration/repository ada, namun full suite terbaru belum dijalankan pada HEAD.
- PosAppContainer menyediakan satu database lokal dan repository; tidak mendaftarkan jaringan/cloud.
- MainActivity mengandung banyak screen dan state/navigation logic dalam satu file. Ini risiko maintainability/testing, bukan blocker compile yang sudah terbukti; lakukan ekstraksi kecil hanya bila memperbaiki masalah konkret, jangan refactor besar tanpa alasan.
- Splash asset adalah `app/src/main/res/drawable-nodpi/splash_screen.png`; base styles mengarah ke drawable tersebut dan Android 12+ styles menggunakan `ic_luckypet_mark`. Script pemeriksaan splash kini benar, tetapi sebelumnya belum dijalankan sebagai step CI.
- Debug Creator credentials dapat dimasukkan lewat environment/local properties lalu dibentuk menjadi BuildConfig strings pada debug build. Hindari menyertakan credential pada APK yang dibagikan; audit desain bootstrap/penyimpanan rahasia lebih lanjut sebelum device/release acceptance. Tidak ada perubahan security credential dilakukan dalam audit ini.

## Temuan dan tindakan
1. **CI tidak menjalankan splash asset check** meskipun script tersedia. Tambahkan step script pada Android workflow dan tambahkan `scripts/**` ke path filters agar perubahan script memicu validasi.
2. **Roadmap/status drift** sudah ditangani: ROADMAP.md menyatakan Tahap 2 aktif; roadmap.txt dibuat sebagai ringkasan, Tahap 7/9 ditandai ditunda, Tahap 4 menjadi fokus setelah Tahap 2. Rincian dan acceptance tetap di ROADMAP.md/RULES.md.
3. **Validasi HEAD terbaru belum ada** karena dokumentasi saja tidak memicu Android workflow. Perubahan workflow ini akan memicu compile CI pada SHA baru.
4. Full JVM checkpoint, debug APK checkpoint dan perangkat masih wajib; tidak boleh disimpulkan lulus dari compile-only.

## Jalur berikutnya
- Verifikasi CI pada commit yang menambahkan splash asset check.
- Jika compile lulus, review migrasi/test suites dan jalankan satu full JVM checkpoint untuk batch fondasi/database yang relevan.
- Setelah JVM lulus, lakukan checkpoint debug APK.
- Acceptance fisik pada vivo Y16: instalasi, first launch, splash, login, navigasi, alur dasar, persistensi setelah force-close/restart, offline, layout/stabilitas.
- Tutup Tahap 2 hanya setelah bukti runtime/device tersedia.


## Follow-up audit — HEAD `898fdf788fedd23a8c31d26d4b29a6ce8ba246b5`

- Android Build #409 (run ID `50308919033`) completed successfully on this HEAD. Splash verification and production/test-source compilation passed; full JVM execution and APK assembly were intentionally skipped by the fast-CI policy.
- Room declares `exportSchema = true` and KSP writes to `app/schemas`, but the repository tree currently contains no tracked `app/schemas/*.json` snapshots. This is not a compile failure, but it weakens reproducible schema review and migration validation. Follow-up: generate and commit the versioned Room schema snapshots, then use them for migration tests where practical.
- Payroll data-integrity follow-up for Tahap 9: `employee_advances` and `employee_advance_repayments` store employee/advance IDs without Room foreign-key declarations. DAO authorization checks protect normal repository operations, but database-level referential integrity is not enforced for these relations. Do not patch this in Tahap 2; assess a versioned migration and preservation of existing payroll history during Tahap 9.
- Branch comparison against `main`: `feature/android-ui-foundation` is 480 commits ahead and 15 behind, with a diverged history. Keep changes on the feature branch; no merge or force-push is appropriate until the divergence is reviewed and reconciled.

- Migration-test coverage detail: the real Room-open/schema-validation upgrade test currently exercises the legacy v5→v14 chain. Tests for v14→v15, v15→v16 and v16→v17 exercise migration SQL through raw SQLite helpers, but do not open the upgraded database through Room's generated schema validator. This leaves the newest schema transitions less strongly validated than the older chain. Follow-up: add an end-to-end Room migration test for the newest upgrade path after schema snapshots are generated; assert preservation of existing employee, wage and advance history as well as Room schema validation.
- `Stages8To11MigrationTest` currently contains a v15→v16 test only; its class name is broader than the tested migration range. Treat this as a test-maintenance issue, not a production blocker.

- Debug Creator bootstrap security review: `MainActivity` currently calls `ensureDebugCreatorAccount` only inside a `BuildConfig.DEBUG` guard, and the release build explicitly compiles empty Creator credential values. However, configured debug Creator username/password values are compiled into the debug APK's `BuildConfig`; anyone who obtains that APK may be able to recover those values. The repository method itself also relies on its caller for the debug-only guard. No change was made because changing Creator provisioning is a security-sensitive behavior. Before distributing a debug APK beyond the trusted development device, remove the embedded credential path or use a one-time local provisioning flow; require explicit approval before altering Creator bootstrap behavior.


## Room schema export checkpoint preparation

- Added a CI check after Kotlin/KSP compilation to require a non-empty `app/schemas/17.json` with Room database version 17.
- CI uploads the generated version-17 schema snapshot as a short-retention artifact so it can be reviewed and committed as a tracked baseline after the workflow confirms the generated file.
- This deliberately validates KSP output instead of fabricating a schema JSON file. If the check fails, inspect the KSP/Room task output and correct the generation configuration before adding any snapshot.

## Follow-up — Room schema v17 and end-to-end migration coverage

- CI Android Build #412 / run ID `50311876222` succeeded on commit `49787dad550f395e0c8a844058e855d59d79d86a`.
- Verified: splash asset script, production Kotlin compilation, JVM test-source compilation, Room schema export check, and upload of artifact `room-schema-v17` (3,936 bytes; SHA-256 `a18da816e2502d54fe0e430ee0ccf778847400979920d94c63cbbc983c39291f`).
- Full JVM tests and APK assembly were skipped by the fast workflow mode. Do not describe them as passed.
- Corrected schema export path to `app/schemas/com.luckybathgrooming.pos.data.local.PosDatabase/17.json`; Room/KSP exports under the database class name directory.
- Added a real Room-open migration test through version 17 in `ServiceCatalogMigrationTest`. It now applies migrations 5→17 and checks that Room opens/validates the resulting schema, legacy customer/cat/transaction/payment/staff/audit data remains, and v17 employee/wage-advance tables and daily-wage column exist.
- Commit containing the new test: `543ceb1a0246df35788c0d9974f6c1f99bf5914b`. Android Build #413 was queued at the time of this update; wait for source compilation result before relying on the new test.
- Remaining: run the full JVM suite on the feature branch, assemble debug APK, then install and verify on vivo Y16. These remain acceptance blockers for closing Tahap 2.


## Checkpoint Tahap 2 — hasil workflow manual #414

Tanggal: 2026-12-18
Branch: `feature/android-ui-foundation`
Commit yang diuji: `7dc5e8216b696e7aaf0cad400981561c66eee4be`
Workflow: [Android Build #414](https://github.com/denzumaru9/POS-LUCKYBATHGROOMING/actions/runs/50313462351)
Run ID: `50313462351`

- Workflow dipicu melalui `workflow_dispatch` dan selesai dengan conclusion `success`.
- `Verify splash asset configuration`: success.
- `Compile production and JVM test sources`: success.
- `Verify Room schema export`: success.
- `Upload Room schema snapshot`: success.
- `Run full JVM unit tests (manual checkpoint)`: success.
- `Build debug APK (manual checkpoint only)`: success.
- `Upload debug APK`: success.
- Artifact `room-schema-v17`: tersedia, 3,936 bytes.
- Artifact `luckybathgrooming-debug-apk`: tersedia, 20,268,933 bytes; kedaluwarsa 2026-12-25 14:25 UTC.
- Kedua artifact terdaftar pada workflow run #414 dan commit yang sama.

### Status acceptance setelah checkpoint

- **Lulus di CI:** compile, seluruh JVM unit tests, pemeriksaan splash, Room schema v17, dan assemble debug APK.
- **Belum diverifikasi:** instalasi dan runtime pada vivo Y16 Android 12; first launch/splash pada perangkat; login; navigasi; alur transaksi; persistensi setelah restart; dan perilaku offline.
- **Peringatan distribusi:** debug Creator credentials pernah teridentifikasi berpotensi tertanam dalam debug APK melalui BuildConfig. Jangan membagikan APK debug ini kepada pihak lain atau menganggapnya sebagai build rilis. Perubahan provisioning Creator memerlukan keputusan/otorisasi khusus.
- **Keputusan:** checkpoint Tahap 2 disimpan pada hasil CI #414. Tahap 2 tetap aktif dan belum ditutup sampai validasi perangkat selesai.


## Follow-up — konsistensi splash Android 12+

- Audit lanjutan menemukan `values-v31/styles.xml` (yang dipakai Android 12+) masih menunjuk ke `@drawable/ic_luckypet_mark`, sedangkan tema dasar menunjuk ke aset resmi `@drawable/splash_screen`.
- Ini berarti pemeriksaan splash sebelumnya belum menjamin perangkat Android 12+ memakai aset splash yang disepakati.
- Memperbaiki `app/src/main/res/values-v31/styles.xml` agar juga memakai `@drawable/splash_screen`.
- Memperkuat `scripts/verify-splash-asset.sh` agar memastikan file tidak kosong dan kedua tema (dasar serta `values-v31`) merujuk ke aset yang sama.
- Commit tema: `698cc7ef9ab35c73f5af519a4ba4f4118f6f7756`.
- Commit script: `32a1515af35e3ebcaa23d98efbf2c9b92a802a4b`.
- Android Build #415 berjalan untuk commit tema; Android Build #416 menunggu antrean untuk commit terbaru yang memuat pemeriksaan script. Belum menyatakan validasi CI terbaru lulus sampai run #416 selesai.
- Tetap perlu melihat tampilan splash secara nyata pada vivo Y16 karena Android dapat menampilkan drawable splash dalam area ikon sistem; keberhasilan referensi resource dan APK tidak menjamin komposisi visual akhir.
