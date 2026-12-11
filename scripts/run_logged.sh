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
if "$@" 2>&1 | tee -a "$LOG"; then
  exit 0
else
  status=$?
fi
# The Actions log/artifact CDN is not reachable in every environment. Surface a
# bounded tail as one annotation too; keep the original command's failure status.
if [ "${GITHUB_ACTIONS:-}" = "true" ]; then
  details=$(tail -c 12000 -- "$LOG")
  details=${details//'%'/'%25'}
  details=${details//$'\r'/'%0D'}
  details=${details//$'\n'/'%0A'}
  printf '::error title=Command failed (exit %s) - log tail::%s\n' "$status" "$details" >&2
fi
exit "$status"
