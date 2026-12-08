#!/usr/bin/env bash
# Downloads the offline voice models into app/src/main/assets. Run once before building.
set -euo pipefail
cd "$(dirname "$0")/.."
ASSETS=app/src/main/assets
BASE=https://alphacephei.com/vosk/models
mkdir -p "$ASSETS"

fetch() { # <model name> <asset folder>
  if [ -d "$ASSETS/$2" ]; then echo "$2 already present"; return 0; fi
  local tmp
  tmp=$(mktemp -d)
  curl -fL --retry 3 -o "$tmp/model.zip" "$BASE/$1.zip"
  unzip -q "$tmp/model.zip" -d "$tmp/out"
  mv "$tmp/out/$1" "$ASSETS/$2"
  rm -rf "$tmp"
}

# Required: wake word "हिमांशु".
fetch vosk-model-small-hi-0.22 model-wake
# Optional: owner voice verification. Without it the app falls back to PIN / fingerprint.
fetch vosk-model-spk-0.4 model-spk || echo "::warning::Speaker model download failed; voice verification will be unavailable."
