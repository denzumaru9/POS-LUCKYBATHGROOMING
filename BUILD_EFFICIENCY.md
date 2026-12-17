# Build Efficiency Workflow

## Goal
Reduce MyBill development turnaround time without sacrificing code quality, test coverage, or release reliability.

## Working rules
- Do not run a full Android APK build for every small code change.
- Group related feature changes and build at meaningful checkpoints.
- Use and maintain Gradle dependency/build caching in GitHub Actions where practical.
- Separate fast code checks (such as lint, static checks, and unit tests) from APK assembly when the workflow allows it.
- Produce debug APKs when needed for hands-on verification; reserve full release APK builds for release/final checkpoints.
- Keep required validation and acceptance testing; optimization must not mean skipping tests or hiding failures.
- Review CI duration and cache effectiveness periodically, and optimize bottlenecks based on measured results.

## Suggested build cadence
1. During small edits: run focused checks or tests where available.
2. After a coherent feature batch: run relevant tests and an Android build checkpoint.
3. At milestone completion: run the full required CI/build and review artifacts.
4. Before release: run final acceptance checks and generate the release APK.

This workflow is intended to improve development speed while preserving a reliable offline POS application.