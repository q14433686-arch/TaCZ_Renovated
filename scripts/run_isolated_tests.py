#!/usr/bin/env python3
"""Run the 26.3-inherited isolated contracts that this line has already adopted.

本脚本是本仓 26.2 线的**可复现隔离验证入口**，与 26.3 的
``scripts/run_isolated_tests.py`` 同源，但只跑本线已经接进来的组：

* ``molang`` —— 真实 JUnit 5.12.2 + 真实 LuaJ 3.0.1 上跑移植自 26.3 的 Bedrock Molang
  运行时（``com.tacz.guns.client.particle.bedrock.molang``）与粒子求值环境，MC 实体由
  ``tests/isolated/molang-fixtures`` 的替身提供；共 11 项。
* ``core``   —— ``GunTimeTest``（暂停感知时钟的冻结幂等与 epoch 不回退）；共 1 项。

它**不**证明完整工程可编译、NeoForge 运行正确或 GPU 渲染正确；正式构建与实机验收另计。

用法::

    python3 scripts/run_isolated_tests.py --java <java25> --javac <javac25>
    python3 scripts/run_isolated_tests.py --junit-dir /path/to/jars --groups molang

需要 JDK 25（``javac`` 与 ``java``），以及 9 个固定 JUnit/ASM jar（默认不联网下载：
用 ``--junit-dir`` 或在 ``--fetch-junit-github`` 显式允许时按固定 SHA-512 校验后下载）。
"""

from __future__ import annotations

import argparse
import hashlib
import os
from pathlib import Path
import re
import shlex
import subprocess
import sys
import tempfile
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
ISOLATED = ROOT / "tests/isolated"
LUAJ = ROOT / "libs/luaj-jse-3.0.1.jar"

# 与 26.3 完全相同的固定构件与 SHA-512（见 tests/isolated/README.md）。
ARTIFACTS = {
    "junit-jupiter-api-5.12.2.jar": ("org/junit/jupiter/junit-jupiter-api/5.12.2", "cfc017675fd2fb8b54974845fd1d68e2c42534e59a03dde5b0f58ef4e77b22c0793d66f1a4446467caf6b7ce6ad533636ede078507ecbcedfa78ad8d8a831993"),
    "junit-jupiter-engine-5.12.2.jar": ("org/junit/jupiter/junit-jupiter-engine/5.12.2", "430e070046494943b14f4b8337112c1f3c932e20218729c1b023a0ef7d7e8909ef314b841957d5002b42f4e0b07fa0408a0db7a83f89d625c55b5598400b4573"),
    "junit-jupiter-params-5.12.2.jar": ("org/junit/jupiter/junit-jupiter-params/5.12.2", "d2ce4d3bd3d44f0cd8e49aaa6dcfb6a322995a9fc616f733c27290e952adc045897ede39f636392971057d51f14c29e6dc72421b0a78bd026ffbe5d1de191578"),
    "junit-platform-commons-1.12.2.jar": ("org/junit/platform/junit-platform-commons/1.12.2", "633fc69494adde3750ae5003097bbeea1b7d4b68a079f11dac53733ce00eb7e00d1cd5276879ce88a5b1e6889f100b07b422c1f9e575485e86c3cccc8b06dbfa"),
    "junit-platform-engine-1.12.2.jar": ("org/junit/platform/junit-platform-engine/1.12.2", "e240f0a2ac871683fb327d27cf75e1a3887df1316b7a828ff2a17bd496e4fb48ca44b9d49c8bf1164683f155410fddf623a3beaae61608e4af76342eae484edc"),
    "junit-platform-launcher-1.12.2.jar": ("org/junit/platform/junit-platform-launcher/1.12.2", "f2f926a59d2d00c4093625112dfa79e66a6045d3419b510a247bbeb6025d3b3ce03c7d5bb487eb76e4f300f5d85411ba8453d106391d911bf8ce18747b70981f"),
    "opentest4j-1.3.0.jar": ("org/opentest4j/opentest4j/1.3.0", "78fc698a7871bb50305e3657893c10500595f043348d875f57bc39ca4a6a51eda3967b7c8c8a7ec3e8f85f2171bca4aa98823e912e416e87e81c6ba5b70a37c3"),
    "apiguardian-api-1.1.2.jar": ("org/apiguardian/apiguardian-api/1.1.2", "d7ccd0e7019f1a997de39d66dc0ad4efe150428fdd7f4c743c93884f1602a3e90135ad34baea96d5b6d925ad6c0c8487c8e78304f0a089a12383d4a62e2c9a61"),
    "asm-9.7.1.jar": ("org/ow2/asm/asm/9.7.1", "4767b01603dad5c79cc1e2b5f3722f72b1059d928f184f446ba11badeb1b381b3a3a9a801cc43d25d396df950b09d19597c73173c411b1da890de808b94f1f50"),
}

