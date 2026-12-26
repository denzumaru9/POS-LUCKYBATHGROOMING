#!/usr/bin/env bash
set -euo pipefail
# Isolated integration test for the local pre-push batch guard.
# Uses a temporary local bare remote; does not touch the user's repository remote.
script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
temp_root="$(mktemp -d)"
trap 'rm -rf "$temp_root"' EXIT
remote_repo="$temp_root/remote.git"
work_repo="$temp_root/work"
git init --bare "$remote_repo" >/dev/null
git init -b feature/batch-guard-test "$work_repo" >/dev/null
cd "$work_repo"
git config user.name "LuckyPet POS Guard Test"
git config user.email "guard-test@example.invalid"
git remote add origin "$remote_repo"
printf 'seed\n' > guard-test.txt
git add guard-test.txt
git commit -m "seed branch" >/dev/null
git push -u origin HEAD >/dev/null
bash "$script_dir/install-batch-hooks.sh"
printf 'single commit\n' >> guard-test.txt
git add guard-test.txt
git commit -m "single local change" >/dev/null
if git push >/dev/null 2>&1; then
  echo "FAIL: guard allowed an ordinary one-commit push." >&2
  exit 1
fi
echo "PASS: ordinary one-commit push is blocked."
ALLOW_SINGLE_COMMIT_PUSH=1 git push >/dev/null
echo "PASS: explicit single-commit exception works."
printf 'batch change one\n' >> guard-test.txt
git add guard-test.txt
git commit -m "batch change one" >/dev/null
printf 'batch change two\n' >> guard-test.txt
git add guard-test.txt
git commit -m "batch change two" >/dev/null
git push >/dev/null
echo "PASS: multi-commit batch push succeeds."
echo "All batch push guard checks passed."
