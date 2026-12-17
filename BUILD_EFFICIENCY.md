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
- Avoid redundant runs and do not cancel an in-progress run just to obtain a newer status.
- Consider reducing SDK installation only after verifying the exact SDK requirements of the Gradle test task; never remove required packages based on guesswork.

## Completion standard
A successful unit-test workflow is not proof that an APK was assembled. An APK build is not proof of runtime behavior or vivo Y16 compatibility. Device acceptance and final release checks remain mandatory.