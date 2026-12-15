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
# The Actions log/artifact CDN is not reachable in every environment. GitHub
# also truncates individual annotations, so put useful diagnostic lines before
# a small tail instead of losing a compiler error behind a long stack trace.
if [ "${GITHUB_ACTIONS:-}" = "true" ]; then
  if [ "$(wc -c < "$LOG")" -le 2600 ]; then
    details=$(cat -- "$LOG")
  else
    causes=$(grep -E '^[[:space:]]*Caused by:' "$LOG" | tail -n 4 | tail -c 900 || true)
    highlights=$(grep -E -m 8 -A 3 '(^FAILURE:|^\* What went wrong:|(^|[[:space:]])error:|^> Task .* FAILED|(^|[[:space:]])Caused by:|(^|[[:space:]])(Could not|Execution failed))' "$LOG" | head -c 1800 || true)
    details="${causes:+[nested causes]$'\n'$causes$'\n'}${highlights:+$highlights$'\n'}[log tail]$(tail -c 600 -- "$LOG")"
  fi
  details=${details//'%'/'%25'}
  details=${details//$'\r'/'%0D'}
  details=${details//$'\n'/'%0A'}
  # Leave room for the title and avoid emitting a partial percent escape.
  details=${details:0:3300}
  if [[ "$details" =~ %([[:xdigit:]])?$ ]]; then details=${details%"${BASH_REMATCH[0]}"}; fi
  printf '::error title=Command failed (exit %s) - log tail::%s\n' "$status" "$details" >&2
fi
exit "$status"