# 26.3 的 GitHub 镜像（固定提交）；仅在显式 --fetch-junit-github 时使用，仍逐个校验 SHA-512。
MIRROR_REPO = "thimiraprashan/it3030-paf-2026-smart-campus-group26"
MIRROR_REF = "5cbef1a9f91e6593c2a1d3a5ff9bfa2a871ba8e6"


class SetupError(Exception):
    pass


def run(command: list[str], display: str | None = None, timeout: int = 600) -> None:
    print("+", display or shlex.join(command), flush=True)
    try:
        subprocess.run(command, cwd=ROOT, check=True, timeout=timeout)
    except subprocess.TimeoutExpired as exc:
        raise SetupError(f"Command timed out after {timeout}s: {display or command[0]}") from exc
    except subprocess.CalledProcessError as exc:
        raise SetupError(f"{display or command[0]} exited {exc.returncode}; see diagnostics above.") from exc


def check_version(command: list[str], pattern: str, description: str) -> None:
    try:
        result = subprocess.run(command + ["-version"], cwd=ROOT, capture_output=True, text=True, check=True, timeout=60)
    except (OSError, subprocess.SubprocessError) as exc:
        raise SetupError(f"Cannot run {description}: {exc}") from exc
    output = (result.stdout + result.stderr).strip()
    match = re.search(pattern, output)
    if not match or int(match.group(1)) != 25:
        raise SetupError(f"{description} must be Java 25; got: {output}")
    print(f"{description}: {output.splitlines()[0]}", flush=True)


def junit_jars(directory: Path, fetch: bool) -> list[Path]:
    directory.mkdir(parents=True, exist_ok=True)
    jars = []
    for name, (maven_path, expected) in ARTIFACTS.items():
        path = directory / name
        if not path.is_file():
            if not fetch:
                raise SetupError(f"Missing {path}; supply the exact jars with --junit-dir, or explicitly allow --fetch-junit-github.")
            url = (f"https://api.github.com/repos/{MIRROR_REPO}/contents/.m2-temp/{maven_path}/{name}?ref={MIRROR_REF}")
            request = urllib.request.Request(url, headers={"Accept": "application/vnd.github.raw", "User-Agent": "TaCZ-isolated-tests"})
            print(f"Fetching {name} from the pinned GitHub mirror", flush=True)
            try:
                with urllib.request.urlopen(request, timeout=60) as response:
                    data = response.read(4 * 1024 * 1024 + 1)
            except OSError as exc:
                raise SetupError(f"Could not fetch {url}: {exc}") from exc
            if len(data) > 4 * 1024 * 1024 or hashlib.sha512(data).hexdigest() != expected:
                raise SetupError(f"Downloaded {name} failed its SHA-512 check; no file was saved.")
            temporary = directory / (name + ".part")
            temporary.write_bytes(data)
            temporary.replace(path)
        if path.stat().st_size > 4 * 1024 * 1024:
            raise SetupError(f"Unexpected size for {path}; refusing to execute it.")
        if hashlib.sha512(path.read_bytes()).hexdigest() != expected:
            raise SetupError(f"SHA-512 mismatch for {path}; refusing to execute it.")
        jars.append(path.resolve())
    print(f"Verified {len(jars)} pinned JUnit/support/ASM jars by SHA-512.", flush=True)
    return jars


