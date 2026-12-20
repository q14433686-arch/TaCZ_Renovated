#!/usr/bin/env python3
"""Mutation tests for the release jar content auditor, using only synthetic jars."""
import contextlib
import copy
import csv
import hashlib
import io
import json
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest import mock
import warnings
import zipfile

import verify_release_jar as auditor


def make_zip(entries):
    data = io.BytesIO()
    with zipfile.ZipFile(data, "w", zipfile.ZIP_DEFLATED) as archive:
        for name, value in entries.items():
            archive.writestr(name, value)
    return data.getvalue()


class ReleaseJarAuditTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.resources = self.root / "src/main/resources"
        self.jar = self.root / "candidate.jar"
        self.entries = {}
        self.metadata = {"jars": []}
        self.write("gradle.properties", """mod_id=tacz
mod_version=1.2.0+neoforge.26.3.R1
mod_license=GPL-3.0-only
minecraft_version_range=[26.3]
neo_version_range=[26.3.0.51-beta,)
""")
        self.write("LICENSE", b"project GPL license")
        self.entries["META-INF/licenses/TaCZ-GPL-3.0.txt"] = b"project GPL license"
        for name in auditor.LICENSES:
            path = "META-INF/licenses/" + name
            self.resource(path, ("notice " + name).encode())
        self.resource("META-INF/accesstransformer.cfg", b"public example\n")
        self.resource("assets/minecraft/atlases/gui.json", b'{"sources": []}')
        for shader in auditor.THERMAL_SHADERS:
            self.resource(shader, ("synthetic shader " + shader).encode())
        for class_name in auditor.THERMAL_CLASSES:
            self.entries[class_name] = b"thermal material class"
        for class_name in auditor.CONTROLLABLE_CLASSES:
            self.entries[class_name] = b"optional controller bridge class"
        for class_name in auditor.LOOT_MODIFIER_CLASSES:
            self.entries[class_name] = b"loot modifier class"
        self.resource(auditor.LOOT_MODIFIER_RESOURCE, b'{"type":"tacz:gun_pack_injection"}')
        self.resource(auditor.GUNPACK + "README.txt", b"gunpack")
        self.resource(auditor.GUNPACK + "a/file.json", b"{}")
        self.lr_ship = "assets/lrtactical/textures/example.png"
        self.lr_override = "assets/lrtactical/models/item/example.json"
        self.lr_merge = "assets/lrtactical/sounds.json"
        ship, override, placeholder = b"art", b"original model", b"placeholder"
        merge = json.dumps({"imported": "original sound", "own": "local sound"}).encode()
        self.write("src/lrtactical_assets/resources/" + self.lr_ship, ship)
        self.write("src/lrtactical_placeholders/resources/" + self.lr_override, placeholder)
        self.entries[self.lr_ship] = ship
        self.resource(self.lr_override, override)
        self.resource(self.lr_merge, merge)
        # Project-owned LR resource, not part of the revocable upstream ledger.
        self.lr_local = "assets/lrtactical/textures/local.png"
        self.resource(self.lr_local, b"local texture")
        self.write("src/lrtactical_placeholders/restore.json", json.dumps({
            "schema": 1,
            "backup_sha256": {self.lr_override: hashlib.sha256(placeholder).hexdigest()},
            "merged_keys": {self.lr_merge: {"imported": "original sound"}},
        }))
        rows = []
        for path, status, content, note in (
                (self.lr_ship, "ship", ship, ""),
                (self.lr_override, "override-main", override, ""),
                (self.lr_merge, "merge-main", merge, "keys=imported")):
            rows.append({"path": path, "status": status, "source": "src/main/resources/" + path,
                         "source_blob": "synthetic", "sha256": hashlib.sha256(content).hexdigest(),
                         "adaptation": "verbatim", "upstream_committers": "", "note": note})
        ledger = io.StringIO(newline="")
        writer = csv.DictWriter(ledger, fieldnames=list(rows[0]), delimiter="\t", lineterminator="\n")
        writer.writeheader()
        writer.writerows(rows)
        self.write("LRTACTICAL_ASSETS.tsv", ledger.getvalue())
        self.write("LICENSES/LRTactical-Assets.NOTICE.md", b"synthetic ARR notice")
        self.entries["META-INF/licenses/LRTACTICAL_ASSETS.tsv"] = ledger.getvalue().encode()
        self.entries["META-INF/licenses/LRTactical-Assets.NOTICE.md"] = b"synthetic ARR notice"
        self.resource("tacz.mixins.json", json.dumps({
            "package": "example.mixin", "mixins": ["Example"], "plugin": "example.Plugin"
        }).encode())
        self.entries.update({
            "example/mixin/Example.class": b"mixin class",
            "example/Plugin.class": b"plugin class",
            "com/tacz/guns/GunMod.class": b"entry",
            "com/tacz/guns/client/particle/bedrock/molang/runtime/MolangCompiler.class": b"compiler",
            "META-INF/neoforge.mods.toml": b'''license="GPL-3.0-only"
[[mods]]
modId="tacz"
version="1.2.0+neoforge.26.3.R1"
[[mixins]]
config="tacz.mixins.json"
[[dependencies.tacz]]
modId="minecraft"
type="required"
versionRange="[26.3]"
[[dependencies.tacz]]
modId="neoforge"
type="required"
versionRange="[26.3.0.51-beta,)"
[[dependencies.tacz]]
modId="controllable"
type="optional"
versionRange="[0.26.2,)"
ordering="AFTER"
side="CLIENT"
''',
        })
        mae = make_zip({f"com/maydaymemory/mae/basic/{name}.class": b"class"
                        for name in ("Pose", "DummyPose", "IEvaluationContext")})
        self.metadata["jars"].append({
            "identifier": {"group": "com.maydaymemory", "artifact": "mae"},
            "version": {"range": "[1.1.4]", "artifactVersion": "1.1.4"},
            "path": "META-INF/jarjar/mae-1.1.4.jar", "isObfuscated": False,
        })
        self.entries["META-INF/jarjar/mae-1.1.4.jar"] = mae
        for module, (original, sentinel) in auditor.LOCAL_LIBS.items():
            self.write(original, make_zip({sentinel: b"actual library class"}))
            nested = make_zip({
                "META-INF/MANIFEST.MF": (f"Manifest-Version: 1.0\r\nAutomatic-Module-Name: {module}\r\n"
                                          "FMLModType: LIBRARY\r\n\r\n").encode(),
                sentinel: b"actual library class",
            })
            self.add_local(module, nested)

    def write(self, path, data):
        path = self.root / path
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data.encode() if isinstance(data, str) else data)

    def resource(self, path, data):
        self.write("src/main/resources/" + path, data)
        self.entries[path] = data

    def add_local(self, module, nested):
        digest = hashlib.md5(nested, usedforsecurity=False).hexdigest()
        path = f"META-INF/jarjar/{module}.jar"
        self.entries[path] = nested
        self.metadata["jars"].append({
            "identifier": {"group": "", "artifact": module},
            "version": {"range": f"[{digest}]", "artifactVersion": digest},
            "path": path, "isObfuscated": False,
        })

    def run_audit(self, entries=None, metadata=None):
        entries = copy.copy(self.entries if entries is None else entries)
        entries["META-INF/jarjar/metadata.json"] = json.dumps(self.metadata if metadata is None else metadata).encode()
        self.jar.write_bytes(make_zip(entries))
        with contextlib.redirect_stdout(io.StringIO()):
            return auditor.audit(self.jar, self.root)

    def test_valid_fixture(self):
        digest = self.run_audit()
        self.assertEqual(hashlib.sha256(self.jar.read_bytes()).hexdigest(), digest)

    def test_retired_builtin_lr_indexes_and_recipes_cannot_be_packaged(self):
        self.assertEqual(18, len(auditor.RETIRED_LR_RESOURCE_PATHS))
        for path in sorted(auditor.RETIRED_LR_RESOURCE_PATHS):
            with self.subTest(path=path):
                # Even a resource present in an otherwise allowed source root
                # must not make the old sample acceptable in a release jar.
                self.write("src/generated/resources/" + path, b"{}")
                entries = self.entries.copy()
                entries[path] = b"{}"
                with self.assertRaisesRegex(auditor.AuditError, "retired built-in LR sample"):
                    self.run_audit(entries)
                (self.root / "src/generated/resources" / path).unlink()

    def test_unrelated_namespace_may_use_test_names(self):
        # The audit targets only former bundled IDs, not arbitrary content packs.
        entries = self.entries.copy()
        entries["data/another_pack/index/throwable/test_grenade.json"] = b"{}"
        entries["data/another_pack/recipe/throwable/test_grenade.json"] = b"{}"
        self.run_audit(entries)

    def test_cli_announces_digest_only_after_a_successful_audit(self):
        digest = self.run_audit()
        with mock.patch.dict(os.environ, {"GITHUB_ACTIONS": "true"}), \
                mock.patch.object(sys, "argv", ["verify_release_jar.py", str(self.jar)]), \
                contextlib.redirect_stdout(io.StringIO()) as out:
            with mock.patch.object(auditor, "audit", return_value=digest):
                self.assertEqual(0, auditor.main())
            self.assertIn(f"::notice title=Audited jar SHA-256::{digest}", out.getvalue())
            out.seek(0)
            out.truncate()
            with mock.patch.object(auditor, "audit", side_effect=auditor.AuditError("bad jar")), \
                    contextlib.redirect_stderr(io.StringIO()):
                self.assertEqual(1, auditor.main())
            self.assertNotIn("::notice", out.getvalue())

    def test_lr_assets_notices_and_merged_values_are_packaged_exactly(self):
        for path in (self.lr_ship, self.lr_override, self.lr_merge,
                     "META-INF/licenses/LRTactical-Assets.NOTICE.md", "META-INF/licenses/LRTACTICAL_ASSETS.tsv"):
            for mode in ("missing", "changed"):
                with self.subTest(path=path, mode=mode):
                    entries = self.entries.copy()
                    if mode == "missing":
                        del entries[path]
                    else:
                        entries[path] = b"modified"
                    with self.assertRaises(auditor.AuditError):
                        self.run_audit(entries)

    def test_lr_unrecorded_or_drifted_source_is_rejected(self):
        self.write("src/lrtactical_assets/resources/assets/lrtactical/textures/unrecorded.png", b"extra")
        with self.assertRaisesRegex(auditor.AuditError, "unrecorded isolated"):
            self.run_audit()
        (self.root / "src/lrtactical_assets/resources/assets/lrtactical/textures/unrecorded.png").unlink()
        self.write("src/lrtactical_assets/resources/" + self.lr_ship, b"changed")
        with self.assertRaisesRegex(auditor.AuditError, "missing or changed ship"):
            self.run_audit()

    def test_lr_jar_rejects_unrecorded_namespace_entries_and_changed_local_resources(self):
        for path in ("assets/lrtactical/sounds/unrecorded.ogg", "data/lrtactical/unknown.json"):
            with self.subTest(path=path):
                entries = self.entries.copy()
                entries[path] = b"unrecorded jar content"
                with self.assertRaisesRegex(auditor.AuditError, "unexpected LR namespace"):
                    self.run_audit(entries)
        entries = self.entries.copy()
        entries[self.lr_local] = b"unexpected replacement"
        with self.assertRaisesRegex(auditor.AuditError, "LR namespace bytes differ"):
            self.run_audit(entries)

    def test_withdrawn_lr_set_passes_only_if_no_asset_or_merged_key_leaks(self):
        # This is an isolated synthetic checkout, never the working tree.
        auditor.Assets(self.root).remove()
        entries = self.entries.copy()
        del entries[self.lr_ship]
        entries[self.lr_override] = (self.resources / self.lr_override).read_bytes()
        entries[self.lr_merge] = (self.resources / self.lr_merge).read_bytes()
        self.run_audit(entries)
        leaked = entries.copy()
        leaked[self.lr_ship] = b"art"
        with self.assertRaisesRegex(auditor.AuditError, "withdrawn LR assets"):
            self.run_audit(leaked)
        leaked = entries.copy()
        leaked["assets/lrtactical/sounds/unrecorded.ogg"] = b"unrecorded"
        with self.assertRaisesRegex(auditor.AuditError, "unexpected LR namespace"):
            self.run_audit(leaked)
        self.write("src/main/resources/" + self.lr_merge, json.dumps({"imported": "original sound"}))
        entries[self.lr_merge] = (self.resources / self.lr_merge).read_bytes()
        with self.assertRaisesRegex(auditor.AuditError, "withdrawn keys remain"):
            self.run_audit(entries)

    def test_missing_or_mismatched_loot_modifier_fails(self):
        for path in (auditor.LOOT_MODIFIER_RESOURCE, *auditor.LOOT_MODIFIER_CLASSES):
            with self.subTest(path=path):
                entries = self.entries.copy()
                del entries[path]
                with self.assertRaises(auditor.AuditError):
                    self.run_audit(entries)
        entries = self.entries.copy()
        entries[auditor.LOOT_MODIFIER_RESOURCE] = b'{"type":"other:modifier"}'
        with self.assertRaises(auditor.AuditError):
            self.run_audit(entries)
        self.write("src/main/resources/" + auditor.LOOT_MODIFIER_RESOURCE, entries[auditor.LOOT_MODIFIER_RESOURCE])
        with self.assertRaisesRegex(auditor.AuditError, "wrong gun pack loot modifier type"):
            self.run_audit(entries)

    def test_missing_changed_or_extra_gunpack_file_fails(self):
        for action in ("missing", "changed", "extra"):
            with self.subTest(action=action):
                entries = self.entries.copy()
                path = auditor.GUNPACK + "README.txt"
                if action == "missing":
                    del entries[path]
                elif action == "changed":
                    entries[path] = b"modified"
                else:
                    entries[auditor.GUNPACK + "unexpected"] = b"extra"
                with self.assertRaisesRegex(auditor.AuditError, "gunpack"):
                    self.run_audit(entries)

    def test_empty_source_gunpack_fails(self):
        for file in (self.resources / auditor.GUNPACK).rglob("*"):
            if file.is_file():
                file.unlink()
        with self.assertRaisesRegex(auditor.AuditError, "empty or missing"):
            self.run_audit()

    def test_generated_class_package_cannot_be_protected(self):
        entries = self.entries.copy()
        entries[auditor.GENERATED + "Static.class"] = b"class"
        with self.assertRaisesRegex(auditor.AuditError, "generated Molang package"):
            self.run_audit(entries)

    def test_thermal_shaders_and_material_classes_must_be_packaged_unchanged(self):
        for path in auditor.THERMAL_SHADERS:
            for action in ("missing", "changed"):
                with self.subTest(path=path, action=action):
                    entries = self.entries.copy()
                    if action == "missing":
                        del entries[path]
                    else:
                        entries[path] = b"altered shader"
                    with self.assertRaisesRegex(auditor.AuditError, "missing archive entry|changed resource"):
                        self.run_audit(entries)
        for path in auditor.THERMAL_CLASSES:
            with self.subTest(path=path):
                entries = self.entries.copy()
                del entries[path]
                with self.assertRaisesRegex(auditor.AuditError, "missing thermal material class"):
                    self.run_audit(entries)

    def test_controller_bridge_is_present_but_mod_stays_external_and_optional(self):
        for path in auditor.CONTROLLABLE_CLASSES:
            with self.subTest(path=path):
                entries = self.entries.copy()
                del entries[path]
                with self.assertRaisesRegex(auditor.AuditError, "missing optional Controllable bridge"):
                    self.run_audit(entries)
        entries = self.entries.copy()
        entries["com/mrcrayfish/controllable/Controllable.class"] = b"bundled third-party class"
        with self.assertRaisesRegex(auditor.AuditError, "must not be embedded"):
            self.run_audit(entries)
        entries = self.entries.copy()
        entries["META-INF/neoforge.mods.toml"] = entries["META-INF/neoforge.mods.toml"].replace(
            b'versionRange="[0.26.2,)"', b'versionRange="*"')
        with self.assertRaisesRegex(auditor.AuditError, "optional client Controllable"):
            self.run_audit(entries)
        for mod_id in ("controllable", "framework"):
            with self.subTest(required=mod_id):
                entries = self.entries.copy()
                entries["META-INF/neoforge.mods.toml"] += (
                    f'\n[[dependencies.tacz]]\nmodId="{mod_id}"\ntype="required"\nversionRange="*"\n'
                ).encode()
                with self.assertRaisesRegex(auditor.AuditError, "must remain optional"):
                    self.run_audit(entries)

    def test_mixin_class_and_plugin_must_be_packaged(self):
        for missing in ("example/mixin/Example.class", "example/Plugin.class"):
            with self.subTest(missing=missing):
                entries = self.entries.copy()
                del entries[missing]
                with self.assertRaisesRegex(auditor.AuditError, "missing mixin|missing compiled mixin"):
                    self.run_audit(entries)

    def test_project_license_is_required_and_matches(self):
        entries = self.entries.copy()
        entries["META-INF/licenses/TaCZ-GPL-3.0.txt"] = b"wrong"
        with self.assertRaisesRegex(auditor.AuditError, "GPL text"):
            self.run_audit(entries)

    def test_wrong_mod_version_fails(self):
        entries = self.entries.copy()
        entries["META-INF/neoforge.mods.toml"] = entries["META-INF/neoforge.mods.toml"].replace(b"1.2.0+", b"1.2.1+")
        with self.assertRaisesRegex(auditor.AuditError, "mod version"):
            self.run_audit(entries)

    def test_mae_metadata_and_classes_are_required(self):
        metadata = copy.deepcopy(self.metadata)
        metadata["jars"][0]["version"]["artifactVersion"] = "1.1.3"
        with self.assertRaisesRegex(auditor.AuditError, "MAE metadata"):
            self.run_audit(metadata=metadata)
        entries = self.entries.copy()
        entries["META-INF/jarjar/mae-1.1.4.jar"] = make_zip({"com/maydaymemory/mae/basic/Pose.class": b"class"})
        with self.assertRaisesRegex(auditor.AuditError, "missing MAE class"):
            self.run_audit(entries)

    def test_local_library_digest_and_manifest_are_checked(self):
        metadata = copy.deepcopy(self.metadata)
        metadata["jars"][1]["version"]["artifactVersion"] = "bad"
        with self.assertRaisesRegex(auditor.AuditError, "metadata digest"):
            self.run_audit(metadata=metadata)
        entries = self.entries.copy()
        local = self.metadata["jars"][1]
        data = make_zip({"META-INF/MANIFEST.MF": b"Manifest-Version: 1.0\r\n\r\n"})
        entries[local["path"]] = data
        digest = hashlib.md5(data, usedforsecurity=False).hexdigest()
        metadata["jars"][1]["version"] = {"range": f"[{digest}]", "artifactVersion": digest}
        with self.assertRaisesRegex(auditor.AuditError, "module manifest"):
            self.run_audit(entries, metadata)

    def test_unreferenced_nested_jar_fails(self):
        entries = self.entries.copy()
        entries["META-INF/jarjar/unlisted.jar"] = b"extra"
        with self.assertRaisesRegex(auditor.AuditError, "unreferenced"):
            self.run_audit(entries)

    def test_duplicate_entries_fail(self):
        entries = self.entries.copy()
        entries["META-INF/jarjar/metadata.json"] = json.dumps(self.metadata).encode()
        self.jar.write_bytes(make_zip(entries))
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", UserWarning)
            with zipfile.ZipFile(self.jar, "a") as archive:
                archive.writestr("META-INF/neoforge.mods.toml", b"duplicate")
        with contextlib.redirect_stdout(io.StringIO()), self.assertRaisesRegex(auditor.AuditError, "duplicate"):
            auditor.audit(self.jar, self.root)


if __name__ == "__main__":
    unittest.main(verbosity=2)
