#!/usr/bin/env python3
"""Run the documented, deliberately isolated 26.3 contract suite (not a Gradle build)."""

from __future__ import annotations

import argparse
from datetime import datetime, timezone
from email.utils import parsedate_to_datetime
import hashlib
import json
import math
import os
from pathlib import Path
import re
import shlex
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
ISOLATED = ROOT / "tests/isolated"
LUAJ = ROOT / "libs/luaj-jse-3.0.1.jar"
# Maven Central gson 2.13.2; corroborated by JetBrains Kotlin and OpenSearch
# dependency verification metadata. A user-supplied directory is explicitly unverified.
GSON_SHA256 = "dd0ce1b55a3ed2080cb70f9c655850cda86c206862310009dcb5e5c95265a5e0"

# Exact Maven Central artifacts. The six JUnit hashes were independently checked
# against reproducible-central's junit-bom-5.12.2.buildinfo, the two support jars
# against LibertyBans, and ASM against Apache Groovy's verification metadata.
# See tests/isolated/README.md.
ARTIFACTS = {
    "junit-jupiter-api-5.12.2.jar": ("org/junit/jupiter/junit-jupiter-api/5.12.2", "cfc017675fd2fb8b54974845fd1d68e2c42534e59a03dde5b0f58ef4e77b22c0793d66f1a4446467caf6b7ce6ad533636ede078507ecbcedfa78ad8d8a831993"),
    "junit-jupiter-engine-5.12.2.jar": ("org/junit/jupiter/junit-jupiter-engine/5.12.2", "430e070046494943b14f4b8337112c1f3c932e20218729c1b023a0ef7d7e8909ef314b841957d5002b42f4e0b07fa0408a0db7a83f89d625c55b5598400b4573"),
    "junit-jupiter-params-5.12.2.jar": ("org/junit/jupiter/junit-jupiter-params/5.12.2", "d2ce4d3bd3d44f0cd8e49aaa6dcfb6a322995a9fc616f733c27290e952adc045897ede39f636392971057d51f14c29e6dc72421b0a78bd026ffbe5d1de191578"),
    "junit-platform-commons-1.12.2.jar": ("org/junit/platform/junit-platform-commons/1.12.2", "633fc69494adde3750ae5003097bbeea1b7d4b68a079f11dac53733ce00eb7e00d1cd5276879ce88a5b1e6889f100b07b422c1f9e575485e86c3cccc8b06dbfa"),
    "junit-platform-engine-1.12.2.jar": ("org/junit/platform/junit-platform-engine/1.12.2", "e240f0a2ac871683fb327d27cf75e1a3887df1316b7a828ff2a17bd496e4fb48ca44b9d49c8bf1164683f155410fddf623a3beaae61608e4af76342eae484edc"),
    "junit-platform-launcher-1.12.2.jar": ("org/junit/platform/junit-platform-launcher/1.12.2", "f2f926a59d2d00c4093625112dfa79e66a6045d3419b510a247bbeb6025d3b3ce03c7d5bb487eb76e4f300f5d85411ba8453d106391d911bf8ce18747b70981f"),
    "opentest4j-1.3.0.jar": ("org/opentest4j/opentest4j/1.3.0", "78fc698a7871bb50305e3657893c10500595f043348d875f57bc39ca4a6a51eda3967b7c8c8a7ec3e8f85f2171bca4aa98823e912e416e87e81c6ba5b70a37c3"),
    "apiguardian-api-1.1.2.jar": ("org/apiguardian/apiguardian-api/1.1.2", "d7ccd0e7019f1a997de39d66dc0ad4efe150428fdd7f4c743c93884f1602a3e90135ad34baea96d5b6d925ad6c0c8487c8e78304f0a089a12383d4a62e2c9a61"),
    "asm-9.9.1.jar": ("org/ow2/asm/asm/9.9.1", "bb43eaca8777c7b2b4bce9fc19f9be5742a736a23415e271643c3e14d3d82f565f6de0e29ebac570ce66b3921ece1ebd4de06abeb633ae28c17891de56973807"),
}

# Explicit list prevents the fixture classes from being mistaken for a full
# project compile. All files below are compiled from the current checkout.
PRODUCTION = [
    "src/main/java/com/tacz/guns/api/entity/ReloadState.java",
    "src/main/java/com/tacz/guns/api/item/IAmmo.java",
    "src/main/java/com/tacz/guns/api/item/IAmmoBox.java",
    "src/main/java/com/tacz/guns/api/item/ammo/AmmoSource.java",
    "src/main/java/com/tacz/guns/api/item/ammo/AmmoSourceProvider.java",
    "src/main/java/com/tacz/guns/api/item/ammo/AmmoSourceRegistry.java",
    "src/main/java/com/tacz/guns/util/GunAmmoUnloadHelper.java",
    "src/main/java/com/tacz/guns/util/GunAttachmentChange.java",
    "src/main/java/com/tacz/guns/client/gameplay/ClientActionTasks.java",
    "src/main/java/com/tacz/guns/client/gameplay/ShotEnvelope.java",
    "src/main/java/com/tacz/guns/client/render/scope/ScopeHullFilter.java",
    "src/main/java/com/tacz/guns/client/render/scope/ScopeClipPolicy.java",
    "src/main/java/com/tacz/guns/client/render/light/SpillField.java",
    "src/main/java/com/tacz/guns/client/renderer/item/FirstPersonRenderMath.java",
    "src/main/java/com/tacz/guns/client/resource/DisplayBake.java",
    "src/main/java/com/tacz/guns/item/MagazineCapacity.java",
    "src/main/java/com/tacz/guns/resource/GunPackVersions.java",
    "src/main/java/com/tacz/guns/resource/manager/AttachmentScriptManager.java",
    "src/main/java/com/tacz/guns/resource/network/GunPackSync.java",
    "src/main/java/com/tacz/guns/util/CycleTaskHelper.java",
    "src/main/java/com/tacz/guns/util/time/GunTime.java",
    "src/main/java/com/tacz/guns/event/PlayerRespawnEvent.java",
    "src/main/java/cn/sh1rocu/tacz/compat/meshloader/render/ScreenRenderTracker.java",
    "src/main/java/com/tacz/guns/util/RenderDistance.java",
    "src/main/java/com/tacz/guns/mixin/client/ScreenExtractMixin.java",
    "src/main/java/com/tacz/guns/mixin/client/GuiExtractMixin.java",
    "src/main/java/com/tacz/guns/mixin/client/GuiRendererMixin.java",
]
EXISTING_TESTS = [
    "src/test/java/com/tacz/guns/client/gameplay/ClientActionTasksTest.java",
    "src/test/java/com/tacz/guns/client/gameplay/ShotEnvelopeTest.java",
    "src/test/java/com/tacz/guns/client/render/scope/ScopeHullFilterTest.java",
    "src/test/java/com/tacz/guns/client/render/light/SpillFieldTest.java",
    "src/test/java/com/tacz/guns/client/renderer/item/FirstPersonRenderMathTest.java",
    "src/test/java/com/tacz/guns/client/resource/DisplayBakeTest.java",
    "src/test/java/com/tacz/guns/item/MagazineCapacityTest.java",
    "src/test/java/com/tacz/guns/resource/GunPackVersionsTest.java",
    "src/test/java/com/tacz/guns/resource/manager/AttachmentScriptManagerTest.java",
    "src/test/java/com/tacz/guns/util/CycleTaskTest.java",
    "src/test/java/com/tacz/guns/util/time/GunTimeTest.java",
    "src/test/java/com/tacz/guns/util/AmmoBoxReplacementTest.java",
    "src/test/java/com/tacz/guns/util/GunAttachmentChangeTest.java",
    "src/test/java/com/tacz/guns/util/RenderDistanceTest.java",
]
API_METHODS = [
    "isReloadingNeedConsumeAmmo", "getNeededAmmoAmount", "getMaxAmmoCount", "getMagExtentLevel",
    "consumeAmmoFromPlayer", "loadMagazineFromReserve", "loadMagazineForRespawn", "transferMagazineFromReserve",
    "finishMagazineReloadFromReserve", "loadChamberFromReserve", "retainPaidRounds", "reloadDebitsReserve",
    "hasAmmoToConsume", "putAmmoInMagazine", "removeAmmoFromMagazine", "getAmmoCountInMagazine",
    "unloadAmmo", "hasAmmoInBarrel", "setAmmoInBarrel", "getBoltByInt", "useInventoryAmmo",
]


class TestSetupError(Exception):
    pass


def run(command: list[str], timeout: int = 120, display: str | None = None) -> None:
    print("+", display or shlex.join(command), flush=True)
    try:
        subprocess.run(command, cwd=ROOT, check=True, timeout=timeout)
    except subprocess.TimeoutExpired as exc:
        raise TestSetupError(f"Command timed out after {timeout}s: {display or command[0]}") from exc
    except subprocess.CalledProcessError as exc:
        raise TestSetupError(f"{display or command[0]} exited {exc.returncode}; see diagnostics above.") from exc


def version(command: list[str], pattern: str, description: str) -> None:
    try:
        result = subprocess.run(command + ["-version"], cwd=ROOT, capture_output=True, text=True, check=True, timeout=20)
    except (OSError, subprocess.SubprocessError) as exc:
        raise TestSetupError(f"Cannot run {description}: {exc}") from exc
    output = (result.stdout + result.stderr).strip()
    match = re.search(pattern, output)
    if not match or int(match.group(1)) != 25:
        raise TestSetupError(f"{description} must be Java 25; got: {output}")
    print(f"{description}: {output.splitlines()[0]}", flush=True)


# Retry only explicit, transient HTTP responses; do not switch download sources.
DOWNLOAD_RETRY_DELAYS = (5, 15, 30)
MAX_RETRY_AFTER = 60


def utc_now() -> datetime:
    return datetime.now(timezone.utc)


def retry_delay(headers, default: int, url: str) -> int:
    raw = headers.get("Retry-After") if headers is not None else None
    if raw is None:
        return default
    value = raw.strip()
    try:
        if not value or len(value) > 128:
            raise ValueError("empty or excessive header")
        if re.fullmatch(r"[0-9]+", value, flags=re.ASCII):
            seconds = int(value)
        else:
            when = parsedate_to_datetime(value)
            if when is None or when.tzinfo is None:
                raise ValueError("date must have a timezone")
            seconds = max(0, math.ceil((when - utc_now()).total_seconds()))
    except (OverflowError, TypeError, ValueError) as exc:
        raise TestSetupError(f"Could not fetch {url}: invalid Retry-After header; retry later.") from exc
    if seconds > MAX_RETRY_AFTER:
        raise TestSetupError(f"Could not fetch {url}: Retry-After exceeds {MAX_RETRY_AFTER}s; retry later.")
    return max(default, seconds)