def molang_sources() -> list[Path]:
    """Only the sources the 26.3 suite compiles for this group (no renderer, no MC classes)."""
    particle = ROOT / "src/main/java/com/tacz/guns/client/particle/bedrock"
    sources = sorted((particle / "molang").rglob("*.java"))
    sources += [particle / "common/molang/MolangEngineHelper.java",
                particle / "particle/runtime/ParticleEvaluationContext.java",
                particle / "particle/runtime/ParticleMolangEnvironment.java"]
    sources += [ISOLATED / "SuiteLauncher.java"]
    sources += sorted((ISOLATED / "molang-vendor").rglob("*.java"))
    sources += sorted((ISOLATED / "molang-fixtures").rglob("*.java"))
    sources += sorted((ISOLATED / "molang-tests").rglob("*.java"))
    missing = [str(p) for p in sources if not p.is_file()]
    if missing:
        raise SetupError("Missing isolated sources (moved or deleted): " + ", ".join(missing))
    return sources


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--junit-dir", type=Path, help="directory containing the nine pinned jars (or TACZ_JUNIT_DIR)")
    parser.add_argument("--fetch-junit-github", action="store_true", help="explicitly download missing pinned jars from the pinned GitHub mirror")
    parser.add_argument("--java", help="Java 25 executable; defaults to JAVA_HOME/bin/java or PATH")
    parser.add_argument("--javac", help="Java 25 compiler; defaults to JAVA_HOME/bin/javac or PATH. "
                                        "May be a full command line (e.g. a JRE-only sandbox's documented "
                                        "javac fallback: --javac \"node <java-web>/dist/cli.js com.sun.tools.javac.Main\")")
    parser.add_argument("--groups", default="molang,core", help="comma separated: molang,core (default both)")
    args = parser.parse_args()

    java_home = os.environ.get("JAVA_HOME")
    java = args.java or (str(Path(java_home) / "bin/java") if java_home else "java")
    javac = shlex.split(args.javac) if args.javac else [str(Path(java_home) / "bin/javac") if java_home else "javac"]
    groups = [g.strip() for g in args.groups.split(",") if g.strip()]
    unknown = set(groups) - {"molang", "core"}
    if unknown:
        parser.error(f"unknown groups: {', '.join(sorted(unknown))}")

    try:
        check_version([java], r'(?:openjdk|java) version "(\d+)', "Java runtime")
        check_version(javac, r"javac\s+(\d+)", "Java compiler")
        junit_dir = args.junit_dir or (Path(os.environ["TACZ_JUNIT_DIR"]) if os.environ.get("TACZ_JUNIT_DIR") else None)
        jars = junit_jars(junit_dir or Path(tempfile.mkdtemp(prefix="tacz-junit-")), args.fetch_junit_github)
        classpath = os.pathsep.join(str(p) for p in [*jars, LUAJ])
        if not LUAJ.is_file():
            raise SetupError(f"Missing {LUAJ} (the repository ships it).")

        with tempfile.TemporaryDirectory(prefix="tacz-isolated-") as temporary:
            empty_sourcepath = Path(temporary) / "no-sourcepath"
            empty_sourcepath.mkdir()
            classes = Path(temporary) / "classes"
            classes.mkdir()
            if "molang" in groups:
                sources = molang_sources()
                run([*javac, "-source", "25", "-target", "25", "-encoding", "UTF-8",
                     "-sourcepath", str(empty_sourcepath), "-cp", classpath,
                     "-d", str(classes), *map(str, sources)],
                    display=f"javac: {len(sources)} Molang production/vendor/fixture/test sources")
                run([java, "-ea", "-Xmx512m", "-cp", os.pathsep.join([str(classes), classpath]), "SuiteLauncher", "molang"],
                    display="JUnit: actual particle Molang runtime against isolated entities (11 expected)")
            if "core" in groups:
                core_classes = Path(temporary) / "core-classes"
                core_classes.mkdir()
                sources = [ROOT / "src/main/java/com/tacz/guns/util/time/GunTime.java",
                           ROOT / "src/test/java/com/tacz/guns/util/time/GunTimeTest.java",
                           ISOLATED / "SuiteLauncher.java"]
                run([*javac, "-source", "25", "-target", "25", "-encoding", "UTF-8", "-cp", classpath,
                     "-d", str(core_classes), *map(str, sources)],
                    display="javac: GunTime and its reviewed test")
                run([java, "-ea", "-Xmx512m", "-cp", os.pathsep.join([str(core_classes), classpath]), "SuiteLauncher", "core"],
                    display="JUnit: pause-aware clock contract (1 expected)")
    except SetupError as exc:
        print(f"::error::{exc}", file=sys.stderr)
        return 1
    print("Isolated contracts: OK (this is not a full build and not an in-game test).", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
