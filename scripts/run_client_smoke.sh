#!/usr/bin/env bash
# Headless client boot smoke — the 26.3-style in-game verification path, adapted to the
# NeoForge 26.2 line. Run inside xvfb (e.g. `xvfb-run -a bash scripts/run_client_smoke.sh`).
#
# What it proves: the real client boots in CI under software GL, the mod loads, client setup
# completes and the renderer produces frames, and the smoke verdict marker appears in the log.
#
# What it does NOT prove: world join, held-gun rendering, particles/scopes/physics/GPU. Those
# need the 26.3-style Fabric client gametest harness, which this NeoForge line does not ship.
# Do not read a green run as a gameplay PASS. See docs/records/CLIENT_SMOKE_CI_20261211.md.
set -euo pipefail

LOG="${RUNNER_TEMP:-/tmp}/tacz-client.log"
RMSGDIR="${RUNNER_TEMP:-/tmp}"
rm -f "$LOG"

shopt -s nullglob
# Mesa Lavapipe software Vulkan ICD (optional; GL fallback still works).
icds=(/usr/share/vulkan/icd.d/lvp_icd*.json)
if (( ${#icds[@]} > 0 )); then
    export VK_DRIVER_FILES="${icds[0]}"
    echo "Using software Vulkan ICD: ${icds[0]}"
else
    echo 'No Mesa Lavapipe ICD found; relying on Mesa software GL via xvfb' >&2
fi

export XDG_RUNTIME_DIR="${XDG_RUNTIME_DIR:-$RMSGDIR/tacz-xdg}"
install -d -m 700 "$XDG_RUNTIME_DIR"
export SDL_VIDEO_DRIVER="${SDL_VIDEO_DRIVER:-x11}"
export LIBGL_ALWAYS_SOFTWARE="${LIBGL_ALWAYS_SOFTWARE:-true}"
export ALSOFT_DRIVERS="${ALSOFT_DRIVERS:-null}"
export TACZ_SMOKE=1

# Fresh run dir per CI run.
./gradlew --version >/dev/null 2>&1

# setsid so the whole Gradle/Java process group can be killed cleanly.
# ci-central.init.gradle avoids transient Maven Central 429s in CI (same mechanism as the 26.3 line).
setsid ./gradlew runClient --console=plain --stacktrace --init-script scripts/ci-central.init.gradle >"$LOG" 2>&1 &
runner_pid=$!

ok=0
for _ in $(seq 1 140); do  # ~14 minutes max, checking every 6s
    if grep -Fq 'PORT_SMOKE_CLIENT: complete' "$LOG" 2>/dev/null; then
        ok=1
        break
    fi
    if ! kill -0 "$runner_pid" 2>/dev/null; then
        echo 'Gradle/client process exited before the smoke verdict' >&2
        break
    fi
    sleep 6
done

# Terminate the whole process group (Gradle, toolchains, and the game java process).
kill -TERM -- -"$runner_pid" 2>/dev/null || true
sleep 10
kill -KILL -- -"$runner_pid" 2>/dev/null || true
wait "$runner_pid" 2>/dev/null || true

echo "--- PORT_SMOKE_CLIENT markers ---"
grep -E 'PORT_SMOKE_CLIENT:' "$LOG" || true

if [[ "$ok" != 1 ]]; then
    echo
    echo 'CLIENT SMOKE FAIL (boot): no PORT_SMOKE_CLIENT: complete marker in the client log.' >&2
    echo "Change of flags: TACZ_SMOKE=1, xvfb, software GL are all required." >&2
    echo "--- log tail ---" >&2
    tail -n 120 "$LOG" >&2
    exit 1
fi

echo
echo 'CLIENT SMOKE PASS (boot only; no world join / no rendering PASS — see docs)'
exit 0
