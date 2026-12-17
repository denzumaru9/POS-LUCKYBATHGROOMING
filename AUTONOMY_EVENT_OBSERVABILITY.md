# Autonomy A1 — CI Event Observability

Status: implemented on an isolated branch; activation awaits review and merge to the repository default branch.

## Purpose

Record the outcome of the existing **Android Build** workflow against its exact source commit, branch, event, run ID, attempt, and source run URL. This is the first infrastructure step toward autonomous development; it is not an AI coding agent.

## Trigger and behavior

- Listens for the `workflow_run.completed` event from the workflow named `Android Build`.
- Filters source runs to `feature/android-ui-foundation`.
- Publishes source-run metadata to the GitHub Actions step summary.
- Uses a per-source-run concurrency group and does not cancel an in-progress observer.
- Uses no checkout, external action, API key, model provider, repository write permission, or POS runtime dependency.

## Security and approval boundary

This workflow is read-only and observational. It cannot edit repository files, create branches or pull requests, retry CI, merge, deploy, or publish an APK. It does not print secrets or customer/business data.

## Activation requirement

GitHub only starts `workflow_run`-triggered workflows when the observer workflow file exists on the repository's default branch. Therefore, this implementation remains inactive until its pull request is reviewed and merged to `main`. Do not treat the presence of this file on a feature branch as an active automation.

## Remaining autonomy stages

1. A1 — CI event observability: this workflow.
2. A2 — durable task queue, dependency state, idempotency, and conflict locks.
3. A3 — isolated worker with strict task/file allowlists and draft-PR publishing.
4. A4 — optional AI execution adapter, only after explicit provider, secret, data-handling, and cost approval.
5. A5 — hardening, bounded retries, recovery, and operational monitoring.

A1 does not satisfy the autonomous-agent acceptance criteria by itself. The POS app remains offline-only, and no merge/deploy/release is automated.
