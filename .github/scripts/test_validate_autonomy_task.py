import unittest
from unittest.mock import patch

import validate_autonomy_task as validator


def task(body: str, number: int = 17) -> dict:
    return {
        "number": number,
        "title": "[AUTONOMY] Test task",
        "body": body,
        "state": "open",
        "html_url": "https://github.com/example/repo/issues/17",
    }


VALID_BODY = """## Objective
Deliver one bounded outcome.

## Acceptance Criteria
A verifiable result exists.

## Allowed Paths
docs/example.md

## Dependencies
None

## Risk
low

## Validation
Review the diff.

## Approval Required
None
"""


class AutonomyTaskValidatorTests(unittest.TestCase):
    def test_valid_task_without_dependencies_is_ready_for_review(self):
        status, errors, _ = validator.validate(task(VALID_BODY), "example/repo", "token")
        self.assertEqual(status, "READY_FOR_REVIEW")
        self.assertEqual(errors, [])

    def test_missing_required_section_is_invalid(self):
        body = VALID_BODY.replace("## Approval Required\nNone\n", "")
        status, errors, _ = validator.validate(task(body), "example/repo", "token")
        self.assertEqual(status, "INVALID")
        self.assertTrue(any("Approval Required" in error for error in errors))

    def test_open_dependency_blocks_task(self):
        body = VALID_BODY.replace("## Dependencies\nNone", "## Dependencies\n#12")
        with patch.object(validator, "dependency_state", return_value="open"):
            status, errors, notes = validator.validate(task(body), "example/repo", "token")
        self.assertEqual(status, "BLOCKED")
        self.assertEqual(errors, [])
        self.assertTrue(any("#12" in note for note in notes))

    def test_closed_dependency_allows_review_readiness(self):
        body = VALID_BODY.replace("## Dependencies\nNone", "## Dependencies\n#12")
        with patch.object(validator, "dependency_state", return_value="closed"):
            status, errors, _ = validator.validate(task(body), "example/repo", "token")
        self.assertEqual(status, "READY_FOR_REVIEW")
        self.assertEqual(errors, [])

    def test_duplicate_and_self_dependencies_are_invalid(self):
        body = VALID_BODY.replace("## Dependencies\nNone", "## Dependencies\n#17, #17")
        status, errors, _ = validator.validate(task(body), "example/repo", "token")
        self.assertEqual(status, "INVALID")
        self.assertTrue(any("Duplicate" in error for error in errors))
        self.assertTrue(any("itself" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
