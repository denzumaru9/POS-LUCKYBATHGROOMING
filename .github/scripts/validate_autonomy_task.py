#!/usr/bin/env python3
"""Validate autonomy task issues without modifying GitHub state."""

from __future__ import annotations

import json
import os
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

REQUIRED_SECTIONS = (
    "Objective", "Acceptance Criteria", "Allowed Paths", "Dependencies",
    "Risk", "Validation", "Approval Required",
)
ISSUE_REF = re.compile(r"(?<![A-Za-z0-9_])#([1-9][0-9]*)(?![0-9])")


class ValidationError(Exception):
    pass


def api_get(url: str, token: str):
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
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        if exc.code == 404:
            raise ValidationError("A referenced issue was not found or is inaccessible.")
        raise ValidationError(f"GitHub API request failed: HTTP {exc.code}.")
    except (urllib.error.URLError, TimeoutError) as exc:
        raise ValidationError(f"GitHub API request could not be completed: {exc}.")


def parse_sections(body: str) -> dict[str, str]:
    sections: dict[str, list[str]] = {}
    current: str | None = None
    for line in body.splitlines():
        if line.startswith("## "):
            current = line[3:].strip()
            sections.setdefault(current, [])
        elif current is not None:
            sections[current].append(line)
    return {key: "\n".join(lines).strip() for key, lines in sections.items()}


def dependency_state(repo: str, number: int, token: str) -> str:
    payload = api_get(f"https://api.github.com/repos/{repo}/issues/{number}", token)
    if "pull_request" in payload:
        raise ValidationError(f"Dependency #{number} is a pull request; only issues are supported.")
    return str(payload.get("state", "unknown"))


def validate(issue: dict, repo: str, token: str) -> tuple[str, list[str], list[str]]:
    if not str(issue.get("title", "")).startswith("[AUTONOMY]"):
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
            errors.append("Dependencies must be 'None' or only issue references such as #42.")
        else:
            dependencies = [int(value) for value in matches]
            if len(dependencies) != len(set(dependencies)):
                errors.append("Duplicate dependency references are not allowed.")
            if int(issue.get("number", 0)) in dependencies:
                errors.append("A task cannot depend on itself.")

    if errors:
        return "INVALID", errors, []

    open_dependencies = [
        number for number in dependencies
        if dependency_state(repo, number, token) != "closed"
    ]
    if open_dependencies:
        notes.append("Open dependencies: " + ", ".join(f"#{n}" for n in open_dependencies))
        return "BLOCKED", [], notes

    notes.append("All dependencies are closed." if dependencies else "No dependencies declared.")
    notes.append(f"Risk recorded as: {risk}; this does not authorize execution.")
    return "READY_FOR_REVIEW", [], notes


def open_autonomy_tasks(repo: str, token: str) -> list[dict]:
    tasks: list[dict] = []
    page = 1
    while True:
        url = f"https://api.github.com/repos/{repo}/issues?state=open&per_page=100&page={page}"
        batch = api_get(url, token)
        if not isinstance(batch, list):
            raise ValidationError("GitHub returned an unexpected issue-list response.")
        tasks.extend(
            item for item in batch
            if "pull_request" not in item
            and str(item.get("title", "")).startswith("[AUTONOMY]")
        )
        if len(batch) < 100:
            break
        page += 1
    return tasks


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
        # Closing any issue may satisfy dependencies, so re-evaluate the open queue.
        targets = open_autonomy_tasks(repo, token) if event.get("action") == "closed" else [issue]
        reports = []
        invalid_found = False
        for task in targets:
            status, errors, notes = validate(task, repo, token)
            invalid_found = invalid_found or status == "INVALID"
            reports.append((task, status, errors, notes))
    except ValidationError as exc:
        reports = [(issue, "BLOCKED", [str(exc)], [])]
        invalid_found = False

    output: list[str] = ["## Autonomy task coordinator", ""]
    if event.get("action") == "closed":
        output.append("Queue re-evaluation triggered by an issue closure.")
    for task, status, errors, notes in reports:
        output += [
            "",
            f"### Issue #{task.get('number', '?')}: {task.get('title', '(untitled)')}",
            f"- **Result:** {status}",
            f"- **Issue:** {task.get('html_url', '')}",
        ]
        if errors:
            output += ["- **Validation errors:**"] + [f"  - {item}" for item in errors]
        if notes:
            output += ["- **Notes:**"] + [f"  - {item}" for item in notes]
    output += [
        "",
        "> Read-only result. READY_FOR_REVIEW is not authorization to execute, merge, deploy, or release.",
        "",
    ]

    rendered = "\n".join(output)
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as handle:
            handle.write(rendered)
    print(rendered)
    return 1 if invalid_found else 0


if __name__ == "__main__":
    raise SystemExit(main())
