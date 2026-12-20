#!/usr/bin/env python3
"""Check a built distribution's contents; this does not launch Minecraft or verify license compliance."""
from __future__ import annotations

import hashlib
import io
import json
import os
from pathlib import Path
import sys
import tomllib
import zipfile

from lr_retired_samples import RETIRED_LR_RESOURCE_PATHS
from port_lrtactical_assets import Assets, AssetError

ROOT = Path(__file__).resolve().parent.parent
GUNPACK = "assets/tacz/custom/tacz_default_gun/"
GENERATED = "com/tacz/guns/client/particle/bedrock/molang/generated/"
THERMAL_SHADERS = (
    "assets/tacz/shaders/core/scope_body.vsh",
    "assets/tacz/shaders/core/thermal_coverage.vsh",
    "assets/tacz/shaders/core/thermal_coverage.fsh",
)
THERMAL_CLASSES = (
    "com/tacz/guns/client/render/scope/ScopeThermalMaterial.class",
    "com/tacz/guns/client/render/scope/ScopeThermalMaterial$Experimental.class",
)
CONTROLLABLE_CLASSES = (
    "com/tacz/guns/compat/controllable/ControllableCompat.class",
    "com/tacz/guns/compat/controllable/ControllableInner.class",
    "com/tacz/guns/compat/controllable/ControllableInner$1.class",
)
LOOT_MODIFIER_RESOURCE = "data/tacz/loot_modifiers/gun_pack_injection.json"
LOOT_MODIFIER_CLASSES = (
    "com/tacz/guns/init/ModLoot.class",
    "com/tacz/guns/loot/GunPackLootModifier.class",
    "com/tacz/guns/loot/LootTableInjectorModifier.class",
)
LICENSES = (
    "MaydayAnimationEngine-MIT.txt",
    "SimpleBedrockModel-LGPL-3.0.txt",
    "SimpleBedrockModel.NOTICE.md",
    "fabric-loader-APACHE-2.0.txt",
)
LOCAL_LIBS = {
    "org.luaj.vm2": ("libs/luaj-jse-3.0.1.jar", "org/luaj/vm2/LuaError.class"),
    "org.apache.commons.math3": ("libs/commons-math3-3.6.1.jar", "org/apache/commons/math3/util/FastMath.class"),
}


class AuditError(Exception):
    pass


def require(condition: bool, message: str) -> None:
    if not condition:
        raise AuditError(message)


def read_entry(archive: zipfile.ZipFile, path: str) -> bytes:
    try:
        return archive.read(path)
    except KeyError as exc:
        raise AuditError(f"missing archive entry: {path}") from exc


