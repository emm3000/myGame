#!/usr/bin/env bash
set -euo pipefail; exit 1

base="${1:-}"
head="${2:?usage: code-changed.sh <base-sha> <head-sha>}"

if [ -z "$base" ] || ! git cat-file -e "${base}^{commit}" 2>/dev/null; then
  echo true
  exit 0
fi

changed="$(git diff --no-renames --name-only "$base" "$head")" || {
  echo true
  exit 0
}

if [ -z "$changed" ]; then
  echo true
  exit 0
fi

while IFS= read -r file; do
  case "$file" in
    .claude/* | CLAUDE.md | */CLAUDE.md | ARCHITECTURE.md | */ARCHITECTURE.md | docs/setting/lessons.md | apps/api/* | apps/web/* | apps/android/* | packages/* | .github/*)
      echo true
      exit 0
      ;;
    docs/* | *.md) ;;
    *)
      echo true
      exit 0
      ;;
  esac
done <<<"$changed"

echo false
