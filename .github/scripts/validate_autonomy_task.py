#!/usr/bin/env python3
"""Validate an autonomy task issue without modifying GitHub state."""

from __future__ import annotations

import json
import os
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

REQUIRED_SECTIONS = (
    "Objective",
    "Acceptance Criteria",
    "Allowed Paths",
    "Dependencies",
    "Risk",
    "Validation",
    "Approval Required",
)
ISSUE_REF = re.compile(r"(?<![A-Za-z0-9_])#([1-9][0-9]*)(?![0-9])")


class ValidationError(Exception):
    pass


def parse_sections(body: str) -> dict[str, str]:
    sections: dict[str, list[str]] = {}
    current: str | None = None
    for line in body.splitlines():
        if line.startswith("## "):
            heading = line[3:].strip()
            current = heading
            sections.setdefault(heading, [])
        elif current is not None:
            sections[current].append(line)
    return {key: "\n".join(lines).strip() for key, lines in sections.items()}


def dependency_state(repo: str, number: int, token: str) -> str:
    url = f"https://api.github.com/repos/{repo}/issues/{number}"
    request = urllib.request.Request(
        url,
        headers={
            "Accept": "application/vnd.github+json",
            "Authorization": f"Bearer {token}",
            "X-GitHub-Api-Version": "2022-11-28",
        },
    )
    try:
        with urllib.request.urlopen(request, timeout=15) as response:
            payload = json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        if exc.code == 404:
            raise ValidationError(f"Dependency issue #{number} was not found or is inaccessible.")
        raise ValidationError(f"GitHub API lookup failed for dependency #{number}: HTTP {exc.code}.")
    except (urllib.error.URLError, TimeoutError) as exc:
        raise ValidationError(f"Could not verify dependency #{number}: {exc}.")
    if "pull_request" in payload:
        raise ValidationError(f"Dependency #{number} is a pull request; only issue dependencies are supported.")
    return str(payload.get("state", "unknown"))


def validate(issue: dict, repo: str, token: str) -> tuple[str, list[str], list[str]]:
    title = str(issue.get("title", ""))
    if not title.startswith("[AUTONOMY]"):
        return "IGNORED", [], []

    errors: list[str] = []
    notes: list[str] = []
    sections = parse_sections(str(issue.get("body") or ""))

    for heading in REQUIRED_SECTIONS:
        if not sections.get(heading, "").strip():
            errors.append(f"Missing or empty section: ## {heading}")

    risk = sections.get("Risk", "").strip().lower()
    if risk and risk not in {"low", "medium", "high"}:
        errors.append("Risk must be exactly: low, medium, or high.")

    dependencies_text = sections.get("Dependencies", "").strip()
    dependencies: list[int] = []
    if dependencies_text and dependencies_text.lower() != "none":
        matches = ISSUE_REF.findall(dependencies_text)
        residue = ISSUE_REF.sub("", dependencies_text)
        residue = re.sub(r"[\s,;\-•*]+", "", residue)
        if not matches or residue:
            errors.append("Dependencies must be 'None' or a list containing only same-repository issue references such as #42.")
        else:
            dependencies = [int(value) for value in matches]
            if len(dependencies) != len(set(dependencies)):
                errors.append("Duplicate dependency references are not allowed.")
            if int(issue.get("number", 0)) in dependencies:
                errors.append("A task cannot depend on itself.")

    if errors:
        return "INVALID", errors, notes

    if str(issue.get("state", "open")) == "closed":
        return "CLOSED", [], notes

    open_dependencies: list[int] = []
    for number in dependencies:
        state = dependency_state(repo, number, token)
        if state != "closed":
            open_dependencies.append(number)

    if open_dependencies:
        notes.append("Open dependencies: " + ", ".join(f"#{n}" for n in open_dependencies))
        return "BLOCKED", [], notes

    if dependencies:
        notes.append("All dependencies are closed.")
    else:
        notes.append("No dependencies declared.")
    notes.append(f"Risk recorded as: {risk}. Risk level does not grant execution approval.")
    return "READY_FOR_REVIEW", [], notes


def main() -> int:
    event_path = os.environ.get("GITHUB_EVENT_PATH")
    repo = os.environ.get("GITHUB_REPOSITORY", "")
    token = os.environ.get("GITHUB_TOKEN", "")
    if not event_path or not repo or not token:
        print("Required GitHub event context is unavailable.", file=sys.stderr)
        return 2

    event = json.loads(Path(event_path).read_text(encoding="utf-8"))
    issue = event.get("issue")
    if not isinstance(issue, dict):
        print("No issue payload found; nothing to validate.")
        return 0

    try:
        status, errors, notes = validate(issue, repo, token)
    except ValidationError as exc:
        status, errors, notes = "BLOCKED", [str(exc)], []

    summary = [
        f"## Autonomy task coordinator — issue #{issue.get('number', '?')}",
        "",
        f"- **Task:** {issue.get('title', '(untitled)')}",
        f"- **Result:** {status}",
        f"- **Issue:** {issue.get('html_url', '')}",
        "",
    ]
    if errors:
        summary += ["### Validation errors", *[f"- {item}" for item in errors], ""]
    if notes:
        summary += ["### Notes", *[f"- {item}" for item in notes], ""]
    summary += [
        "> Read-only result. READY_FOR_REVIEW is not authorization to execute, merge, deploy, or release.",
        "",
    ]

    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as handle:
            handle.write("\n".join(summary))
    print("\n".join(summary))
    return 1 if status == "INVALID" else 0


if __name__ == "__main__":
    raise SystemExit(main())
