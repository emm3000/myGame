#!/usr/bin/env bash
set -euo pipefail

folder="${1:?usage: build-native-image.sh <folder>}"

docker build --progress plain --build-arg "NATIVE_BUILD_LIMITS=-J-Xmx10g --parallelism=4" \
  --tag backend-native "$folder/apps/backend"