def audit_lr_assets(archive: zipfile.ZipFile, files: set[str], root: Path) -> None:
    """Compare the revocable LR set, overrides, merged keys and notices to the checkout.

    An entirely withdrawn set is also valid, but a partial withdrawal fails closed.
    This is a byte/provenance check, not a grant of rights or a runtime resource test.
    """
    for source, destination in (
            ("LICENSES/LRTactical-Assets.NOTICE.md", "META-INF/licenses/LRTactical-Assets.NOTICE.md"),
            ("LRTACTICAL_ASSETS.tsv", "META-INF/licenses/LRTACTICAL_ASSETS.tsv")):
        require(read_entry(archive, destination) == (root / source).read_bytes(),
                f"LR notice/ledger differs: {destination}")
    try:
        assets = Assets(root)
        shipped = {row["path"] for row in assets.rows if row["status"] == "ship"}
        require(bool(shipped), "LR ledger has no recorded resource set")
        isolated = assets.iso_files()
        if isolated:
            problems = assets.verify()
            require(not problems, "LR source verification failed: " + "; ".join(problems[:3]))
            for row in assets.rows:
                status, path = row["status"], row["path"]
                if status in ("ship", "override-main", "merge-main"):
                    source = (assets.iso if status == "ship" else assets.main) / path
                    require(read_entry(archive, path) == source.read_bytes(), f"LR jar bytes differ: {path}")
            print(f"LR assets: {len(shipped)} isolated files, overrides and merged JSON match checkout")
        else:
            # --remove leaves the ledger/notices in place but restores the recorded
            # placeholders and removes only the imported keys from the merged files.
            require(not (shipped & files), "withdrawn LR assets still appear in jar")
            problems = assets.verify_withdrawn()
            require(not problems, "LR withdrawn source verification failed: " + "; ".join(problems[:3]))
            for row in assets.rows:
                status, path = row["status"], row["path"]
                if status in ("override-main", "merge-main"):
                    source = assets.main / path
                    require(read_entry(archive, path) == source.read_bytes(), f"LR withdrawn jar bytes differ: {path}")
            print("LR assets: withdrawn set absent; placeholders and merged-key removals verified")

        # A flat jar no longer records which source root supplied an entry. Compare
        # the entire LR namespace (including project-owned files outside the ledger)
        # with its allowed source roots so an extra/changed jar file cannot evade the
        # revocable-set check. This is not a search for renamed copies elsewhere.
        prefixes = ("assets/lrtactical/", "data/lrtactical/")
        sources: dict[str, Path] = {}
        for source_root in (assets.main, assets.iso, root / "src/generated/resources"):
            for prefix in prefixes:
                directory = source_root / prefix
                if not directory.exists():
                    continue
                for source in directory.rglob("*"):
                    if not source.is_file() and not source.is_symlink():
                        continue
                    rel = source.relative_to(source_root).as_posix()
                    if rel.endswith(".bbmodel"):  # excluded by processResources
                        continue
                    require(not source.is_symlink(), f"LR namespace source is a symlink: {rel}")
                    require(rel not in sources, f"duplicate LR namespace source: {rel}")
                    sources[rel] = source
        packaged = {path for path in files if path.startswith(prefixes)}
        unexpected = packaged - sources.keys()
        require(not unexpected, "unexpected LR namespace jar entries: " + ", ".join(sorted(unexpected)[:3]))
        for path in sorted(packaged):
            require(read_entry(archive, path) == sources[path].read_bytes(), f"LR namespace bytes differ: {path}")
        print(f"LR namespace: {len(packaged)} packaged files match allowed source roots")
    except (AssetError, OSError, ValueError, KeyError, TypeError) as exc:
        raise AuditError(f"cannot verify LR assets: {exc}") from exc


def properties(root: Path) -> dict[str, str]:
    result = {}
    for line in (root / "gradle.properties").read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            result[key.strip()] = value.strip()
    return result


def manifest_fields(data: bytes) -> dict[str, str]:
    # Manifest continuation lines begin with one space.
    text = data.decode("utf-8").replace("\r\n", "\n").replace("\n ", "")
    fields = {}
    for line in text.split("\n"):
        if ": " in line:
            key, value = line.split(": ", 1)
            fields[key.lower()] = value
    return fields


