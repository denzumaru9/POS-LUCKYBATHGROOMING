#!/usr/bin/env bash
set -euo pipefail
# Create a logical LOCAL commit. Do not push here; push the completed batch once.
if [[ $# -lt 1 ]]; then
  echo 'Usage: scripts/commit-batch.sh "commit message" [path ... | --all]' >&2
  exit 2
fi
message="$1"; shift
if [[ -z "$message" ]]; then echo 'Commit message cannot be empty.' >&2; exit 2; fi
branch="$(git branch --show-current)"
if [[ "$branch" == "main" || "$branch" == "master" ]]; then
  echo "Refusing to commit on protected/default branch: $branch" >&2
  exit 1
fi
if [[ $# -eq 0 ]]; then
  echo 'Specify paths to stage, or use --all after reviewing the complete diff.' >&2
  exit 2
elif [[ "$1" == "--all" ]]; then
  if [[ $# -ne 1 ]]; then echo '--all cannot be combined with paths.' >&2; exit 2; fi
  git add -A
else
  git add -- "$@"
fi
if git diff --cached --quiet; then
  echo 'No staged changes to commit.' >&2
  exit 1
fi
echo 'Staged diff summary:'
git diff --cached --stat
git commit -m "$message"
echo 'Local commit created. Keep batching; do not push until the coherent checkpoint is ready.'
