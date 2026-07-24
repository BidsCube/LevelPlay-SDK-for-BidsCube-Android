#!/usr/bin/env bash
# Verify a clean git-archive ZIP contains no build artifacts or secrets.
set -euo pipefail
ZIP="${1:?usage: verify-clean-archive.sh <zip>}"
BAD=$(unzip -l "$ZIP" | grep -E '(^|/)(\.git|\.gradle|build/|local\.properties|keys/|__MACOSX|\.DS_Store|/\._)' || true)
if [[ -n "$BAD" ]]; then
  echo "Archive contains forbidden paths:"
  echo "$BAD"
  exit 1
fi
echo "OK: $ZIP is clean"
