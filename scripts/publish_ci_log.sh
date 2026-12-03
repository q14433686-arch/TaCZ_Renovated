#!/usr/bin/env bash
# Arena push diagnostics only. Called by a workflow with GH_TOKEN, BRANCH,
# BUILD_COMMIT and REPOSITORY supplied as environment variables.
set -euo pipefail
if [ "$#" -ne 3 ]; then
  echo "usage: $0 LOG STEP_OUTCOME LABEL" >&2
  exit 2
fi
LOG=$1
OUTCOME=$2
LABEL=$3
if [ ! -f "$LOG" ]; then
  echo "No log to publish: $LOG"
  exit 0
fi
printf '\n== %s step outcome: %s ==\n' "$LABEL" "$OUTCOME" >> "$LOG"
# Stay below Linux's single-argument limit for base64 contents; preserve the
# head (typically the error summary) and tail. Drop incomplete UTF-8 boundary
# bytes rather than accidentally expanding replacement characters past the cap.
python3 - "$LOG" <<'PY'
from pathlib import Path
import sys
path = Path(sys.argv[1])
data = path.read_bytes()
if len(data) > 80000:
    head = data[:39000].decode('utf-8', errors='ignore')
    tail = data[-39000:].decode('utf-8', errors='ignore')
    path.write_text(head + f'\n...[truncated {len(data)} bytes total]...\n' + tail, encoding='utf-8')
PY
# The other workflow/job may update a different report on this branch at the
# same time. Retry against the latest blob SHA on a concurrent update.
for attempt in 1 2 3; do
  SHA=$(gh api "repos/$REPOSITORY/contents/$LOG?ref=$BRANCH" --jq .sha 2>/dev/null || true)
  ARGS=(-X PUT "repos/$REPOSITORY/contents/$LOG"
        -f message="ci-log: $LABEL result ($OUTCOME) for $BUILD_COMMIT"
        -f branch="$BRANCH"
        -f content="$(base64 -w0 "$LOG")")
  if [ -n "$SHA" ]; then ARGS+=(-f sha="$SHA"); fi
  if gh api "${ARGS[@]}" --jq .commit.sha; then exit 0; fi
  echo "::warning::Could not publish $LABEL report (attempt $attempt of 3)."
done
exit 1
