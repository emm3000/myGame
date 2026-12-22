#!/usr/bin/env bash
set -euo pipefail

folder="${1:?usage: native-inputs.sh <folder> <build-arguments>}"
build_arguments="${2:?usage: native-inputs.sh <folder> <build-arguments>}"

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

git ls-files -z -- "${inputs[@]}" | git checkout-index -z --stdin --prefix="$folder/"
printf '%s\n%s\n' "$build_arguments" "$listing" | git hash-object --stdin
