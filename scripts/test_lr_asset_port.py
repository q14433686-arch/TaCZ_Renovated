#!/usr/bin/env python3
"""Exercise LR provenance, safe removal and reimport without changing the checkout."""
from __future__ import annotations

import csv
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("lr_asset_port", ROOT / "scripts/port_lrtactical_assets.py")
port = importlib.util.module_from_spec(spec)
assert spec.loader is not None
spec.loader.exec_module(port)


class AssetPortTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory(prefix="tacz-lr-assets-test-")
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name) / "repo"
        self.original = Path(self.tmp.name) / "original"
        self.main = self.root / "src/main/resources"
        self.iso = self.root / "src/lrtactical_assets/resources"
        self.backup = self.root / "src/lrtactical_placeholders/resources"
        self.ship = "assets/lrtactical/textures/example.png"
        self.override = "assets/lrtactical/models/item/example.json"
        self.merge = "assets/lrtactical/sounds.json"
        self.sources = {
            self.ship: b"original image bytes",
            self.override: b"original model bytes",
            self.merge: port.encode_json({"imported": {"sounds": ["lrtactical:example"]}}),
        }
        self.placeholder = b"previous placeholder"
        self.imported = {"imported": {"sounds": ["lrtactical:example"]}}
        self._write(self.main / self.override, self.placeholder)
        self._write(self.backup / self.override, self.placeholder)
        self._write(self.main / self.merge, port.encode_json({"own": {"sounds": ["minecraft:own"]}}))
        for path, data in self.sources.items():
            self._write(self.original / "src/main/resources" / path, data)
        restore = {
            "schema": 1,
            "backup_sha256": {self.override: port.sha256(self.placeholder)},
            "merged_keys": {self.merge: self.imported},
        }
        self._write(self.root / "src/lrtactical_placeholders/restore.json", port.encode_json(restore))
        columns = ["path", "status", "source", "source_blob", "sha256", "adaptation", "upstream_committers", "note"]
        rows = []
        for path, status in [(self.ship, "ship"), (self.override, "override-main"), (self.merge, "merge-main")]:
            rows.append({"path": path, "status": status, "source": "src/main/resources/" + path,
                         "source_blob": port.git_blob(self.sources[path]), "sha256": port.sha256(self.sources[path]),
                         "adaptation": "verbatim" if status != "merge-main" else "added missing keys only",
                         "upstream_committers": "", "note": "keys=imported" if status == "merge-main" else ""})
        with (self.root / "LRTACTICAL_ASSETS.tsv").open("w", encoding="utf-8", newline="") as f:
            writer = csv.DictWriter(f, fieldnames=columns, delimiter="\t", lineterminator="\n")
            writer.writeheader()
            writer.writerows(rows)
        self.assets = port.Assets(self.root)

    @staticmethod
    def _write(path, data):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)

    def install(self):
        self.assets.write(self.original)
        self.assertEqual([], self.assets.verify())

    def probe_in_subprocess(self, action):
        # FIFO regressions used to block indefinitely, so isolate them with a timeout.
        program = r'''
import importlib.util
from pathlib import Path
import sys
spec = importlib.util.spec_from_file_location("port", sys.argv[1])
port = importlib.util.module_from_spec(spec)
spec.loader.exec_module(port)
try:
    assets = port.Assets(Path(sys.argv[2]))
    action = sys.argv[4]
    if action == "construct":
        print("UNEXPECTED: constructed")
    elif action == "verify":
        print("\n".join(assets.verify()))
    elif action == "verify-withdrawn":
        print("\n".join(assets.verify_withdrawn()))
    elif action == "remove":
        assets.remove()
        print("UNEXPECTED: removed")
    elif action == "write":
        assets.write(Path(sys.argv[3]))
        print("UNEXPECTED: imported")
except port.AssetError as error:
    print(error)
'''
        try:
            return subprocess.run([sys.executable, "-c", program, str(ROOT / "scripts/port_lrtactical_assets.py"),
                                   str(self.root), str(self.original), action],
                                  text=True, capture_output=True, timeout=3, check=True).stdout
        except subprocess.TimeoutExpired:
            self.fail(f"{action} blocked while inspecting a FIFO instead of refusing it")

    def test_write_verify_remove_and_reimport_preserves_unrelated_keys(self):
        self.install()
        obj = json.loads((self.main / self.merge).read_bytes())
        obj["new-local-key"] = {"sounds": ["minecraft:bell"]}
        (self.main / self.merge).write_bytes(port.encode_json(obj))
        self.assets.remove()
        self.assertFalse(self.iso.exists())
        self.assertEqual(self.placeholder, (self.main / self.override).read_bytes())
        obj = json.loads((self.main / self.merge).read_bytes())
        self.assertEqual({"own", "new-local-key"}, set(obj))
        self.install()
        self.assertIn("new-local-key", json.loads((self.main / self.merge).read_bytes()))

    def test_changed_asset_refuses_entire_remove(self):
        self.install()
        (self.iso / self.ship).write_bytes(b"local edit")
        with self.assertRaises(port.AssetError):
            self.assets.remove()
        self.assertEqual(b"local edit", (self.iso / self.ship).read_bytes())
        self.assertEqual(self.sources[self.override], (self.main / self.override).read_bytes())

    def test_unrecorded_asset_refuses_remove_and_import(self):
        self.install()
        self._write(self.iso / "assets/lrtactical/textures/local.png", b"do not delete")
        with self.assertRaises(port.AssetError):
            self.assets.remove()
        with self.assertRaises(port.AssetError):
            self.assets.write(self.original)
        self.assertEqual(b"do not delete", (self.iso / "assets/lrtactical/textures/local.png").read_bytes())

    def test_changed_merge_value_or_backup_refuses_remove(self):
        self.install()
        obj = json.loads((self.main / self.merge).read_bytes())
        obj["imported"] = {"sounds": ["minecraft:local"]}
        (self.main / self.merge).write_bytes(port.encode_json(obj))
        with self.assertRaises(port.AssetError):
            self.assets.remove()
        obj["imported"] = self.imported["imported"]
        (self.main / self.merge).write_bytes(port.encode_json(obj))
        (self.backup / self.override).write_bytes(b"bad backup")
        with self.assertRaises(port.AssetError):
            self.assets.remove()
        self.assertTrue((self.iso / self.ship).exists())

    def test_pinned_source_mismatch_fails_before_any_write(self):
        (self.original / "src/main/resources" / self.override).write_bytes(b"changed source")
        with self.assertRaises(port.AssetError):
            self.assets.write(self.original)
        self.assertFalse(self.iso.exists())
        self.assertEqual(self.placeholder, (self.main / self.override).read_bytes())

    def test_duplicate_main_path_is_detected(self):
        self.install()
        self._write(self.main / self.ship, b"collision")
        self.assertTrue(any("duplicate jar path" in p for p in self.assets.verify()))
        with self.assertRaises(port.AssetError):
            self.assets.remove()

    def test_unsafe_paths_are_rejected(self):
        for path in ("../outside", "/absolute", "assets/../../outside", "assets\\outside"):
            with self.subTest(path=path), self.assertRaises(port.AssetError):
                port.safe_relative(path)

    def test_withdrawn_verification_requires_all_recorded_parts_removed(self):
        self.install()
        self.assertTrue(self.assets.verify_withdrawn(), "an installed set is not withdrawn")
        self.assets.remove()
        self.assertEqual([], self.assets.verify_withdrawn())

        self._write(self.main / self.ship, b"leftover ship in main")
        self.assertTrue(any("withdrawn ship path" in p for p in self.assets.verify_withdrawn()))
        (self.main / self.ship).unlink()
        self._write(self.iso / "assets/lrtactical/textures/unrecorded.png", b"leftover")
        self.assertTrue(any("isolated LR file remains" in p for p in self.assets.verify_withdrawn()))
        (self.iso / "assets/lrtactical/textures/unrecorded.png").unlink()
        self.assertEqual([], self.assets.verify_withdrawn(), "empty optional directories are allowed")

        self._write(self.main / self.override, b"wrong placeholder")
        self.assertTrue(any("withdrawn placeholder" in p for p in self.assets.verify_withdrawn()))
        self._write(self.main / self.override, self.placeholder)
        self._write(self.main / self.merge, port.encode_json({"imported": self.imported["imported"]}))
        self.assertTrue(any("withdrawn keys remain" in p for p in self.assets.verify_withdrawn()))
        self._write(self.main / self.merge, b"[]")
        self.assertTrue(any("cannot inspect merged JSON" in p for p in self.assets.verify_withdrawn()))
        self._write(self.main / self.merge, port.encode_json({"own": "local"}))
        self._write(self.backup / self.override, b"changed backup")
        self.assertTrue(any("changed placeholder backup" in p for p in self.assets.verify_withdrawn()))

    def test_reimport_changes_the_expected_verification_mode(self):
        self.install()
        self.assets.remove()
        self.assertEqual([], self.assets.verify_withdrawn())
        self.assets.write(self.original)
        self.assertEqual([], self.assets.verify())
        self.assertTrue(self.assets.verify_withdrawn())

    def test_symlinked_isolated_root_cannot_delete_or_write_outside_copy(self):
        self.install()
        external = Path(self.tmp.name) / "external-isolated"
        self.iso.rename(external)
        try:
            self.iso.symlink_to(external, target_is_directory=True)
        except (OSError, NotImplementedError) as exc:
            self.skipTest(f"directory symlinks unavailable: {exc}")
        self.assertTrue(port.has_isolated_assets(self.iso))
        self.assertTrue(any("symlink" in p for p in self.assets.verify()))
        self.assertTrue(any("symlink" in p for p in self.assets.verify_withdrawn()))
        with self.assertRaises(port.AssetError):
            self.assets.remove()
        with self.assertRaises(port.AssetError):
            self.assets.write(self.original)
        self.assertEqual(self.sources[self.ship], (external / self.ship).read_bytes())
        self.assertEqual(self.sources[self.override], (self.main / self.override).read_bytes())

    def test_symlinked_main_parent_refuses_removal_and_import(self):
        self.install()
        parent = (self.main / self.override).parent
        external = Path(self.tmp.name) / "external-main"
        parent.rename(external)
        try:
            parent.symlink_to(external, target_is_directory=True)
        except (OSError, NotImplementedError) as exc:
            self.skipTest(f"directory symlinks unavailable: {exc}")
        self.assertTrue(any("symlink" in p for p in self.assets.verify()))
        with self.assertRaises(port.AssetError):
            self.assets.remove()
        with self.assertRaises(port.AssetError):
            self.assets.write(self.original)
        self.assertEqual(self.sources[self.override], (external / Path(self.override).name).read_bytes())
        self.assertEqual(self.sources[self.ship], (self.iso / self.ship).read_bytes())

    def test_recorded_merge_fifo_is_refused_without_blocking(self):
        if not hasattr(os, "mkfifo"):
            self.skipTest("FIFOs unavailable")
        self.install()
        fifo = self.main / self.merge
        fifo.unlink()
        try:
            os.mkfifo(fifo)
        except OSError as exc:
            self.skipTest(f"FIFOs unavailable: {exc}")
        for action in ("verify", "verify-withdrawn", "remove", "write"):
            with self.subTest(action=action):
                output = self.probe_in_subprocess(action)
                self.assertIn("not a regular file", output)
                self.assertNotIn("UNEXPECTED", output)
        self.assertTrue((self.iso / self.ship).is_file())
        self.assertEqual(self.sources[self.override], (self.main / self.override).read_bytes())

    def test_symlinked_metadata_is_refused_before_it_is_read(self):
        for rel in ("LRTACTICAL_ASSETS.tsv", "src/lrtactical_placeholders/restore.json"):
            with self.subTest(path=rel):
                link = self.root / rel
                original = link.read_bytes()
                external = Path(self.tmp.name) / (link.name + ".external")
                external.write_bytes(original)
                link.unlink()
                try:
                    try:
                        link.symlink_to(external)
                    except (OSError, NotImplementedError) as exc:
                        self.skipTest(f"symlinks unavailable: {exc}")
                    with self.assertRaisesRegex(port.AssetError, "symlink"):
                        port.Assets(self.root)
                    self.assertEqual(original, external.read_bytes())
                finally:
                    if link.is_symlink():
                        link.unlink()
                    link.write_bytes(original)

    def test_fifo_metadata_is_refused_before_it_is_read(self):
        if not hasattr(os, "mkfifo"):
            self.skipTest("FIFOs unavailable")
        for rel in ("LRTACTICAL_ASSETS.tsv", "src/lrtactical_placeholders/restore.json"):
            with self.subTest(path=rel):
                fifo = self.root / rel
                original = fifo.read_bytes()
                fifo.unlink()
                try:
                    try:
                        os.mkfifo(fifo)
                    except OSError as exc:
                        self.skipTest(f"FIFOs unavailable: {exc}")
                    output = self.probe_in_subprocess("construct")
                    self.assertIn("not a regular file", output)
                    self.assertNotIn("UNEXPECTED", output)
                finally:
                    if fifo.exists():
                        fifo.unlink()
                    fifo.write_bytes(original)

    def test_special_unrecorded_entry_refuses_removal_before_any_changes(self):
        if not hasattr(os, "mkfifo"):
            self.skipTest("FIFOs unavailable")
        self.install()
        fifo = self.iso / "assets/lrtactical/textures/unrecorded-fifo"
        try:
            os.mkfifo(fifo)
        except OSError as exc:
            self.skipTest(f"FIFOs unavailable: {exc}")
        self.assertTrue(any("unrecorded isolated" in p for p in self.assets.verify()))
        with self.assertRaises(port.AssetError):
            self.assets.remove()
        with self.assertRaises(port.AssetError):
            self.assets.write(self.original)
        self.assertTrue((self.iso / self.ship).is_file())
        self.assertEqual(self.sources[self.override], (self.main / self.override).read_bytes())


