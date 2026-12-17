# Build Efficiency Workflow

## Goal
Reduce LuckyPet POS development turnaround time without sacrificing correctness, test coverage, data integrity, security, offline operation, or release reliability.

## Working rules
- Do not run a full Android APK build for every small code change.
- Group related changes into coherent, reviewable feature batches.
- Keep Gradle dependency/build caching enabled in GitHub Actions.
- Keep documentation-only changes out of Android build triggers.
- Separate fast code checks and JVM unit tests from APK assembly where the workflow allows it.
- Run focused tests during iteration and the JVM unit-test suite after each coherent logic/security batch.
- Produce debug APKs at feature/milestone checkpoints and before device acceptance; reserve release APK builds for the release checkpoint.
- Do not skip failed tests, migrations, security checks, or final acceptance testing.
- Inspect active workflow runs before pushing another commit when the concurrency policy could cancel a useful run.
- Measure CI duration and cache effectiveness before changing workflow setup.

## Suggested validation cadence
1. **Small edit:** review diff and run the narrowest relevant test/check available.
2. **Coherent feature batch:** run related tests and the JVM unit-test suite.
3. **Milestone checkpoint:** manually dispatch GitHub Actions to assemble the debug APK and upload the artifact.
4. **Device checkpoint:** install and exercise the APK on vivo Y16; record device variant, OS/Funtouch version, APK version, commit, scenarios, outcomes, and defects.
5. **Release checkpoint:** run complete required tests, build the release APK, and complete acceptance checks.

## CI optimization
- Use Gradle caching through `gradle/actions/setup-gradle`.
- Keep routine push/PR validation focused on unit tests.
- Keep debug APK assembly and artifact upload behind manual `workflow_dispatch`.
- Keep in-progress CI jobs alive when new commits arrive; newer runs queue instead of cancelling useful validation. Minimize redundant pushes so the queue does not grow.
- Ensure pull requests targeting either `main` or `feature/android-ui-foundation` can run the same code-validation workflow when relevant app/build files change.
- Consider reducing SDK installation only after verifying the exact SDK requirements of the Gradle test task; never remove required packages based on guesswork.

## Completion standard
A successful unit-test workflow is not proof that an APK was assembled. An APK build is not proof of runtime behavior or vivo Y16 compatibility. Device acceptance and final release checks remain mandatory.

## JVM unit-test policy (mandatory for future work)

JVM unit tests remain a required quality gate for business logic, domain/use cases, repositories, authentication/authorization, calculations, and other testable non-UI behavior. They are not an APK build and do not replace Android instrumentation, UI, physical-device, or acceptance testing.

Use this cadence:
- **Documentation-only changes:** no JVM test required.
- **Small UI-only or resource-only changes:** review the diff and run the narrowest relevant static/compile check available; do not run the full JVM suite automatically unless shared logic or behavior changed.
- **Small logic change:** run the focused JVM test(s) covering the changed behavior.
- **Coherent logic/security/database feature batch:** run focused tests during implementation, then the complete JVM unit-test suite before considering the batch validated.
- **Milestone/integration checkpoint:** run the complete JVM suite and other relevant integration/migration checks; build a debug APK at the checkpoint when needed for installation/device validation.
- **Pre-release:** run the complete required test suite, build the release APK, and complete physical-device acceptance on vivo Y16.

Never skip or weaken a failing relevant test merely to save time. Fix the cause or document a genuine blocker. A green JVM suite proves only the behaviors covered by those tests; it does not prove APK assembly, Android UI runtime behavior, offline acceptance, or device compatibility. Preserve the distinction between test evidence and unverified gates.