def download_dependency(request, url: str) -> bytes:
    for attempt in range(len(DOWNLOAD_RETRY_DELAYS) + 1):
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                return response.read(4 * 1024 * 1024 + 1)
        except urllib.error.HTTPError as exc:
            try:
                if exc.code not in (429, 502, 503, 504) or attempt == len(DOWNLOAD_RETRY_DELAYS):
                    raise TestSetupError(f"Could not fetch {url}: {exc}") from exc
                delay = retry_delay(exc.headers, DOWNLOAD_RETRY_DELAYS[attempt], url)
                code = exc.code
            finally:
                exc.close()
            print(f"HTTP {code} fetching dependency; retrying the same URL in {delay}s "
                  f"({attempt + 1}/{len(DOWNLOAD_RETRY_DELAYS)})", flush=True)
            time.sleep(delay)
        except OSError as exc:
            raise TestSetupError(f"Could not fetch {url}: {exc}") from exc
    raise AssertionError("unreachable retry loop")


def junit_jars(directory: Path, fetch: bool, github_mirror: bool = False) -> list[Path]:
    directory.mkdir(parents=True, exist_ok=True)
    jars = []
    for name, (maven_path, expected) in ARTIFACTS.items():
        path = directory / name
        if not path.is_file():
            if not fetch:
                raise TestSetupError(f"Missing {path}; supply the exact jars or explicitly enable a download option.")
            if github_mirror:
                # A third-party mirror is opt-in, pinned to a commit, and never trusted without the hashes below.
                url = ("https://api.github.com/repos/thimiraprashan/it3030-paf-2026-smart-campus-group26/"
                       f"contents/.m2-temp/{maven_path}/{name}?ref=5cbef1a9f91e6593c2a1d3a5ff9bfa2a871ba8e6")
                request = urllib.request.Request(url, headers={"Accept": "application/vnd.github.raw", "User-Agent": "TaCZ-isolated-tests"})
                print(f"Fetching {name} from the pinned third-party GitHub mirror", flush=True)
            else:
                url = f"https://repo.maven.apache.org/maven2/{maven_path}/{name}"
                request = url
                print(f"Fetching {name} from Maven Central", flush=True)
            try:
                data = download_dependency(request, url)
            except TestSetupError as exc:
                # The unauthenticated GitHub API quota is shared by runners; when it is exhausted, fetch the
                # same artifact from Maven Central instead. The SHA-512 pin below still gates every byte.
                if not (github_mirror and "rate limit" in str(exc).lower()):
                    raise
                url = f"https://repo.maven.apache.org/maven2/{maven_path}/{name}"
                print(f"GitHub mirror rate-limited; fetching {name} from Maven Central (same SHA-512 pin)", flush=True)
                data = download_dependency(url, url)
            if len(data) > 4 * 1024 * 1024 or hashlib.sha512(data).hexdigest() != expected:
                raise TestSetupError(f"Downloaded {name} failed its SHA-512 check; no file was saved.")
            # Do not leave partial jars when a download is interrupted.
            temporary = directory / (name + ".part")
            temporary.write_bytes(data)
            temporary.replace(path)
        if path.stat().st_size > 4 * 1024 * 1024:
            raise TestSetupError(f"Unexpected size for {path}; refusing to execute it.")
        digest = hashlib.sha512(path.read_bytes()).hexdigest()
        if digest != expected:
            raise TestSetupError(f"SHA-512 mismatch for {path}; refusing to execute it.")
        jars.append(path.resolve())
    print(f"Verified {len(jars)} pinned JUnit/support/ASM jars by SHA-512.", flush=True)
    return jars


def converter_gson_path(path: Path) -> Path:
    path = path.resolve()
    if path.is_file():
        if path.stat().st_size > 4 * 1024 * 1024 or hashlib.sha256(path.read_bytes()).hexdigest() != GSON_SHA256:
            raise TestSetupError(f"Gson jar does not match the pinned Maven Central 2.13.2 SHA-256: {path}")
        print("Verified supplied Gson 2.13.2 jar by SHA-256.", flush=True)
    elif path.is_dir() and (path / "com/google/gson/stream/JsonReader.class").is_file():
        print(f"WARNING: using explicitly supplied, unverified Gson classes directory: {path}", flush=True)
    else:
        raise TestSetupError(f"Expected a Gson 2.13.2 jar or compiled classes directory: {path}")
    return path


def extract_method(path: Path, name: str, return_type: str | None = None) -> str:
    """Copy one current Java method, ignoring braces in comments/strings; fail closed on drift."""
    source = path.read_text(encoding="utf-8")
    returns = re.escape(return_type) if return_type is not None else r"(?:boolean|int|void|Globals)"
    pattern = re.compile(
        r"(?m)^    (?:public|protected|private)\s+(?:static\s+)?(?:final\s+)?" + returns + r"\s+"
        # Permit line breaks, but do not cross another declaration or nested
        # parentheses (e.g. parameterized annotations); those require review.
        + re.escape(name) + r"\([^(){};]*\)\s*\{"
    )
    matches = list(pattern.finditer(source))
    if len(matches) != 1:
        raise TestSetupError(f"Expected exactly one recognizable {name} method in {path}; found {len(matches)}.")
    start = matches[0].start()
    position = matches[0].end() - 1
    depth = 0
    state = "code"
    while position < len(source):
        char = source[position]
        pair = source[position:position + 2]
        if state == "code":
            if pair == "//":
                state, position = "line", position + 2
                continue
            if pair == "/*":
                state, position = "block", position + 2
                continue
            if source[position:position + 3] == '"""':
                raise TestSetupError(f"Text block in extracted {name}; review the extractor.")
            if char in ('"', "'"):
                state = char
            elif char == "{":
                depth += 1
            elif char == "}":
                depth -= 1
                if depth == 0:
                    return source[start:position + 1]
        elif state == "line":
            if char == "\n":
                state = "code"
        elif state == "block":
            if pair == "*/":
                state, position = "code", position + 2
                continue
        elif char == "\\":
            position += 2
            continue
        elif char == state:
            state = "code"
        position += 1
    raise TestSetupError(f"Unterminated method {name} in {path}.")


def strip_json_comments(source: str) -> str:
    """Remove // and /* */ comments without changing quoted strings or joining tokens."""
    output = []
    position = 0
    state = "code"
    while position < len(source):
        char = source[position]
        pair = source[position:position + 2]
        if state == "code":
            if pair in ("//", "/*"):
                state = "line" if pair == "//" else "block"
                output.append("  ")
                position += 2
                continue
            output.append(char)
            if char == '"':
                state = "string"
        elif state == "string":
            output.append(char)
            if char == "\\" and position + 1 < len(source):
                position += 1
                output.append(source[position])
            elif char == '"':
                state = "code"
        elif state == "line":
            output.append(char if char in "\r\n" else " ")
            if char in "\r\n":
                state = "code"
        else:
            if pair == "*/":
                output.append("  ")
                state = "code"
                position += 2
                continue
            output.append(char if char in "\r\n" else " ")
        position += 1
    if state == "block":
        raise TestSetupError("Unterminated block comment in bundled gun JSON.")
    return "".join(output)