class RepositoryAssetTest(unittest.TestCase):
    def test_gradle_uses_single_source_configured_copy_specs_for_notices(self):
        # Static regression guard for the exact multi-source/closure form that
        # produced processResources -> processResources in Gradle 9.2.1. A real
        # Gradle build and jar audit are still needed to validate packaging.
        build = (ROOT / "build.gradle").read_text(encoding="utf-8")
        for name in ("LICENSES/LRTactical-Assets.NOTICE.md", "LRTACTICAL_ASSETS.tsv"):
            with self.subTest(name=name):
                self.assertIn(f"from('{name}') {{\n        into 'META-INF/licenses'\n    }}", build)

    def test_ledger_has_explicit_final_notes_without_trailing_whitespace(self):
        ledger = (ROOT / "LRTACTICAL_ASSETS.tsv").read_text(encoding="utf-8")
        self.assertTrue(all(line == line.rstrip(" \t") for line in ledger.splitlines()))
        rows = list(csv.DictReader(ledger.splitlines(), delimiter="\t"))
        self.assertTrue(all(row["note"] for row in rows))

    def test_recorded_checkout_has_no_drift_or_resource_collisions(self):
        assets = port.Assets(ROOT)
        # An empty/absent optional root means complete withdrawal, not permission
        # to ignore original overrides, merged keys, or leftover files in main.
        problems = (assets.verify() if port.has_isolated_assets(assets.iso)
                    else assets.verify_withdrawn())
        self.assertEqual([], problems)
        self.assertEqual(273, sum(row["status"] == "ship" for row in assets.rows))
        self.assertEqual(6, sum(row["status"] == "override-main" for row in assets.rows))
        self.assertIn("src/lrtactical_assets/resources", (ROOT / "build.gradle").read_text())
        self.assertIn("LRTactical-Assets.NOTICE.md", (ROOT / "build.gradle").read_text())


if __name__ == "__main__":
    unittest.main(verbosity=2)
