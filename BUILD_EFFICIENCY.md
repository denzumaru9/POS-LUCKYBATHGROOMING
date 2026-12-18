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