def audit(jar: Path, root: Path = ROOT) -> str:
    props = properties(root)
    resources = root / "src/main/resources"
    with zipfile.ZipFile(jar) as archive:
        names = [item.filename for item in archive.infolist() if not item.is_dir()]
        files = set(names)
        require(len(files) == len(names), "duplicate non-directory entries in outer jar")
        retired = files & RETIRED_LR_RESOURCE_PATHS
        require(not retired, "retired built-in LR sample resources in jar: " + ", ".join(sorted(retired)))

        metadata = tomllib.loads(read_entry(archive, "META-INF/neoforge.mods.toml").decode("utf-8"))
        mods = metadata.get("mods", [])
        require(len(mods) == 1 and mods[0].get("modId") == props["mod_id"], "wrong mod id or mod count")
        require(mods[0].get("version") == props["mod_version"], "wrong packaged mod version")
        require(metadata.get("license") == props["mod_license"], "wrong packaged license metadata")
        dependencies = metadata.get("dependencies", {}).get(props["mod_id"], [])
        for mod_id, version in (("minecraft", props["minecraft_version_range"]),
                                ("neoforge", props["neo_version_range"])):
            require(any(dep.get("modId") == mod_id and dep.get("type") == "required"
                        and dep.get("versionRange") == version for dep in dependencies),
                    f"missing required {mod_id} version range {version}")
        for optional_mod in ("controllable", "framework"):
            require(not any(dep.get("modId") == optional_mod and dep.get("type") == "required" for dep in dependencies),
                    f"{optional_mod} must remain optional")
        require(any(dep.get("modId") == "controllable" and dep.get("type") == "optional"
                    and dep.get("versionRange") == "[0.26.2,)" and dep.get("side") == "CLIENT"
                    and dep.get("ordering") == "AFTER" for dep in dependencies),
                "missing optional client Controllable version/ordering gate")
        print(f"mod metadata: {props['mod_id']} {props['mod_version']}; Minecraft and NeoForge ranges verified")

        mixin_sources = {path.name: path for path in resources.glob("*mixins*.json")}
        mixins = [entry.get("config") for entry in metadata.get("mixins", [])]
        require(mixin_sources and len(mixins) == len(set(mixins)) and set(mixins) == set(mixin_sources),
                "packaged mixin declarations do not match source configurations")
        mixin_classes = 0
        for name, path in sorted(mixin_sources.items()):
            data = read_entry(archive, name)
            require(data == path.read_bytes(), f"mixin config differs from source: {name}")
            config = json.loads(data)
            prefix = config["package"].replace(".", "/") + "/"
            for section in ("mixins", "client", "server"):
                for mixin in config.get(section, []):
                    class_path = prefix + mixin.replace(".", "/") + ".class"
                    require(class_path in files, f"missing compiled mixin: {class_path}")
                    mixin_classes += 1
            plugin = config.get("plugin")
            if plugin:
                plugin_path = plugin.replace(".", "/") + ".class"
                require(plugin_path in files, f"missing mixin plugin: {plugin_path}")
        for path in ("META-INF/accesstransformer.cfg", "assets/minecraft/atlases/gui.json", LOOT_MODIFIER_RESOURCE, *THERMAL_SHADERS):
            require(read_entry(archive, path) == (resources / path).read_bytes(), f"missing or changed resource: {path}")
        require(json.loads(read_entry(archive, LOOT_MODIFIER_RESOURCE)).get("type") == "tacz:gun_pack_injection",
                "wrong gun pack loot modifier type")
        for path in LOOT_MODIFIER_CLASSES:
            require(path in files, f"missing loot modifier class: {path}")
        for path in THERMAL_CLASSES:
            require(path in files, f"missing thermal material class: {path}")
        for path in CONTROLLABLE_CLASSES:
            require(path in files, f"missing optional Controllable bridge class: {path}")
        require(not any(name.startswith("com/mrcrayfish/controllable/") for name in files),
                "Controllable classes must not be embedded in TaCZ")
        require("com/tacz/guns/GunMod.class" in files, "missing mod entry class")
        require("com/tacz/guns/client/particle/bedrock/molang/runtime/MolangCompiler.class" in files,
                "missing Molang compiler")
        require(not any(name.startswith(GENERATED) and name.endswith(".class") for name in files),
                "generated Molang package contains static classes and would be protected by FML")
        print(f"mixin configs: {len(mixins)}; compiled mixin entries: {mixin_classes}; "
              "AT, atlas, loot modifier, thermal shaders/classes, optional controller bridge and reserved package verified")

        source_dir = resources / GUNPACK
        source_files = {GUNPACK + path.relative_to(source_dir).as_posix(): path
                        for path in source_dir.rglob("*") if path.is_file()}
        bundled_files = {name for name in files if name.startswith(GUNPACK)}
        require(source_files, "default gunpack source tree is empty or missing")
        missing, extra = set(source_files) - bundled_files, bundled_files - set(source_files)
        require(not missing and not extra,
                f"gunpack file set differs: missing={sorted(missing)[:3]}, extra={sorted(extra)[:3]}")
        for name, path in sorted(source_files.items()):
            require(read_entry(archive, name) == path.read_bytes(), f"gunpack bytes differ: {name}")
        print(f"default gunpack: {len(source_files)} files match checkout byte-for-byte")

        audit_lr_assets(archive, files, root)
        for name in LICENSES:
            path = f"META-INF/licenses/{name}"
            require(read_entry(archive, path) == (resources / path).read_bytes(), f"license differs: {path}")
        require(read_entry(archive, "META-INF/licenses/TaCZ-GPL-3.0.txt") == (root / "LICENSE").read_bytes(),
                "packaged GPL text differs from project LICENSE")
        print(f"license texts/notices: {len(LICENSES) + 1} match checkout (legal review still required)")

        jij = json.loads(read_entry(archive, "META-INF/jarjar/metadata.json"))
        entries = jij.get("jars", [])
        require(isinstance(entries, list) and len(entries) == 3, "expected exactly three Jar-in-Jar entries")
        indexed = {}
        for entry in entries:
            identifier = entry["identifier"]
            key = (identifier["group"], identifier["artifact"])
            path = entry["path"]
            require(key not in indexed, f"duplicate Jar-in-Jar identifier: {key}")
            require(path.startswith("META-INF/jarjar/") and path.endswith(".jar") and path in files,
                    f"missing or invalid Jar-in-Jar path: {path}")
            indexed[key] = entry
            print(f"  Jar-in-Jar: {key[0]}:{key[1]} {entry['version']} -> {path}")
        nested_paths = {entry["path"] for entry in entries}
        require(len(nested_paths) == len(entries), "Jar-in-Jar entries share a path")
        require({name for name in files if name.startswith("META-INF/jarjar/") and name.endswith(".jar")} == nested_paths,
                "unreferenced or missing nested jar")

        mae = indexed.get(("com.maydaymemory", "mae"))
        require(mae is not None, "missing MAE Jar-in-Jar metadata")
        require(mae["version"].get("artifactVersion") == "1.1.4"
                and mae["version"].get("range") in ("[1.1.4]", "[1.1.4,1.1.4]"),
                "MAE metadata is not pinned to 1.1.4")
        require(not mae.get("isObfuscated", False), "unexpected obfuscated MAE artifact")
        with zipfile.ZipFile(io.BytesIO(read_entry(archive, mae["path"]))) as nested:
            for name in ("Pose", "DummyPose", "IEvaluationContext"):
                require(f"com/maydaymemory/mae/basic/{name}.class" in nested.namelist(), f"missing MAE class: {name}")
        require(not any(name.startswith("com/maydaymemory/mae/") and name.endswith(".class") for name in files),
                "unexpected duplicate MAE class in outer jar")

        for module_name, (original, sentinel) in LOCAL_LIBS.items():
            entry = indexed.get(("", module_name))
            require(entry is not None, f"missing local Jar-in-Jar metadata: {module_name}")
            data = read_entry(archive, entry["path"])
            digest = hashlib.md5(data, usedforsecurity=False).hexdigest()  # MDG's local artifact identifier, not integrity security.
            require(entry["version"].get("artifactVersion") == digest,
                    f"local Jar-in-Jar metadata digest differs: {module_name}")
            require(entry["version"].get("range") in (f"[{digest}]", f"[{digest},{digest}]"),
                    f"local Jar-in-Jar metadata range differs: {module_name}")
            with zipfile.ZipFile(io.BytesIO(data)) as nested, zipfile.ZipFile(root / original) as source:
                manifest = manifest_fields(read_entry(nested, "META-INF/MANIFEST.MF"))
                require(manifest.get("automatic-module-name") == module_name
                        and manifest.get("fmlmodtype") == "LIBRARY", f"wrong local module manifest: {module_name}")
                require(read_entry(nested, sentinel) == read_entry(source, sentinel),
                        f"local embedded class differs: {sentinel}")
        print("Jar-in-Jar metadata, 3 MAE classes and local module manifests/sentinels verified; runtime ABI not tested")

    digest = hashlib.sha256()
    with jar.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    jar_digest = digest.hexdigest()
    print(f"jar SHA-256: {jar_digest}  {jar.name}")
    print("Archive audit passed; this is not a Minecraft launch, GPU, compatibility or license-compliance test.")
    return jar_digest


def main() -> int:
    if len(sys.argv) != 2:
        print(f"usage: {sys.argv[0]} JAR_OR_BUILD_LIBS_DIRECTORY", file=sys.stderr)
        return 2
    path = Path(sys.argv[1])
    jars = sorted(p for p in path.glob("*.jar") if not p.name.endswith("-sources.jar")) if path.is_dir() else [path]
    if len(jars) != 1:
        print(f"ERROR: expected exactly one binary jar; found {len(jars)}", file=sys.stderr)
        return 1
    try:
        digest = audit(jars[0])
    except (AuditError, OSError, ValueError, KeyError, zipfile.BadZipFile) as exc:
        print(f"ERROR: jar audit failed: {exc}", file=sys.stderr)
        return 1
    if os.environ.get("GITHUB_ACTIONS") == "true":
        # A digest-only notice is safe to surface in the check even when the
        # log store is inaccessible; it does not assert runtime correctness.
        print(f"::notice title=Audited jar SHA-256::{digest}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
