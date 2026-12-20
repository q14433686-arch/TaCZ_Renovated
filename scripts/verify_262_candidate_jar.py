#!/usr/bin/env python3
"""Audit a built 26.2 candidate's archive contents; not a game or legal-compliance test."""
from __future__ import annotations

import hashlib
import io
import json
from pathlib import Path
import sys
import tomllib
import zipfile

ROOT = Path(__file__).resolve().parent.parent
EXPECTED_VERSION = "1.2.0+neoforge.26.2.R1-hotfix"
GUNPACK = "assets/tacz/custom/tacz_default_gun/"
LR_PREFIXES = ("assets/lrtactical/", "data/lrtactical/")
LICENSES = (
    "MAE-LICENSE.txt",
    "LuaJ-MIT.txt",
    "Mocha-MIT.txt",
    "SimpleBedrockModel-LGPL-3.0.txt",
    "SimpleBedrockModel.NOTICE.md",
    "fabric-loader-APACHE-2.0.txt",
)
LOCAL_LIBS = {
    "org.luaj.vm2": ("libs/luaj-jse-3.0.1.jar", "org/luaj/vm2/LuaError.class"),
    "org.apache.commons.math3": ("libs/commons-math3-3.6.1.jar", "org/apache/commons/math3/util/FastMath.class"),
}
CORE_CLASSES = (
    "com/tacz/guns/GunMod.class",
    "com/tacz/guns/item/ModernKineticGunScriptAPI.class",
    "com/tacz/guns/entity/shooter/GunScriptGuard.class",
    "com/tacz/guns/util/CycleTaskHelper.class",
    "com/tacz/guns/client/particle/bedrock/molang/runtime/MolangCompiler.class",
)


class AuditError(Exception):
    pass


def require(value: bool, message: str) -> None:
    if not value:
        raise AuditError(message)


def read(archive: zipfile.ZipFile, path: str) -> bytes:
    try:
        return archive.read(path)
    except KeyError as exc:
        raise AuditError(f"missing archive entry: {path}") from exc


def properties(root: Path) -> dict[str, str]:
    result = {}
    for line in (root / "gradle.properties").read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            result[key.strip()] = value.strip()
    return result


def manifest_fields(data: bytes) -> dict[str, str]:
    text = data.decode("utf-8").replace("\r\n", "\n").replace("\n ", "")
    return {key.lower(): value for line in text.split("\n") if ": " in line
            for key, value in [line.split(": ", 1)]}


def resource_files(root: Path, prefixes: tuple[str, ...]) -> dict[str, Path]:
    sources: dict[str, Path] = {}
    for source_root in (root / "src/main/resources", root / "src/generated/resources"):
        for prefix in prefixes:
            directory = source_root / prefix
            if not directory.is_dir():
                continue
            for path in directory.rglob("*"):
                if not path.is_file() and not path.is_symlink():
                    continue
                relative = path.relative_to(source_root).as_posix()
                if relative.endswith(".bbmodel"):
                    continue  # excluded by processResources
                require(not path.is_symlink(), f"resource is a symlink: {relative}")
                require(relative not in sources, f"duplicate resource source: {relative}")
                sources[relative] = path
    return sources


def audit_resources(archive: zipfile.ZipFile, files: set[str], root: Path,
                    prefixes: tuple[str, ...], label: str) -> None:
    sources = resource_files(root, prefixes)
    bundled = {name for name in files if name.startswith(prefixes)}
    require(bool(sources), f"{label} source is empty")
    require(sources.keys() == bundled,
            f"{label} file set differs: missing={sorted(sources.keys() - bundled)[:3]}, "
            f"extra={sorted(bundled - sources.keys())[:3]}")
    for name, path in sorted(sources.items()):
        require(read(archive, name) == path.read_bytes(), f"{label} bytes differ: {name}")
    print(f"{label}: {len(sources)} files match the target resource roots")


