#!/usr/bin/env bash
set -euo pipefail

folder="${1:?usage: native-inputs.sh <folder>}"

inputs=(
  apps/backend
  ':(exclude)apps/backend/ARCHITECTURE.md'
  ':(exclude)apps/backend/CLAUDE.md'
  ':(exclude)apps/backend/app/src/test'
  ':(exclude)apps/backend/core/src/test'
  ':(exclude)apps/backend/core/src/testFixtures'
)

listing="$(git ls-files --stage -- "${inputs[@]}")"
if [ -z "$listing" ]; then
  echo "no file of apps/backend is tracked here" >&2
  exit 1
fi

build_command="$(git ls-files --stage -- .github/scripts/build-native-image.sh)"
if [ -z "$build_command" ]; then
  echo "build-native-image.sh is not tracked here" >&2
  exit 1
fi

git ls-files -z -- "${inputs[@]}" | git checkout-index -z --stdin --prefix="$folder/"
printf '%s\n%s\n' "$build_command" "$listing" | git hash-object --stdin
