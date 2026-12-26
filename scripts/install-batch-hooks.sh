#!/usr/bin/env bash
set -euo pipefail
hook_path="$(git rev-parse --git-path hooks/pre-push)"
marker="# LUCKYPET_POS_BATCH_PUSH_GUARD"
if [[ -f "$hook_path" ]] && grep -q "$marker" "$hook_path"; then
  echo "LuckyPet POS batch pre-push guard already installed."
  exit 0
fi
if [[ -f "$hook_path" ]]; then
  echo "A pre-push hook already exists at $hook_path; refusing to overwrite it." >&2
  echo "Review and chain the existing hook manually, then retry." >&2
  exit 1
fi
mkdir -p "$(dirname "$hook_path")"
cat > "$hook_path" <<'HOOK'
#!/usr/bin/env bash
set -euo pipefail
# LUCKYPET_POS_BATCH_PUSH_GUARD
branch="$(git branch --show-current)"
if [[ -z "$branch" || "$branch" == "main" || "$branch" == "master" ]]; then
  echo "LuckyPet POS guard: refusing push from detached HEAD or protected/default branch: $branch" >&2
  exit 1
fi
if [[ "${ALLOW_SINGLE_COMMIT_PUSH:-0}" == "1" ]]; then
  echo "LuckyPet POS guard: single-commit exception explicitly enabled; ensure its reason is recorded."
  exit 0
fi
upstream="$(git rev-parse --abbrev-ref --symbolic-full-name '@{upstream}' 2>/dev/null || true)"
if [[ -z "$upstream" ]]; then
  echo "LuckyPet POS guard: branch has no upstream. Set its intended tracking branch and use scripts/push-batch.sh." >&2
  exit 1
fi
ahead="$(git rev-list --count "${upstream}..HEAD")"
if [[ "$ahead" -lt 2 ]]; then
  echo "LuckyPet POS guard: normal push requires at least 2 logical local commits in a batch; found $ahead." >&2
  echo "For a justified hotfix/checkpoint: ALLOW_SINGLE_COMMIT_PUSH=1 git push (record the reason)." >&2
  exit 1
fi
echo "LuckyPet POS guard: allowing batch push of $ahead local commits from $branch."
HOOK
chmod +x "$hook_path"
echo "Installed local pre-push guard at $hook_path."
echo "It blocks ordinary one-commit pushes, including direct git push. Local hook is not versioned; rerun after recreating Codespaces."