def audit(jar: Path, root: Path = ROOT) -> str:
    props = properties(root)
    require(props.get("mod_id") == "tacz" and props.get("mod_version") == EXPECTED_VERSION,
            "checkout is not the pinned 26.2 candidate")
    require(props.get("minecraft_version") == "26.2" and props.get("minecraft_version_range") == "[26.2]"
            and props.get("neo_version") == "26.2.0.64", "wrong game or loader version")
    resources = root / "src/main/resources"
    with zipfile.ZipFile(jar) as archive:
        names = [info.filename for info in archive.infolist() if not info.is_dir()]
        files = set(names)
        require(len(files) == len(names), "duplicate non-directory entries in outer jar")
        require(not any(name.startswith("/") or ".." in name.split("/") for name in files),
                "unsafe archive entry path")
        metadata = tomllib.loads(read(archive, "META-INF/neoforge.mods.toml").decode("utf-8"))
        mods = metadata.get("mods", [])
        require(len(mods) == 1 and mods[0].get("modId") == "tacz"
                and mods[0].get("version") == EXPECTED_VERSION, "wrong packaged mod identity")
        require(metadata.get("license") == props.get("mod_license"), "wrong mod license metadata")
        dependencies = metadata.get("dependencies", {}).get("tacz", [])
        for mod_id, version in (("minecraft", "[26.2]"), ("neoforge", "[26.2.0.64,)")):
            require(any(d.get("modId") == mod_id and d.get("type") == "required"
                        and d.get("versionRange") == version for d in dependencies),
                    f"wrong or missing required {mod_id} range")
        print(f"metadata: {EXPECTED_VERSION}; Minecraft 26.2, NeoForge >=26.2.0.64")

        configs = {path.name: path for path in resources.glob("*mixins*.json")}
        declared = [entry.get("config") for entry in metadata.get("mixins", [])]
        require(bool(configs) and len(declared) == len(set(declared)) and set(declared) == set(configs),
                "mixin declarations do not match target sources")
        entries = 0
        for name, source in sorted(configs.items()):
            raw = read(archive, name)
            require(raw == source.read_bytes(), f"mixin config differs: {name}")
            config = json.loads(raw)
            package = config.get("package", "").replace(".", "/")
            require(bool(package), f"missing mixin package: {name}")
            for section in ("mixins", "client", "server"):
                for classname in config.get(section, []):
                    path = f"{package}/{classname.replace('.', '/')}.class"
                    require(path in files, f"missing compiled mixin: {path}")
                    entries += 1
            plugin = config.get("plugin")
            if plugin:
                require(plugin.replace(".", "/") + ".class" in files, f"missing mixin plugin: {plugin}")
        for path in CORE_CLASSES:
            require(path in files, f"missing core class: {path}")
        at = "META-INF/accesstransformer.cfg"
        require(read(archive, at) == (resources / at).read_bytes(), "access transformer differs")
        print(f"mixins: {len(configs)} configs, {entries} declared classes; core classes and AT present")

        audit_resources(archive, files, root, (GUNPACK,), "default gunpack")
        audit_resources(archive, files, root, LR_PREFIXES, "LR namespace")
        for name in LICENSES:
            path = "META-INF/licenses/" + name
            require(read(archive, path) == (resources / path).read_bytes(), f"license or notice differs: {path}")
        require(read(archive, "META-INF/licenses/TaCZ-GPL-3.0.txt") == (root / "LICENSE").read_bytes(),
                "packaged GPL text differs from target LICENSE")
        print(f"notices: {len(LICENSES) + 1} match target files; legal review remains necessary")

        jarjar = json.loads(read(archive, "META-INF/jarjar/metadata.json"))
        jars = jarjar.get("jars", [])
        require(isinstance(jars, list) and len(jars) == len(LOCAL_LIBS), "unexpected Jar-in-Jar entry count")
        indexed = {}
        for entry in jars:
            identifier = entry["identifier"]
            module = identifier["artifact"]
            require(identifier["group"] == "" and module in LOCAL_LIBS and module not in indexed,
                    f"unknown or duplicate local library: {module}")
            path = entry["path"]
            require(path.startswith("META-INF/jarjar/") and path.endswith(".jar") and path in files,
                    f"invalid nested library path: {path}")
            require(not entry.get("isObfuscated", False), f"unexpected obfuscated library: {module}")
            indexed[module] = path
        nested_paths = set(indexed.values())
        require(len(nested_paths) == len(LOCAL_LIBS) and
                {p for p in files if p.startswith("META-INF/jarjar/") and p.endswith(".jar")} == nested_paths,
                "unreferenced, shared or missing nested library")
        for module, (source, sentinel) in LOCAL_LIBS.items():
            with zipfile.ZipFile(io.BytesIO(read(archive, indexed[module]))) as nested, \
                    zipfile.ZipFile(root / source) as original:
                nested_names = [info.filename for info in nested.infolist() if not info.is_dir()]
                require(len(nested_names) == len(set(nested_names)), f"duplicate entry in {module}")
                manifest = manifest_fields(read(nested, "META-INF/MANIFEST.MF"))
                require(manifest.get("automatic-module-name") == module and manifest.get("fmlmodtype") == "LIBRARY",
                        f"wrong local library module manifest: {module}")
                require(read(nested, sentinel) == read(original, sentinel), f"library sentinel differs: {module}")
        print("Jar-in-Jar: LuaJ and Commons Math metadata, module names and sentinel classes verified")
    with jar.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    print(f"jar SHA-256: {digest}  {jar.name}")
    print("Archive audit passed; no game, mixin runtime, multiplayer or legal-compliance claim is made.")
    return digest


def main() -> int:
    if len(sys.argv) != 2:
        print(f"usage: {sys.argv[0]} JAR_OR_BUILD_LIBS_DIRECTORY", file=sys.stderr)
        return 2
    path = Path(sys.argv[1])
    jars = sorted(p for p in path.glob("*.jar") if not p.name.endswith("-sources.jar")) if path.is_dir() else [path]
    if len(jars) != 1:
        print(f"ERROR: expected exactly one binary jar, found {len(jars)}", file=sys.stderr)
        return 1
    try:
        audit(jars[0])
    except (AuditError, OSError, ValueError, KeyError, TypeError, zipfile.BadZipFile) as exc:
        print(f"ERROR: candidate audit failed: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
