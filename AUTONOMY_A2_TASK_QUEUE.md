# Autonomy A2 — Durable Task Queue and Deterministic Coordinator

Status: implementation prepared on an isolated branch; activation awaits review and merge to `main`.

## Design decision

Use GitHub Issues as the durable task records. This avoids introducing a database, external service, paid infrastructure, or runtime dependency into LuckyPet POS. Each task is an issue whose title begins with `[AUTONOMY]` and whose body follows the task contract below.

The coordinator is deliberately read-only. It validates task structure, checks referenced dependencies through GitHub's read API, and writes a readiness report to the Actions step summary. It does not edit issues, add labels, assign workers, change code, create branches, or launch an implementation worker.

## Required task fields

Every task issue must contain these headings with non-empty content:

- `## Objective`
- `## Acceptance Criteria`
- `## Allowed Paths`
- `## Dependencies`
- `## Risk`
- `## Validation`
- `## Approval Required`

Risk must be exactly `low`, `medium`, or `high`. Dependencies must be `None` or GitHub issue references such as `#42`. Dependencies are considered satisfied only when the referenced issue is closed. Cross-repository references and self-dependencies are not supported.

## Readiness rules

1. A non-`[AUTONOMY]` issue is ignored.
2. Missing or malformed required fields produce `INVALID`.
3. Any open dependency produces `BLOCKED`.
4. An issue with all required fields and all dependencies closed is `READY_FOR_REVIEW` — not permission to execute.
5. Closed task issues are reported as `CLOSED`, not reopened or modified by automation.

High-risk tasks may be recorded, but the coordinator never authorizes them. Security, authentication/authorization, encryption, backup/restore, destructive migrations, financial rules, wages, pricing, refunds, and data deletion still require explicit owner approval as defined in `AUTONOMY_ARCHITECTURE.md`.

## Security model

- Triggers only on GitHub Issue lifecycle events.
- Workflow permissions are limited to `contents: read` and `issues: read`.
- No write token, secret, model provider, API key, external service, or paid runner is added.
- Issue text is parsed as data; it is never evaluated or executed as code or shell.
- Dependency lookups are restricted to issue numbers in the same repository.
- Concurrency is keyed by issue number and does not cancel an in-progress report.
- No customer records, transaction data, credentials, or secrets belong in task issues.

## Activation and acceptance

The workflow file must exist on `main` before GitHub will run its issue-event workflow. Until the draft PR is reviewed and merged, this implementation is inactive.

A2 is accepted when a valid task is reported ready, a malformed task is reported invalid, an open dependency blocks a task, a closed dependency satisfies it, and the workflow makes no repository or issue mutations. A2 does not yet implement an autonomous coding worker; that is a separate A3 stage.
