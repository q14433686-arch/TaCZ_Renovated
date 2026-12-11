#!/usr/bin/env bash
# Provision the GitHub Actions runner for the headless client smoke (xvfb + software GL).
# Adapted from the 26.3 line's scripts/install_client_smoke_deps.sh (same dependency list,
# same bounded-timeout approach). Keep this file honest: it installs display/GL plumbing,
# not gameplay correctness.
set -euo pipefail

packages=(mesa-vulkan-drivers vulkan-tools x11-utils xauth xvfb)

missing=()
for package in "${packages[@]}"; do
    if [[ $(dpkg-query -W -f='${Status}' "$package" 2>/dev/null || true) != 'install ok installed' ]]; then
        missing+=("$package")
    fi
done
if (( ${#missing[@]} == 0 )); then echo 'Client smoke packages already installed'; exit 0; fi

echo "Missing client smoke packages: ${missing[*]}"
apt=(sudo env DEBIAN_FRONTEND=noninteractive apt-get -o Acquire::Retries=0 -o Acquire::ForceIPv4=true -o Acquire::http::Timeout=10 -o Acquire::https::Timeout=10 -o DPkg::Lock::Timeout=30)
if timeout --kill-after=10s 85s "${apt[@]}" install --no-install-recommends -y "${missing[@]}"; then
    echo 'Client smoke packages installed'
    exit 0
fi

# Recheck: if the packages are still missing after the timeout, fail honestly.
still_missing=()
for package in "${packages[@]}"; do
    if [[ $(dpkg-query -W -f='${Status}' "$package" 2>/dev/null || true) != 'install ok installed' ]]; then
        still_missing+=("$package")
    fi
done
if (( ${#still_missing[@]} > 0 )); then
    echo "Client smoke packages are NOT installed (mirror timed out): ${still_missing[*]}" >&2
    echo 'The smoke will likely fail at launch; see docs/records/CLIENT_SMOKE_CI_20261211.md' >&2
    exit 1
fi
