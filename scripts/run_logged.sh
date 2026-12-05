#!/usr/bin/env bash
# Run a command while preserving both its output and its failure status.
set -euo pipefail
if [ "$#" -lt 2 ]; then
  echo "usage: $0 LOG COMMAND [ARG ...]" >&2
  exit 2
fi
LOG=$1
shift
mkdir -p "$(dirname "$LOG")"
printf 'commit: %s\n' "${BUILD_COMMIT:-unknown}" > "$LOG"
"$@" 2>&1 | tee -a "$LOG"