def load_bundled_reload_data(path: Path) -> dict:
    """Read a few primitive fields for test fixtures, not the production Gson loader."""
    def unique(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError(f"duplicate key: {key}")
            result[key] = value
        return result

    def reject_constant(value):
        raise ValueError(f"non-finite JSON value: {value}")

    try:
        data = json.loads(strip_json_comments(path.read_text(encoding="utf-8")),
                          object_pairs_hook=unique, parse_constant=reject_constant)
        script = data["script"]
        capacity = data["ammo_amount"]
        bolt = data["bolt"]
        reload_data = data["reload"]
        params = data["script_param"]
        infinite = reload_data.get("infinite", False)
        if (not isinstance(script, str) or not re.fullmatch(r"tacz:[a-z0-9_]+", script)
                or type(capacity) is not int or not 0 < capacity <= 2_147_483_647
                or bolt not in ("open_bolt", "closed_bolt", "manual_action")
                or reload_data.get("type", "magazine") != "magazine" or type(infinite) is not bool
                or not isinstance(params, dict) or not params):
            raise ValueError("unsupported bundled reload configuration")
        for key, value in params.items():
            if not re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*", key):
                raise ValueError(f"unsupported parameter name: {key!r}")
            if type(value) not in (bool, int, float) or (type(value) is not bool and not math.isfinite(value)):
                raise ValueError(f"unsupported parameter value for {key}: {value!r}")
            if type(value) is int and not -2_147_483_648 <= value <= 2_147_483_647:
                raise ValueError(f"integer parameter out of range: {key}")
        return {"script": script[5:], "capacity": capacity, "bolt": bolt.upper(),
                "infinite": infinite, "params": params}
    except (KeyError, TypeError, ValueError, AttributeError, OverflowError) as exc:
        raise TestSetupError(f"Cannot prepare bundled reload fixture from {path}: {exc}") from exc


def generate_extracts(generated: Path) -> list[Path]:
    package = generated / "com/tacz/guns/item"
    package.mkdir(parents=True)
    api_source = ROOT / "src/main/java/com/tacz/guns/item/ModernKineticGunScriptAPI.java"
    api_prefix = """package com.tacz.guns.item;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.util.AttachmentDataUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.luaj.vm2.*;
// Fixture fields and setters; only the following extracted method bodies are production code.
public class ModernKineticGunScriptAPI {
 private LivingEntity shooter; private ItemStack itemStack; private AbstractGunItem abstractGunItem; private CommonGunIndex gunIndex;
 public int reloadState; public long reloadTime; public LuaTable params=new LuaTable(); public LuaValue cached=LuaValue.NIL;
 public void setShooter(LivingEntity s){shooter=s;}
 public LivingEntity getShooter(){return shooter;}
 public void setItemStack(ItemStack s){itemStack=s;abstractGunItem=(AbstractGunItem)s.getItem();gunIndex=s.index;}
 public ItemStack getItemStack(){return itemStack;}
 public CommonGunIndex getGunIndex(){return gunIndex;}
 public int getReloadStateType(){return reloadState;}
 public long getReloadTime(){return reloadTime;}
 public LuaTable getScriptParams(){return params;}
 public void cacheScriptData(LuaValue v){cached=v;}
 public LuaValue getCachedScriptData(){return cached;}
"""
    api = package / "ModernKineticGunScriptAPI.java"
    api.write_text(api_prefix + "\n".join(extract_method(api_source, name) for name in API_METHODS) + "\n}\n", encoding="utf-8")
    item_source = ROOT / "src/main/java/com/tacz/guns/item/ModernKineticGunItem.java"
    item = package / "ModernKineticGunItem.java"
    item.write_text("package com.tacz.guns.item; import com.tacz.guns.resource.pojo.data.gun.*; import net.minecraft.world.item.ItemStack; import net.minecraft.world.entity.LivingEntity; public class ModernKineticGunItem {\n"
                    + extract_method(item_source, "defaultReloadFinishing") + "\n}\n", encoding="utf-8")
    script_source = ROOT / "src/main/java/com/tacz/guns/resource/manager/ScriptManager.java"
    globals_fixture = package / "LuaGlobalsFixture.java"
    globals_fixture.write_text("""package com.tacz.guns.item;
import org.luaj.vm2.*;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.*;
import org.luaj.vm2.lib.jse.*;
class LuaGlobalsFixture {
 static Globals create() { return secureStandardGlobals(); }
""" + extract_method(script_source, "secureStandardGlobals") + "\n}\n", encoding="utf-8")
    print(f"Extracted {len(API_METHODS)} reload API methods, defaultReloadFinishing and Lua globals from current sources.", flush=True)

    data_root = ROOT / "src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns"
    bundled_fixture = package / "BundledReloadDataFixture.java"
    cases = []
    for name in ("m870", "m1897", "taurus943", "m4a1"):
        data = load_bundled_reload_data(data_root / f"{name}_data.json")
        lines = []
        for key, value in data["params"].items():
            literal = str(value).lower() if type(value) is bool else repr(value)
            lines.append(f'    params.set("{key}", LuaValue.valueOf({literal}));')
        cases.append(f'''case "{name}" -> {{
    LuaTable params = new LuaTable();
{chr(10).join(lines)}
    yield new Gun("{data["script"]}", {data["capacity"]}, Bolt.{data["bolt"]}, {str(data["infinite"]).lower()}, params);
}}''')
    bundled_fixture.write_text('''package com.tacz.guns.item;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
// Only primitive reload data from the bundled JSON; the game loader is not exercised.
final class BundledReloadDataFixture {
 record Gun(String script, int capacity, Bolt bolt, boolean infinite, LuaTable params) {}
 static Gun get(String name) {
  return switch(name) {
''' + "\n".join(cases) + '''
    default -> throw new IllegalArgumentException("Unknown bundled gun " + name);
  };
 }
}
''', encoding="utf-8")
    print("Prepared M870, M1897, Taurus and M4A1 fixture parameters from current bundled gun JSON (not the game loader).", flush=True)
    animation_source = ROOT / "src/main/java/com/tacz/guns/client/animation/statemachine/GunAnimationStateContext.java"
    animation = package / "AnimationAmmoContextFixture.java"
    animation.write_text('''package com.tacz.guns.item;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.util.Optional;
import java.util.function.Function;
// Only hasAmmoToConsume is extracted; camera/operator/registry inputs are test fixtures.
class AnimationAmmoContextFixture {
 final ItemStack currentGunItem; final AbstractGunItem iGun; final GunData gunData; final LivingEntity camera;
 AnimationAmmoContextFixture(ItemStack item, LivingEntity camera) {
  currentGunItem=item;
  iGun=item != null && item.getItem() instanceof AbstractGunItem gun ? gun : null;
  gunData=item != null && item.index != null ? item.index.data : null;
  this.camera=camera;
 }
 private Optional<Boolean> processRemoteGunOperator(Function<IGunOperator, Boolean> f) {
  return camera == null ? Optional.empty() : Optional.ofNullable(f.apply(IGunOperator.fromLivingEntity(camera)));
 }
 private Optional<Boolean> processCameraEntity(Function<LivingEntity, Boolean> f) {
  return camera == null ? Optional.empty() : Optional.ofNullable(f.apply(camera));
 }
 private boolean hasAmmoToConsumeInEntity(LivingEntity entity) {
  return AmmoSourceRegistry.hasAmmo(entity, currentGunItem);
 }
''' + extract_method(animation_source, "hasAmmoToConsume") + "\n}\n", encoding="utf-8")
    print("Extracted the animation ammo decision with fixture camera/operator inputs.", flush=True)
    gpu_source = ROOT / "src/main/java/cn/sh1rocu/tacz/compat/meshloader/render/PolyMeshGpuRenderer.java"
    gpu_scope = generated / "cn/sh1rocu/tacz/compat/meshloader/render/GpuScopeFixture.java"
    gpu_scope.parent.mkdir(parents=True, exist_ok=True)
    gpu_scope.write_text('''package cn.sh1rocu.tacz.compat.meshloader.render;
import cn.sh1rocu.tacz.compat.meshloader.config.MeshyConfig;
import com.tacz.guns.client.render.scope.ScopeMaskRenderer;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.util.RenderDistance;
// Only the two decisions below are production methods; all GPU/environment state is synthetic.
public class GpuScopeFixture {
 public static boolean usable = true, gpuWorldDisabledThisSession, loggedScopeWorldSubmitInsideScopePass;
 private static boolean isGpuPathUsable() { return usable; }
 public static class Logger { public void info(String ignored) {} }
 private static final Logger LOGGER = new Logger();
''' + "\n".join(extract_method(gpu_source, name) for name in ("shouldSubmitGpu", "shouldSubmitGpuWorld"))
            + "\n}\n", encoding="utf-8")
    print("Extracted GUI/hand/world GPU gate decisions; renderer and GPU state are fixtures.", flush=True)
    return [api, item, globals_fixture, bundled_fixture, animation, gpu_scope]


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--junit-dir", type=Path, help="directory containing the nine pinned JUnit/support/ASM jars (or TACZ_JUNIT_DIR)")
    downloads = parser.add_mutually_exclusive_group()
    downloads.add_argument("--fetch-junit", action="store_true", help="explicitly download missing pinned jars from Maven Central")
    downloads.add_argument("--fetch-junit-github", action="store_true", help="explicitly download verified jars from a pinned third-party GitHub mirror")
    parser.add_argument("--java", help="Java 25 executable; defaults to JAVA_HOME/bin/java or PATH")
    parser.add_argument("--javac", help="Java 25 compiler; defaults to JAVA_HOME/bin/javac or PATH")
    parser.add_argument("--javac-classpath", help="advanced: compiler module jars used with --java instead of javac")
    parser.add_argument("--converter-gson-classpath", type=Path,
                        help="also run converter and JSON/disk fixture tests using the pinned Gson 2.13.2 jar or an explicitly unverified classes directory")
    parser.add_argument("--with-static", action="store_true", help="also run existing strict release/block guards and mutation tests")
    parser.add_argument("--fail-on-known-issues", action="store_true", help="exit 2 if the documented reentrant-provider issue probes still fail")
    args = parser.parse_args()
    if args.javac and args.javac_classpath:
        parser.error("--javac and --javac-classpath are mutually exclusive")
    java_home = os.environ.get("JAVA_HOME")
    java = args.java or (str(Path(java_home) / "bin/java") if java_home else "java")
    javac = args.javac or (str(Path(java_home) / "bin/javac") if java_home else "javac")
    compiler = [java, "-cp", args.javac_classpath, "com.sun.tools.javac.Main"] if args.javac_classpath else [javac]
    version([java], r'(?:openjdk|java) version "(\d+)', "Java runtime")
    version(compiler, r"javac\s+(\d+)", "Java compiler")
    if not LUAJ.is_file():
        raise TestSetupError(f"Missing repository LuaJ jar: {LUAJ}")
    run([sys.executable, "scripts/test_isolated_runner.py"])
    if args.with_static:
        run(["bash", "scripts/check_release_consistency.sh", "--strict"])
        for name in ("verify_block_drops.py", "verify_block_entity_persistence.py", "verify_workbench_recipes.py"):
            run([sys.executable, f"scripts/{name}", "--strict"])
        run([sys.executable, "scripts/test_block_guards.py"])
        run([sys.executable, "scripts/verify_sister_sync.py"])
        run([sys.executable, "scripts/test_interact_key_tags.py"])
        run([sys.executable, "scripts/test_sister_inventory.py"])
        run([sys.executable, "scripts/test_thermal_compensation_ui.py"])
        run([sys.executable, "scripts/test_display_case_translucency.py"])
        run([sys.executable, "scripts/test_hud_translations.py"])
        run([sys.executable, "scripts/test_gui_scope_wiring.py"])
        run([sys.executable, "scripts/verify_lr_assets.py", "--strict"])
        run([sys.executable, "scripts/test_lr_workbench_resources.py"])
        run([sys.executable, "scripts/test_lr_shield_display.py"])
        run([sys.executable, "scripts/test_lr_backstab_wiring.py"])
        run([sys.executable, "scripts/test_lr_resource_withdrawal.py"])
        run([sys.executable, "scripts/verify_lr_lua_context_api.py", "--strict"])
        run([sys.executable, "scripts/test_lr_lua_context_api.py"])
        run([sys.executable, "scripts/test_lr_asset_port.py"])
        run([sys.executable, "scripts/test_release_jar.py"])
    with tempfile.TemporaryDirectory(prefix="tacz-isolated-") as temp:
        temp_path = Path(temp)
        directory = args.junit_dir or (Path(os.environ["TACZ_JUNIT_DIR"]) if os.environ.get("TACZ_JUNIT_DIR") else None)
        fetch = args.fetch_junit or args.fetch_junit_github
        if directory is None:
            if not fetch:
                raise TestSetupError("Provide --junit-dir / TACZ_JUNIT_DIR, or explicitly select a download option.")
            directory = temp_path / "junit"
        jars = junit_jars(directory, fetch, github_mirror=args.fetch_junit_github)
        classes = temp_path / "classes"
        classes.mkdir()
        # A deliberately empty sourcepath ensures javac cannot implicitly pull in
        # other production sources or silently change the scope of this suite.
        empty_sourcepath = temp_path / "empty-sourcepath"
        empty_sourcepath.mkdir()
        generated = generate_extracts(temp_path / "generated")
        sources = [ROOT / name for name in PRODUCTION + EXISTING_TESTS]
        sources += sorted((ISOLATED / "fixtures").rglob("*.java"))
        sources += sorted((ISOLATED / "vendor").rglob("*.java"))
        sources += sorted((ISOLATED / "tests").rglob("*.java"))
        sources += [ISOLATED / "SuiteLauncher.java", *generated]
        if any(not path.is_file() for path in sources):
            raise TestSetupError("A listed source is missing; inspect the source manifest in this script.")
        classpath = os.pathsep.join(str(path) for path in [*jars, LUAJ])
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(classes), *map(str, sources)], timeout=180,
            display=f"Java 25 compiler: {len(sources)} explicitly selected sources -> temporary classes")
        runtime_classpath = os.pathsep.join([str(classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", runtime_classpath, "SuiteLauncher", "core"], display="JUnit: passing contract suite")
        run([java, "-ea", "-Xmx512m", "-cp", runtime_classpath, "SuiteLauncher", "known"], display="JUnit: separately reported known-issue probes")
        if args.converter_gson_classpath:
            gson = converter_gson_path(args.converter_gson_classpath)
            converter_classes = temp_path / "converter-classes"
            converter_classes.mkdir()
            converter_sources = [ROOT / name for name in [
                "src/main/java/com/tacz/guns/resource/GunPackVersions.java",
                "src/main/java/com/tacz/guns/resource/PackMeta.java",
                "src/main/java/com/tacz/guns/resource/convert/GunPackInput.java",
                "src/main/java/com/tacz/guns/resource/convert/PackConversionPlan.java",
                "src/main/java/com/tacz/guns/resource/convert/PackConversionRules.java",
                "src/main/java/com/tacz/guns/resource/convert/LootSchema26.java",
                "src/main/java/com/tacz/guns/resource/convert/UniversalPackConverter.java",
                "src/test/java/com/tacz/guns/resource/convert/UniversalPackConverterConditionsTest.java",
                "tests/isolated/fixtures/net/minecraft/SharedConstants.java",
                "tests/isolated/fixtures/net/neoforged/fml/ModList.java",
                "tests/isolated/fixtures/net/neoforged/testframework/junit/EphemeralTestServerProvider.java",
            ]]
            converter_sources += sorted((ISOLATED / "converter-fixtures").rglob("*.java"))
            converter_sources += [ISOLATED / "SuiteLauncher.java"]
            converter_cp = os.pathsep.join([classpath, str(gson)])
            run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                            "-cp", converter_cp, "-d", str(converter_classes), *map(str, converter_sources)], timeout=180,
                display=f"Java 25 compiler: converter production classes and fixtures ({len(converter_sources)} sources)")
            converter_runtime = os.pathsep.join([str(converter_classes), converter_cp, str(ROOT / "src/main/resources")])
            run([java, "-ea", "-Xmx512m", "-cp", converter_runtime, "SuiteLauncher", "converter"],
                display="JUnit: converter conditions against Gson and isolated loader/codec fixtures")
        # Compile the real LR resource manager and animation context; extract the actual
        # central reload-handler body into a tiny fixture to check its wiring as well.
        lr_classes = temp_path / "lr-classes"
        lr_classes.mkdir()
        lr_marker = "/* PRODUCTION_METHODS */"
        lr_template = (ISOLATED / "lr-templates/ClientSetupEventExtract.java.template").read_text(encoding="utf-8")
        if lr_template.count(lr_marker) != 1:
            raise TestSetupError("Expected exactly one LR reload fixture method marker.")
        lr_method = extract_method(ROOT / "src/main/java/com/tacz/guns/client/init/ClientSetupEvent.java", "onClientResourceReload")
        lr_extract = temp_path / "lr-extract/com/tacz/guns/client/init/ClientSetupEventExtract.java"
        lr_extract.parent.mkdir(parents=True)
        lr_extract.write_text(lr_template.replace(lr_marker, lr_method), encoding="utf-8")
        pal_template = (ISOLATED / "lr-templates/PalAnimationManagerExtract.java.template").read_text(encoding="utf-8")
        pal_marker = "/* PRODUCTION_METHOD */"
        if pal_template.count(pal_marker) != 1:
            raise TestSetupError("Expected exactly one PAL factory fixture method marker.")
        pal_method = extract_method(ROOT / "src/main/java/com/tacz/guns/compat/playeranimator/pal/PalAnimationManager.java", "registerController")
        pal_extract = temp_path / "lr-extract/com/tacz/guns/compat/playeranimator/pal/PalAnimationManagerExtract.java"
        pal_extract.parent.mkdir(parents=True)
        pal_extract.write_text(pal_template.replace(pal_marker, pal_method), encoding="utf-8")
        movement_template = (ISOLATED / "lr-templates/LrPalMovementExtract.java.template").read_text(encoding="utf-8")
        movement_source = ROOT / "src/main/java/me/xjqsh/lrtactical/compat/pal/LrPalAnimations.java"
        for marker, name, returns in (("/* PRODUCTION_PLAY */", "play", "void"),
                                      ("/* PRODUCTION_STOP */", "stop", "void"),
                                      ("/* PRODUCTION_CLEAR */", "clearStopMark", "void"),
                                      ("/* PRODUCTION_CONTROLLER */", "controller", "PlayerAnimationController")):
            if movement_template.count(marker) != 1:
                raise TestSetupError(f"Expected exactly one LR PAL movement fixture marker for {name}.")
            movement_template = movement_template.replace(marker, extract_method(movement_source, name, returns))
        movement_extract = temp_path / "lr-extract/me/xjqsh/lrtactical/compat/pal/LrPalMovementExtract.java"
        movement_extract.parent.mkdir(parents=True)
        movement_extract.write_text(movement_template, encoding="utf-8")
        tabs_template = (ISOLATED / "lr-templates/ClientPacketHandlers.java.template").read_text(encoding="utf-8")
        client_source = ROOT / "src/main/java/com/tacz/guns/client/network/ClientPacketHandlers.java"
        client_methods = {
            lr_marker: "refreshCreativeTabContents",
            "/* PRODUCTION_CURRENT_CONNECTION */": "isCurrent",
            "/* PRODUCTION_ENTITY_UPDATE */": "onUpdateEntityData",
            "/* PRODUCTION_BASE_TIMESTAMP */": "onSyncBaseTimestamp",
            "/* PRODUCTION_AMMO_CONTENTS */": "onAmmoStorageContents",
        }
        for marker, name in client_methods.items():
            if tabs_template.count(marker) != 1:
                raise TestSetupError(f"Expected exactly one client handler fixture marker for {name}.")
            tabs_template = tabs_template.replace(marker, extract_method(client_source, name))
        tabs_extract = temp_path / "lr-extract/com/tacz/guns/client/network/ClientPacketHandlers.java"
        tabs_extract.parent.mkdir(parents=True)
        tabs_extract.write_text(tabs_template, encoding="utf-8")
        packet_extracts = []
        for packet in ("ServerMessageUpdateEntityData", "ServerMessageSyncBaseTimestamp", "ServerMessageAmmoStorageContents"):
            template = (ISOLATED / f"lr-templates/{packet}.java.template").read_text(encoding="utf-8")
            marker = "/* PRODUCTION_METHOD */"
            if template.count(marker) != 1:
                raise TestSetupError(f"Expected exactly one {packet} handler fixture marker.")
            method = extract_method(ROOT / f"src/main/java/com/tacz/guns/network/message/{packet}.java", "handle")
            extracted = temp_path / f"lr-extract/com/tacz/guns/network/message/{packet}.java"
            extracted.parent.mkdir(parents=True, exist_ok=True)
            extracted.write_text(template.replace(marker, method), encoding="utf-8")
            packet_extracts.append(extracted)
        lr_sources = [ROOT / path for path in [
            "src/main/java/me/xjqsh/lrtactical/client/resource/LrClientAssetsManager.java",
            "src/main/java/me/xjqsh/lrtactical/api/melee/MeleeAction.java",
            "src/main/java/me/xjqsh/lrtactical/item/melee/CombatData.java",
            "src/test/java/me/xjqsh/lrtactical/item/melee/CombatDataComboTest.java",
            "src/main/java/me/xjqsh/lrtactical/api/animation/BaseAnimationStateContext.java",
            "src/main/java/me/xjqsh/lrtactical/api/animation/ConsumableAnimationStateContext.java",
            "src/main/java/me/xjqsh/lrtactical/init/ModCapabilities.java",
            "src/main/java/com/tacz/guns/entity/sync/core/DataHolderCapabilityProvider.java",
            "src/main/java/com/tacz/guns/client/animation/statemachine/ItemAnimationStateContext.java",
            "src/main/java/me/xjqsh/lrtactical/network/ServerMessageSyncLrPack.java",
            "src/main/java/me/xjqsh/lrtactical/network/ServerMessageCustomCooldown.java",
            "src/main/java/me/xjqsh/lrtactical/network/ServerMessageCustomSound.java",
            "src/main/java/me/xjqsh/lrtactical/network/ServerMessageMeleeAnimation.java",
            "src/main/java/me/xjqsh/lrtactical/network/ServerMessageScreenShake.java",
            "src/main/java/me/xjqsh/lrtactical/network/ServerMessageShieldFeedback.java",
            "src/main/java/me/xjqsh/lrtactical/client/audio/ICustomSoundSupplier.java",
            "src/main/java/me/xjqsh/lrtactical/client/animation/LrThirdPersonAnimation.java",
            "src/main/java/me/xjqsh/lrtactical/client/camera/ScreenShake.java",
            "src/main/java/me/xjqsh/lrtactical/network/LrClientBridge.java",
            "src/main/java/me/xjqsh/lrtactical/client/network/LrClientPacketHandlers.java",
            "src/main/java/com/tacz/guns/network/ClientPacketBridge.java",
        ]]
        lr_sources += sorted((ISOLATED / "lr-fixtures").rglob("*.java"))
        lr_sources += sorted((ISOLATED / "lr-tests").rglob("*.java"))
        lr_sources += [lr_extract, pal_extract, movement_extract, tabs_extract, *packet_extracts, ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(lr_classes), *map(str, lr_sources)], timeout=180,
            display=f"Java 25 compiler: LR production classes and extracted event wiring ({len(lr_sources)} sources)")
        lr_classpath = os.pathsep.join([str(lr_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", lr_classpath, "SuiteLauncher", "lr"],
            display="JUnit: LR reload dependency graph and Lua context against fixtures")
        # Compile the real server/client combat state machine in a separate JVM:
        # the LR lifecycle suite intentionally uses a different state substitute.
        combat_classes = temp_path / "lr-combat-classes"
        combat_classes.mkdir()
        combat_sources = [ROOT / name for name in [
            "src/main/java/me/xjqsh/lrtactical/capability/CombatProperties.java",
            "src/main/java/me/xjqsh/lrtactical/client/input/MeleeAttackKeys.java",
            "src/main/java/me/xjqsh/lrtactical/effect/EffectCureProtection.java",
            "src/main/java/me/xjqsh/lrtactical/effect/BurnedEffect.java",
            "src/main/java/me/xjqsh/lrtactical/enchantment/Backstab.java",
            "src/main/java/me/xjqsh/lrtactical/event/LrEffectCureEvents.java",
            "src/main/java/me/xjqsh/lrtactical/event/LrCombatEvents.java",
            "src/main/java/me/xjqsh/lrtactical/mixin/common/ClearAllEffectsConsumeMixin.java",
            "src/main/java/me/xjqsh/lrtactical/mixin/common/RemoveEffectsConsumeMixin.java",
            "src/main/java/me/xjqsh/lrtactical/mixin/common/LivingEntityFlashShieldMixin.java",
            "src/main/java/me/xjqsh/lrtactical/api/item/ICustomItem.java",
            "src/main/java/me/xjqsh/lrtactical/api/melee/MeleeAction.java",
        ]]
        combat_sources += sorted((ISOLATED / "lr-combat-fixtures").rglob("*.java"))
        combat_sources += sorted((ISOLATED / "lr-combat-tests").rglob("*.java"))
        motion_source = ROOT / "src/main/java/me/xjqsh/lrtactical/entity/ThrowableItemEntity.java"
        motion_template = (ISOLATED / "lr-templates/ThrowableMotionExtract.java.template").read_text(encoding="utf-8")
        for marker, name, returns in (("/* PRODUCTION_BOUNCE */", "doMultiBounce", "BounceResult"),
                                      ("/* PRODUCTION_TICK */", "tick", "void"),
                                      ("/* PRODUCTION_BEGIN */", "beginTerminalEffect", "boolean"),
                                      ("/* PRODUCTION_DEATH */", "onDeath", "void")):
            if motion_template.count(marker) != 1:
                raise TestSetupError(f"Expected exactly one throwable motion fixture marker for {name}.")
            motion_template = motion_template.replace(marker, extract_method(motion_source, name, returns))
        motion_extract = temp_path / "lr-combat-extract/me/xjqsh/lrtactical/entity/ThrowableMotionExtract.java"
        motion_extract.parent.mkdir(parents=True)
        motion_extract.write_text(motion_template, encoding="utf-8")
        shield_template = (ISOLATED / "lr-templates/LrShieldBlockExtract.java.template").read_text(encoding="utf-8")
        shield_marker = "/* PRODUCTION_SHIELD_BLOCK */"
        if shield_template.count(shield_marker) != 1:
            raise TestSetupError("Expected exactly one LR shield block fixture marker.")
        shield_source = ROOT / "src/main/java/me/xjqsh/lrtactical/mixin/common/LivingEntityFlashShieldMixin.java"
        shield_template = shield_template.replace(
            shield_marker, extract_method(shield_source, "lrtactical$flashShieldBlock", "void"))
        shield_extract = temp_path / "lr-combat-extract/me/xjqsh/lrtactical/mixin/common/LrShieldBlockExtract.java"
        shield_extract.parent.mkdir(parents=True)
        shield_extract.write_text(shield_template, encoding="utf-8")
        effects_template = (ISOLATED / "lr-templates/LrShieldEffectsExtract.java.template").read_text(encoding="utf-8")
        effects_marker = "/* PRODUCTION_SHIELD_SIDE_EFFECTS */"
        if effects_template.count(effects_marker) != 1:
            raise TestSetupError("Expected exactly one LR shield side-effects fixture marker.")
        effects_source = ROOT / "src/main/java/me/xjqsh/lrtactical/item/FlashShieldItem.java"
        effects_template = effects_template.replace(effects_marker, extract_method(effects_source, "onBlocked", "void"))
        effects_extract = temp_path / "lr-combat-extract/me/xjqsh/lrtactical/item/LrShieldEffectsExtract.java"
        effects_extract.parent.mkdir(parents=True)
        effects_extract.write_text(effects_template, encoding="utf-8")
        combat_sources += [ISOLATED / "SuiteLauncher.java", motion_extract, shield_extract, effects_extract]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(combat_classes), *map(str, combat_sources)], timeout=180,
            display=f"Java 25 compiler: actual LR combat state machine against scoped fixtures ({len(combat_sources)} sources)")
        combat_cp = os.pathsep.join([str(combat_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", combat_cp, "SuiteLauncher", "lr-combat"],
            display="JUnit: LR combo, server aim, buffering, switching and lifecycle contracts")
        # Compile the editor, renderer, share codec and config against scoped
        # substitutes. This exercises a fake widget tree, not Minecraft or a GPU.
        hud_classes = temp_path / "hud-classes"
        hud_classes.mkdir()
        hud_sources = [ROOT / path for path in [
            "src/main/java/com/tacz/guns/client/gui/ViewTuningScreen.java",
            "src/main/java/com/tacz/guns/client/gui/HudAssignments.java",
            "src/main/java/com/tacz/guns/client/gui/TuningColorPicker.java",
            "src/main/java/com/tacz/guns/client/renderer/crosshair/CrosshairType.java",
            "src/main/java/com/tacz/guns/client/renderer/crosshair/GunCrosshair.java",
            "src/main/java/com/tacz/guns/client/renderer/crosshair/RingBand.java",
            "src/main/java/com/tacz/guns/client/gameplay/ShotEnvelope.java",
            "src/main/java/com/tacz/guns/client/tuning/TuningValues.java",
            "src/main/java/com/tacz/guns/client/tuning/TuningProfile.java",
            "src/main/java/com/tacz/guns/client/tuning/TuningShare.java",
            "src/main/java/com/tacz/guns/client/tuning/ForeignCrosshairs.java",
            "src/main/java/com/tacz/guns/config/client/ViewTuningConfig.java",
            "src/test/java/com/tacz/guns/client/tuning/foreign/Cs2CodesTest.java",
            "src/test/java/com/tacz/guns/client/tuning/foreign/ForeignCodesTest.java",
            "tests/isolated/fixtures/javax/annotation/Nullable.java",
            "tests/isolated/lr-fixtures/org/jetbrains/annotations/Nullable.java",
        ]]
        hud_sources += sorted((ROOT / "src/main/java/com/tacz/guns/client/tuning/foreign").glob("*.java"))
        hud_sources += sorted((ISOLATED / "hud-fixtures").rglob("*.java"))
        hud_sources += sorted((ISOLATED / "hud-tests").rglob("*.java"))
        hud_sources += [ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(hud_classes), *map(str, hud_sources)], timeout=180,
            display=f"Java 25 compiler: HUD editor, renderer, codec and fixtures ({len(hud_sources)} sources)")
        hud_classpath = os.pathsep.join([str(hud_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", hud_classpath, "SuiteLauncher", "hud"],
            display="JUnit: HUD editor, geometry, sharing and migration against fixtures")
        if args.converter_gson_classpath:
            # Separately recompile without the synthetic Gson tree, using the same
            # explicitly supplied Gson as the converter. Other game APIs remain stubs.
            json_classes = temp_path / "json-classes"
            json_classes.mkdir()
            fake_gson = ISOLATED / "hud-fixtures/com/google/gson"
            json_sources = [p for p in hud_sources if not p.is_relative_to(fake_gson)]
            json_sources += [ROOT / path for path in [
                "src/main/java/com/tacz/guns/client/tuning/TuningProfileStore.java",
                "src/main/java/me/xjqsh/lrtactical/api/melee/MeleeAction.java",
                "src/main/java/me/xjqsh/lrtactical/item/melee/CombatData.java",
                "tests/isolated/lr-fixtures/me/xjqsh/lrtactical/api/collision/ITargetFilter.java",
                "tests/isolated/lr-fixtures/me/xjqsh/lrtactical/api/collision/ConeFilter.java",
            ]]
            json_sources += sorted((ISOLATED / "json-tests").rglob("*.java"))
            run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                            "-cp", converter_cp, "-d", str(json_classes), *map(str, json_sources)], timeout=180,
                display=f"Java 25 compiler: profile store and melee JSON against supplied Gson ({len(json_sources)} sources)")
            json_classpath = os.pathsep.join([str(json_classes), converter_cp])
            run([java, "-ea", "-Xmx512m", "-cp", json_classpath, "SuiteLauncher", "json"],
                display="JUnit: profile JSON/disk and melee JSON against supplied Gson and fixtures")
        # Synced-data persistence uses separate NBT/attachment fixtures, so its actual
        # holder and serializer do not share the LR suite's intentionally tiny stub.
        synced_classes = temp_path / "synced-data-classes"
        synced_classes.mkdir()
        synced_template = (ISOLATED / "synced-templates/SyncedEntityDataEventExtract.java.template").read_text(encoding="utf-8")
        event_source = ROOT / "src/main/java/com/tacz/guns/event/SyncedEntityDataEvent.java"
        event_methods = {
            "/* PRODUCTION_METHOD */": "onPlayerClone",
            "/* PRODUCTION_TICK_METHOD */": "onServerTick",
            "/* PRODUCTION_JOIN_METHOD */": "onPlayerJoinWorld",
            "/* PRODUCTION_TRACK_METHOD */": "onStartTracking",
        }
        for marker, name in event_methods.items():
            if synced_template.count(marker) != 1:
                raise TestSetupError(f"Expected exactly one synced-data fixture marker for {name}.")
            synced_template = synced_template.replace(marker, extract_method(event_source, name))
        clone_extract = temp_path / "synced-extract/com/tacz/guns/event/SyncedEntityDataEventExtract.java"
        clone_extract.parent.mkdir(parents=True)
        clone_extract.write_text(synced_template, encoding="utf-8")
        registry_template = (ISOLATED / "synced-templates/SyncedEntityDataRegistryExtract.java.template").read_text(encoding="utf-8")
        register_marker = "/* PRODUCTION_REGISTRATION_METHOD */"
        hierarchy_marker = "/* PRODUCTION_HIERARCHY_METHOD */"
        if registry_template.count(register_marker) != 1 or registry_template.count(hierarchy_marker) != 1:
            raise TestSetupError("Expected exactly one synced-data registration and hierarchy fixture marker each.")
        registry_source = ROOT / "src/main/java/com/tacz/guns/entity/sync/core/SyncedEntityData.java"
        register_method = extract_method(registry_source, "registerClassKey", "<E extends Entity> void")
        hierarchy_method = extract_method(registry_source, "hasSyncedDataKey")
        registry_extract = temp_path / "synced-extract/com/tacz/guns/entity/sync/core/SyncedEntityDataRegistryExtract.java"
        registry_extract.parent.mkdir(parents=True)
        registry_extract.write_text(registry_template.replace(register_marker, register_method).replace(hierarchy_marker, hierarchy_method), encoding="utf-8")
        synced_sources = [ROOT / f"src/main/java/com/tacz/guns/entity/sync/core/{name}.java" for name in (
            "DataEntry", "DataHolder", "DataHolderCapabilityProvider", "DataHolderPersistence",
            "IDataSerializer", "SyncedClassKey", "SyncedDataKey",
        )]
        synced_sources += sorted((ISOLATED / "synced-fixtures").rglob("*.java"))
        synced_sources += sorted((ISOLATED / "synced-tests").rglob("*.java"))
        synced_sources += [ISOLATED / "fixtures/javax/annotation/Nullable.java", clone_extract, registry_extract, ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(synced_classes), *map(str, synced_sources)], timeout=180,
            display=f"Java 25 compiler: synced-data persistence, clone body and fixtures ({len(synced_sources)} sources)")
        synced_classpath = os.pathsep.join([str(synced_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", synced_classpath, "SuiteLauncher", "synced-data"],
            display="JUnit: saved keys, legacy import, identity and clone against fixtures")
        # Compile the full production registry separately from the synced-data registry
        # stub; collection and platform APIs remain deliberately small substitutes.
        registry_classes = temp_path / "registry-classes"
        registry_classes.mkdir()
        handshake_marker, decode_marker = "/* PRODUCTION_METHOD */", "/* PRODUCTION_DECODE */"
        handshake_template = (ISOLATED / "registry-templates/ServerMessageSyncedEntityDataMappingExtract.java.template").read_text(encoding="utf-8")
        if handshake_template.count(handshake_marker) != 1 or handshake_template.count(decode_marker) != 1:
            raise TestSetupError("Expected exactly one handshake handler and decoder fixture marker.")
        handshake_source = ROOT / "src/main/java/com/tacz/guns/network/message/handshake/ServerMessageSyncedEntityDataMapping.java"
        decode = extract_method(handshake_source, "decode", "ServerMessageSyncedEntityDataMapping")
        if decode.count("ServerMessageSyncedEntityDataMapping") != 2:
            raise TestSetupError("Handshake decoder changed; review its class-name substitution.")
        decode = decode.replace("ServerMessageSyncedEntityDataMapping", "ServerMessageSyncedEntityDataMappingExtract")
        handshake_extract = temp_path / "registry-extract/com/tacz/guns/network/message/handshake/ServerMessageSyncedEntityDataMappingExtract.java"
        handshake_extract.parent.mkdir(parents=True)
        handshake_extract.write_text(handshake_template.replace(handshake_marker, extract_method(handshake_source, "handle"))
                                     .replace(decode_marker, decode), encoding="utf-8")
        registry_sources = [ROOT / f"src/main/java/com/tacz/guns/entity/sync/core/{name}.java" for name in (
            "DataEntry", "DataHolder", "DataHolderCapabilityProvider", "DataHolderPersistence",
            "IDataSerializer", "SyncedClassKey", "SyncedDataKey", "SyncedEntityData",
        )]
        registry_sources += [p for p in sorted((ISOLATED / "synced-fixtures").rglob("*.java"))
                             if p.relative_to(ISOLATED / "synced-fixtures").as_posix() not in {
                                 "com/tacz/guns/entity/sync/core/SyncedEntityData.java",
                                 "net/minecraft/network/FriendlyByteBuf.java",
                             }]
        registry_sources += sorted((ISOLATED / "registry-fixtures").rglob("*.java"))
        registry_sources += sorted((ISOLATED / "registry-tests").rglob("*.java"))
        registry_sources += sorted((ISOLATED / "handshake-tests").rglob("*.java"))
        registry_sources += [ISOLATED / "fixtures/javax/annotation/Nullable.java", handshake_extract, ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(registry_classes), *map(str, registry_sources)], timeout=180,
            display=f"Java 25 compiler: complete synced-data registry and fixtures ({len(registry_sources)} sources)")
        registry_classpath = os.pathsep.join([str(registry_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", registry_classpath, "SuiteLauncher", "registry"],
            display="JUnit: class/data-key registration, mapping and persistence against fixtures")
        run([java, "-ea", "-Xmx512m", "-cp", registry_classpath, "SuiteLauncher", "handshake"],
            display="JUnit: extracted handshake handler against a queued scheduler and connection fixtures")
        # The NeoForge loot modifier and current subtable method against a separate
        # lightweight loader/registry/stack model (not real datapack loading).
        loot_classes = temp_path / "loot-classes"
        loot_classes.mkdir()
        loot_template = (ISOLATED / "loot-templates/LootTableInjection.java.template").read_text(encoding="utf-8")
        loot_marker = "/* PRODUCTION_METHOD */"
        if loot_template.count(loot_marker) != 1:
            raise TestSetupError("Expected exactly one loot subtable fixture marker.")
        loot_method = extract_method(ROOT / "src/main/java/com/tacz/guns/resource/pojo/data/loot/LootTableInjection.java", "createStacks", "List<ItemStack>")
        loot_extract = temp_path / "loot-extract/com/tacz/guns/resource/pojo/data/loot/LootTableInjection.java"
        loot_extract.parent.mkdir(parents=True)
        loot_extract.write_text(loot_template.replace(loot_marker, loot_method), encoding="utf-8")
        loot_sources = [ROOT / f"src/main/java/com/tacz/guns/loot/{name}.java" for name in ("GunPackLootModifier", "LootTableInjectorModifier")]
        loot_sources += sorted((ISOLATED / "loot-fixtures").rglob("*.java"))
        loot_sources += sorted((ISOLATED / "loot-tests").rglob("*.java"))
        loot_sources += [ISOLATED / "ysm-fixtures/org/jetbrains/annotations/NotNull.java", loot_extract, ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(loot_classes), *map(str, loot_sources)], timeout=180,
            display=f"Java 25 compiler: loot modifier, subtable body and fixtures ({len(loot_sources)} sources)")
        loot_classpath = os.pathsep.join([str(loot_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", loot_classpath, "SuiteLauncher", "loot"],
            display="JUnit: gun pack loot modifier against loader and item fixtures")
        # Compile the production REI display against a minimal, isolated API/recipe model.
        rei_classes = temp_path / "rei-classes"
        rei_classes.mkdir()
        rei_sources = [ROOT / "src/main/java/com/tacz/guns/compat/rei/display/GunSmithTableDisplay.java"]
        rei_sources += sorted((ISOLATED / "rei-fixtures").rglob("*.java"))
        rei_sources += sorted((ISOLATED / "rei-tests").rglob("*.java"))
        rei_sources += [ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(rei_classes), *map(str, rei_sources)], timeout=180,
            display=f"Java 25 compiler: REI workbench display and {len(rei_sources) - 1} fixture/test sources")
        rei_classpath = os.pathsep.join([str(rei_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", rei_classpath, "SuiteLauncher", "rei"],
            display="JUnit: REI workbench display location and input slots against fixtures")
        # The optional controller integration is compiled in a separate fixture world.
        # Its API shapes are modeled, not the upstream release jar or game runtime.
        controllable_classes = temp_path / "controllable-classes"
        controllable_classes.mkdir()
        controllable_sources = [ROOT / name for name in (
            "src/main/java/com/tacz/guns/compat/controllable/ControllableCompat.java",
            "src/main/java/com/tacz/guns/compat/controllable/ControllableInner.java",
            "src/main/java/com/tacz/guns/api/item/gun/FireMode.java",
            "src/main/java/com/tacz/guns/client/resource/pojo/display/gun/ControllableData.java",
        )]
        controllable_sources += sorted((ISOLATED / "controllable-fixtures").rglob("*.java"))
        controllable_sources += sorted((ISOLATED / "controllable-tests").rglob("*.java"))
        controllable_sources += [ISOLATED / "fixtures/javax/annotation/Nullable.java", ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(controllable_classes), *map(str, controllable_sources)], timeout=180,
            display=f"Java 25 compiler: Controllable integration and {len(controllable_sources) - 4} fixture/test sources")
        controllable_classpath = os.pathsep.join([str(controllable_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", controllable_classpath, "SuiteLauncher", "controllable"],
            display="JUnit: controller facade, bindings and tick/rumble decisions against fixtures")
        # YSM's entity/operator fixtures intentionally conflict with the larger
        # inventory suite's stubs, so compile the actual facade in a separate world.
        ysm_classes = temp_path / "ysm-classes"
        ysm_classes.mkdir()
        ysm_sources = [ROOT / "src/main/java/com/tacz/guns/compat/ysm/YsmCompat.java", ISOLATED / "SuiteLauncher.java"]
        ysm_sources += sorted((ISOLATED / "ysm-fixtures").rglob("*.java"))
        ysm_sources += sorted((ISOLATED / "ysm-tests").rglob("*.java"))
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(ysm_classes), *map(str, ysm_sources)], timeout=180,
            display=f"Java 25 compiler: actual YSM facade and {len(ysm_sources) - 2} fixture/test sources")
        ysm_classpath = os.pathsep.join([str(ysm_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", ysm_classpath, "SuiteLauncher", "ysm"],
            display="JUnit: YSM facade against isolated fixtures")
        # A second compilation uses the real gun/operator interfaces and state
        # classes rather than the simplified YSM stand-ins. Lower-level Minecraft,
        # annotation and remaining project types are still fixtures: this checks
        # these particular descriptors and implementations, not a full build.
        # The real Iris/Shader facade is also exercised with a fake Iris API.
        api_classes = temp_path / "api-classes"
        api_classes.mkdir()
        replaced_fixtures = {
            "com/tacz/guns/api/item/IGun.java",
            "com/tacz/guns/api/item/gun/FireMode.java",
            "com/tacz/guns/api/entity/IGunOperator.java",
            "com/tacz/guns/api/entity/ReloadState.java",
            "com/tacz/guns/api/client/gameplay/IClientPlayerGunOperator.java",
        }
        fixture_root = ISOLATED / "ysm-fixtures"
        fixtures = sorted(fixture_root.rglob("*.java"))
        if not replaced_fixtures.issubset({p.relative_to(fixture_root).as_posix() for p in fixtures}):
            raise TestSetupError("The YSM API replacement manifest no longer matches the fixtures.")
        api_sources = [ROOT / path for path in [
            "src/main/java/com/tacz/guns/api/item/IGun.java",
            "src/main/java/com/tacz/guns/api/item/gun/FireMode.java",
            "src/main/java/com/tacz/guns/api/entity/IGunOperator.java",
            "src/main/java/com/tacz/guns/api/entity/ReloadState.java",
            "src/main/java/com/tacz/guns/api/entity/ShootResult.java",
            "src/main/java/com/tacz/guns/api/client/gameplay/IClientPlayerGunOperator.java",
            "src/main/java/com/tacz/guns/compat/ysm/YsmCompat.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisCompat.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisWorldPhase.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisHandAssignmentWarmup.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisWorldHookSignatures.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisWorldScopeSource.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisThermalDepthBias.java",
            "src/main/java/com/tacz/guns/compat/shader/ShaderCompat.java",
        ]]
        api_sources += [p for p in fixtures if p.relative_to(fixture_root).as_posix() not in replaced_fixtures]
        api_sources += sorted((ISOLATED / "api-fixtures").rglob("*.java"))
        api_sources += sorted((ISOLATED / "api-tests").rglob("*.java"))
        api_sources.append(ISOLATED / "SuiteLauncher.java")
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(api_classes), *map(str, api_sources)], timeout=180,
            display=f"Java 25 compiler: production gun/operator and shader APIs, {len(api_sources)} selected sources")
        api_classpath = os.pathsep.join([str(api_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", api_classpath, "SuiteLauncher", "api"],
            display="JUnit: production gun/operator and shader contracts against isolated fixtures")
        # Iris 1.11 and 1.12 have mutually exclusive fields under the SAME class
        # name. Compile/run a second JVM with a lazy singleton instead of INSTANCE;
        # this exercises the complete production facade without stale static state.
        lazy_classes = temp_path / "iris-lazy-classes"
        lazy_classes.mkdir()
        legacy_hand = ISOLATED / "api-fixtures/net/irisshaders/iris/pathways/HandRenderer.java"
        legacy_test = ISOLATED / "api-tests/com/tacz/guns/compat/iris/IrisHandPhaseContractTest.java"
        if legacy_hand not in api_sources or legacy_test not in api_sources:
            raise TestSetupError("Legacy Iris fixture/test missing from the API source manifest.")
        lazy_sources = [p for p in api_sources if p not in (legacy_hand, legacy_test)]
        lazy_sources += sorted((ISOLATED / "api-lazy-fixtures").rglob("*.java"))
        lazy_sources += sorted((ISOLATED / "api-lazy-tests").rglob("*.java"))
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(lazy_classes), *map(str, lazy_sources)], timeout=180,
            display=f"Java 25 compiler: Iris lazy-singleton fixture, {len(lazy_sources)} selected sources")
        lazy_classpath = os.pathsep.join([str(lazy_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", lazy_classpath, "SuiteLauncher", "iris-lazy"],
            display="JUnit: production hand phase facade against lazy Iris stand-in")
        # Compile the real WorldShader source/binding logic against fake Iris
        # descriptors and texture views, separately from the legacy Iris fixture.
        world_classes = temp_path / "iris-world-classes"
        world_classes.mkdir()
        world_sources = [ROOT / name for name in (
            "src/main/java/com/tacz/guns/compat/iris/IrisWorldScopeSource.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisWorldShaderScopeMask.java",
        )]
        world_sources += sorted((ISOLATED / "iris-world-fixtures").rglob("*.java"))
        world_sources += sorted((ISOLATED / "iris-world-tests").rglob("*.java"))
        world_sources.append(ISOLATED / "SuiteLauncher.java")
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(world_classes), *map(str, world_sources)], timeout=180,
            display=f"Java 25 compiler: WorldShader mask bridge, {len(world_sources)} selected sources")
        world_classpath = os.pathsep.join([str(world_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", world_classpath, "SuiteLauncher", "iris-world"],
            display="JUnit: WorldShader per-draw sampler bindings against isolated fixtures")
        # Compile the real early-assignment coordinator, material factories and
        # reflection facade together. Pipeline builders, Iris and GPU are fakes.
        material_classes = temp_path / "iris-material-classes"
        material_classes.mkdir()
        material_sources = [ROOT / name for name in (
            "src/main/java/com/tacz/guns/client/render/scope/ScopePipelinePrewarm.java",
            "src/main/java/com/tacz/guns/client/render/scope/ScopeBodyRenderTypes.java",
            "src/main/java/com/tacz/guns/client/render/scope/ScopeTextRenderTypes.java",
            "src/main/java/com/tacz/guns/client/model/bedrock/IlluminatedMaterials.java",
            "src/main/java/com/tacz/guns/client/particle/bedrock/particle/world/SnowstormMaterials.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisCompat.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisWorldPhase.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisHandAssignmentWarmup.java",
        )]
        material_sources += [ISOLATED / name for name in (
            "api-fixtures/com/tacz/guns/init/CompatRegistry.java",
            "api-fixtures/net/minecraft/client/renderer/SubmitNodeCollector.java",
            "api-fixtures/net/irisshaders/iris/api/v0/IrisProgram.java",
            "api-fixtures/javax/annotation/Nullable.java",
            "ysm-fixtures/net/minecraft/world/item/ItemStack.java",
            "ysm-fixtures/net/neoforged/fml/ModList.java",
            "ysm-fixtures/org/jetbrains/annotations/Nullable.java",
            "SuiteLauncher.java",
        )]
        material_sources += sorted((ISOLATED / "iris-material-fixtures").rglob("*.java"))
        material_sources += sorted((ISOLATED / "iris-material-tests").rglob("*.java"))
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(material_classes), *map(str, material_sources)], timeout=180,
            display=f"Java 25 compiler: production HAND material registration, {len(material_sources)} selected sources")
        material_classpath = os.pathsep.join([str(material_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", material_classpath, "SuiteLauncher", "iris-material"],
            display="JUnit: production material assignment and retry against isolated fixtures")
        # The target and wrapper own lifecycle state but do not require a real GPU
        # for ordering tests. Minecraft, texture views and the renderer are stand-ins.
        scope_classes = temp_path / "scope-classes"
        scope_classes.mkdir()
        scope_sources = [ROOT / name for name in (
            "src/main/java/com/tacz/guns/client/render/scope/ScopeMaskTarget.java",
            "src/main/java/com/tacz/guns/client/render/scope/ScopeMaskTextureHandle.java",
            "src/main/java/com/tacz/guns/client/render/scope/BorrowedScopeTextures.java",
        )]
        scope_sources += sorted((ISOLATED / "scope-fixtures").rglob("*.java"))
        scope_sources += sorted((ISOLATED / "scope-tests").rglob("*.java"))
        scope_sources += [ISOLATED / "ysm-fixtures/org/jetbrains/annotations/Nullable.java", ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(scope_classes), *map(str, scope_sources)], timeout=180,
            display=f"Java 25 compiler: scope target/handle lifecycle, {len(scope_sources)} selected sources")
        scope_classpath = os.pathsep.join([str(scope_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", scope_classpath, "SuiteLauncher", "scope"],
            display="JUnit: scope target and snapshotted texture-view lifecycle")
        # Exercise the complete production thermal material and accessors with
        # separate in-memory render/config/device fixtures; this does not draw.
        thermal_classes = temp_path / "thermal-classes"
        thermal_classes.mkdir()
        thermal_sources = [ROOT / name for name in (
            "src/main/java/com/tacz/guns/client/render/scope/ScopeThermalMaterial.java",
            "src/main/java/com/tacz/guns/mixin/client/ThermalRenderSetupAccessor.java",
            "src/main/java/com/tacz/guns/mixin/client/ThermalRenderTypeAccessor.java",
            "src/main/java/com/tacz/guns/mixin/client/ThermalTextureBindingAccessor.java",
        )]
        thermal_sources += sorted((ISOLATED / "thermal-fixtures").rglob("*.java"))
        thermal_sources += sorted((ISOLATED / "thermal-tests").rglob("*.java"))
        thermal_sources += [ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(thermal_classes), *map(str, thermal_sources)], timeout=180,
            display=f"Java 25 compiler: thermal material/accessors, {len(thermal_sources)} selected sources")
        thermal_classpath = os.pathsep.join([str(thermal_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", thermal_classpath, "SuiteLauncher", "thermal"],
            display="JUnit: thermal material selection against isolated fixtures")
        # Compile the actual relocated Molang implementation and particle context,
        # using upstream IEvaluationContext source (not the MAE release jar) and
        # tiny entity/annotation fixtures; no Minecraft renderer is loaded.
        molang_classes = temp_path / "molang-classes"
        molang_classes.mkdir()
        particle = ROOT / "src/main/java/com/tacz/guns/client/particle/bedrock"
        molang_sources = sorted((particle / "molang").rglob("*.java"))
        molang_sources += [particle / "common/molang/MolangEngineHelper.java",
                           particle / "particle/runtime/ParticleEvaluationContext.java",
                           particle / "particle/runtime/ParticleMolangEnvironment.java",
                           ROOT / "src/test/java/com/tacz/guns/client/particle/ParticleMolangRuntimeTest.java",
                           ISOLATED / "SuiteLauncher.java"]
        molang_sources += sorted((ISOLATED / "molang-vendor").rglob("*.java"))
        molang_sources += sorted((ISOLATED / "molang-fixtures").rglob("*.java"))
        molang_sources += sorted((ISOLATED / "molang-tests").rglob("*.java"))
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(molang_classes), *map(str, molang_sources)], timeout=180,
            display=f"Java 25 compiler: {len(molang_sources)} Molang production/vendor/fixture/test sources")
        molang_classpath = os.pathsep.join([str(molang_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", molang_classpath, "SuiteLauncher", "molang"],
            display="JUnit: actual particle Molang runtime against isolated entities")
        # The world-light group compiles the actual frame, pulse, rack renderer and
        # rack-surface classes. Its Minecraft, event, terrain projection and model
        # fixtures deliberately conflict with the other isolated worlds.
        light_classes = temp_path / "light-classes"
        light_classes.mkdir()
        light_sources = [ROOT / name for name in (
            "src/main/java/com/tacz/guns/client/render/light/WorldFlashFrame.java",
            "src/main/java/com/tacz/guns/client/render/light/SurfaceLights.java",
            "src/main/java/com/tacz/guns/client/render/light/RackSurfaceLight.java",
            "src/main/java/com/tacz/guns/client/render/light/SpillField.java",
            "src/main/java/com/tacz/guns/client/renderer/block/DisplayRackRenderer.java",
            "src/main/java/com/tacz/guns/client/event/DisplayRackHighlight.java",
        )]
        light_sources += sorted((ISOLATED / "light-fixtures").rglob("*.java"))
        light_sources += sorted((ISOLATED / "light-tests").rglob("*.java"))
        # Session synchronization is exercised with its actual method bodies and
        # fixture fields. The rest of NativeMuzzleEffects is not compiled here.
        native_source = ROOT / "src/main/java/com/tacz/guns/client/particle/NativeMuzzleEffects.java"
        native_template = (ISOLATED / "light-templates/NativeMuzzleEffects.java.template").read_text(encoding="utf-8")
        marker = "/* PRODUCTION METHODS */"
        if native_template.count(marker) != 1:
            raise TestSetupError("Expected exactly one native muzzle fixture method marker.")
        native_methods = "\n".join(extract_method(native_source, name)
                                   for name in ("synchronizeSession", "clearNativeState", "clear"))
        native_fixture = temp_path / "native-extract/com/tacz/guns/client/particle/NativeMuzzleEffects.java"
        native_fixture.parent.mkdir(parents=True)
        native_fixture.write_text(native_template.replace(marker, native_methods), encoding="utf-8")
        light_sources += [native_fixture, ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(light_classes), *map(str, light_sources)], timeout=180,
            display=f"Java 25 compiler: {len(light_sources)} light production/fixture/test sources")
        light_classpath = os.pathsep.join([str(light_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", light_classpath, "SuiteLauncher", "light"],
            display="JUnit: actual light extraction and rack submission against isolated fixtures")
        # Mesh parsing/submission and light policy are compiled from production;
        # GPU bake decisions use the current method bodies with fake fields/buffers.
        mesh_classes = temp_path / "mesh-classes"
        mesh_classes.mkdir()
        mesh_sources = [ROOT / name for name in (
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/TaczMeshyIntegration.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/render/PolyMeshTextureState.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/api/IPolyMeshBone.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/config/MeshyConfig.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/core/PolyMesh.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/core/PolyMeshModel.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/core/PolyMeshSnapshot.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/core/PolyMeshSupport.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/model/PolyMeshLightKey.java",
            "src/main/java/cn/sh1rocu/tacz/compat/meshloader/model/PolyMeshSubmission.java",
            "src/main/java/com/tacz/guns/util/IlluminatedLights.java",
            "src/main/java/com/tacz/guns/api/client/animation/AnimationListener.java",
            "src/main/java/com/tacz/guns/client/model/listener/camera/CameraRotateListener.java",
            "src/main/java/com/tacz/guns/compat/iris/IrisScopePipelineCompat.java",
            "src/main/java/com/tacz/guns/init/ModAttributes.java",
            "src/main/java/com/tacz/guns/resource/manager/TableRecipeManager.java",
            "src/main/java/com/tacz/guns/util/InputExtraCheck.java",
        )]
        mesh_sources += sorted((ISOLATED / "mesh-fixtures").rglob("*.java"))
        mesh_sources += sorted((ISOLATED / "mesh-tests").rglob("*.java"))
        mesh_sources += sorted((ISOLATED / "sync-fixtures").rglob("*.java"))
        mesh_sources += sorted((ISOLATED / "sync-tests").rglob("*.java"))
        # Only the texture preload and invalidation methods are real; render/GPU fields are fixtures.
        gpu_template = (ISOLATED / "mesh-templates/PolyMeshGpuRenderer.java.template").read_text(encoding="utf-8")
        if gpu_template.count(marker) != 1:
            raise TestSetupError("Expected exactly one GPU texture fixture method marker.")
        gpu_source = ROOT / "src/main/java/cn/sh1rocu/tacz/compat/meshloader/render/PolyMeshGpuRenderer.java"
        gpu_methods = "\n".join(extract_method(gpu_source, name) for name in ("touchTexture", "onResourceReload"))
        gpu_fixture = temp_path / "mesh-gpu-extract/cn/sh1rocu/tacz/compat/meshloader/render/PolyMeshGpuRenderer.java"
        gpu_fixture.parent.mkdir(parents=True)
        gpu_fixture.write_text(gpu_template.replace(marker, gpu_methods), encoding="utf-8")
        mesh_template = (ISOLATED / "mesh-templates/MeshBakeFixture.java.template").read_text(encoding="utf-8")
        if mesh_template.count(marker) != 1:
            raise TestSetupError("Expected exactly one mesh bake fixture method marker.")
        model_source = ROOT / "src/main/java/cn/sh1rocu/tacz/compat/meshloader/model/TaczPolyMeshGunModel.java"
        mesh_methods = "\n".join((extract_method(model_source, "ensureBaked"),
                                   extract_method(model_source, "ensureWorldBaked", "Map<String, PolyMeshGpuRenderer.BakedBone>"),
                                   extract_method(model_source, "releaseBaked"),
                                   extract_method(model_source, "releaseWorldBaked")))
        mesh_fixture = temp_path / "mesh-extract/cn/sh1rocu/tacz/compat/meshloader/model/MeshBakeFixture.java"
        mesh_fixture.parent.mkdir(parents=True)
        mesh_fixture.write_text(mesh_template.replace(marker, mesh_methods), encoding="utf-8")
        shell_template = (ISOLATED / "sync-templates/ShellRegistryFixture.java.template").read_text(encoding="utf-8")
        if shell_template.count(marker) != 1:
            raise TestSetupError("Expected exactly one shell registry fixture method marker.")
        shell_source = ROOT / "src/main/java/com/tacz/guns/client/model/BedrockGunModel.java"
        shell_fixture = temp_path / "shell-extract/com/tacz/guns/client/model/ShellRegistryFixture.java"
        shell_fixture.parent.mkdir(parents=True)
        shell_fixture.write_text(shell_template.replace(marker, extract_method(shell_source, "cacheShellOriginNodes")), encoding="utf-8")
        preview_template = (ISOLATED / "sync-templates/GunPreviewFixture.java.template").read_text(encoding="utf-8")
        if preview_template.count(marker) != 1:
            raise TestSetupError("Expected exactly one workbench preview fixture method marker.")
        preview_source = ROOT / "src/main/java/com/tacz/guns/client/gui/GunSmithTableScreen.java"
        preview_fixture = temp_path / "preview-extract/com/tacz/guns/client/gui/GunPreviewFixture.java"
        preview_fixture.parent.mkdir(parents=True)
        preview_fixture.write_text(preview_template.replace(marker, extract_method(preview_source, "renderLeftModel")), encoding="utf-8")
        recoil_template = (ISOLATED / "sync-templates/CameraRecoilFixture.java.template").read_text(encoding="utf-8")
        if recoil_template.count(marker) != 1:
            raise TestSetupError("Expected exactly one camera recoil fixture method marker.")
        recoil_source = ROOT / "src/main/java/com/tacz/guns/client/event/CameraSetupEvent.java"
        recoil_methods = "\n".join((extract_method(recoil_source, "applyCameraRecoil"),
                                    extract_method(recoil_source, "fmt", "String")))
        recoil_fixture = temp_path / "recoil-extract/com/tacz/guns/client/event/CameraRecoilFixture.java"
        recoil_fixture.parent.mkdir(parents=True)
        recoil_fixture.write_text(recoil_template.replace(marker, recoil_methods), encoding="utf-8")
        minecart_template = (ISOLATED / "sync-templates/TargetMinecartFixture.java.template").read_text(encoding="utf-8")
        if minecart_template.count(marker) != 1:
            raise TestSetupError("Expected exactly one target minecart fixture method marker.")
        minecart_source = ROOT / "src/main/java/com/tacz/guns/entity/TargetMinecart.java"
        minecart_fixture = temp_path / "minecart-extract/com/tacz/guns/entity/TargetMinecartFixture.java"
        minecart_fixture.parent.mkdir(parents=True)
        minecart_fixture.write_text(minecart_template.replace(marker, extract_method(minecart_source, "shouldSourceDestroy")), encoding="utf-8")
        names_template = (ISOLATED / "sync-templates/ItemNameFixture.java.template").read_text(encoding="utf-8")
        for names_marker, source in (
                ("/* GUN NAME */", "src/main/java/com/tacz/guns/api/item/gun/AbstractGunItem.java"),
                ("/* AMMO NAME */", "src/main/java/com/tacz/guns/item/AmmoItem.java"),
                ("/* ATTACHMENT NAME */", "src/main/java/com/tacz/guns/item/AttachmentItem.java"),
                ("/* TABLE NAME */", "src/main/java/com/tacz/guns/item/GunSmithTableItem.java")):
            if names_template.count(names_marker) != 1:
                raise TestSetupError(f"Expected exactly one item-name fixture marker: {names_marker}.")
            names_template = names_template.replace(names_marker, extract_method(ROOT / source, "getName", "Component"))
        names_fixture = temp_path / "names-extract/com/tacz/guns/item/ItemNameFixture.java"
        names_fixture.parent.mkdir(parents=True)
        names_fixture.write_text(names_template, encoding="utf-8")
        travel_template = (ISOLATED / "sync-templates/DimensionTravelFixture.java.template").read_text(encoding="utf-8")
        for travel_marker, source, method in (
                ("/* MOB METHOD */", "src/main/java/com/tacz/guns/event/TravelToDimensionEvent.java", "onMobDimensionChange"),
                ("/* PLAYER METHOD */", "src/main/java/com/tacz/guns/event/TravelToDimensionEvent.java", "onPlayerChangedDimension"),
                ("/* MIXIN CALLBACK */", "src/main/java/com/tacz/guns/mixin/common/EntityMixin.java", "tacz$afterMobDimensionTravel")):
            if travel_template.count(travel_marker) != 1:
                raise TestSetupError(f"Expected exactly one dimension-travel fixture marker: {travel_marker}.")
            travel_template = travel_template.replace(travel_marker, extract_method(ROOT / source, method))
        travel_fixture = temp_path / "travel-extract/com/tacz/guns/event/DimensionTravelFixture.java"
        travel_fixture.parent.mkdir(parents=True)
        travel_fixture.write_text(travel_template, encoding="utf-8")
        mesh_sources += [gpu_fixture, mesh_fixture, shell_fixture, preview_fixture, recoil_fixture, minecart_fixture, names_fixture,
                         travel_fixture, ISOLATED / "fixtures/javax/annotation/Nullable.java",
                         ISOLATED / "api-fixtures/javax/annotation/Nonnull.java",
                         ISOLATED / "ysm-fixtures/org/jetbrains/annotations/NotNull.java", ISOLATED / "SuiteLauncher.java"]
        run(compiler + ["-source", "25", "-target", "25", "-encoding", "UTF-8", "-sourcepath", str(empty_sourcepath),
                        "-cp", classpath, "-d", str(mesh_classes), *map(str, mesh_sources)], timeout=180,
            display=f"Java 25 compiler: {len(mesh_sources)} mesh production/extract/fixture/test sources")
        mesh_classpath = os.pathsep.join([str(mesh_classes), classpath])
        run([java, "-ea", "-Xmx512m", "-cp", mesh_classpath, "SuiteLauncher", "mesh"],
            display="JUnit: mesh normals, CPU submission and GPU bake decisions against fixtures")
        run([java, "-ea", "-Xmx512m", "-cp", mesh_classpath, "SuiteLauncher", "sync"],
            display="JUnit: shell, recoil, input, minecart, workbench scissor and Iris prewarm against fixtures")
        print("Isolated suite completed; this is NOT a Gradle build or Minecraft/NeoForge integration test.", flush=True)
        if args.fail_on_known_issues:
            print("Strict mode: known issue probes remain open; returning exit code 2.", file=sys.stderr)
            return 2
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (TestSetupError, OSError, subprocess.CalledProcessError) as exc:
        print(f"Isolated test setup/run failed: {exc}", file=sys.stderr)
        raise SystemExit(1)
