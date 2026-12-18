#!/usr/bin/env bash
set -euo pipefail
# Push the accumulated local feature batch once. Does not merge or deploy.
branch="$(git branch --show-current)"
if [[ -z "$branch" || "$branch" == "main" || "$branch" == "master" ]]; then
  echo "Refusing push from detached HEAD or protected/default branch: $branch" >&2
  exit 1
fi
if ! git diff --quiet || ! git diff --cached --quiet; then
  echo 'Working tree/index is not clean. Commit reviewed changes first.' >&2
  exit 1
fi
upstream="$(git rev-parse --abbrev-ref --symbolic-full-name '@{upstream}' 2>/dev/null || true)"
if [[ -z "$upstream" ]]; then
  echo "No upstream configured for $branch. Set the intended upstream explicitly before using this helper." >&2
  exit 1
fi
ahead="$(git rev-list --count "${upstream}..HEAD")"
if [[ "$ahead" -eq 0 ]]; then
  echo "No local commits ahead of $upstream; nothing to push." >&2
  exit 1
fi
if [[ "$ahead" -lt 2 && "${ALLOW_SINGLE_COMMIT_PUSH:-0}" != "1" ]]; then
  echo 'Batch guard: found only one local commit to push.' >&2
  echo 'Normal workflow requires >=2 logical local commits in a coherent batch.' >&2
  echo 'For a justified hotfix/standalone checkpoint only: ALLOW_SINGLE_COMMIT_PUSH=1 scripts/push-batch.sh' >&2
  exit 1
fi
echo "Branch: $branch | Upstream: $upstream | Local commits in batch: $ahead"
echo 'Commits to push:'
git log --oneline "${upstream}..HEAD"
echo 'Installing/verifying the repository batch guard...'
bash scripts/install-batch-hooks.sh
echo 'Pushing the accumulated batch once...'
git push
