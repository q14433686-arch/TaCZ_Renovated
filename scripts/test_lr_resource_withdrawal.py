#!/usr/bin/env python3
"""Exercise the real LR withdrawal on a temporary copy; never mutate the checkout.

These checks inspect resource files and Java source; they do not run Minecraft,
load item models, or render the HUD.
"""
from __future__ import annotations

import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import unittest

import port_lrtactical_assets as port

ROOT = Path(__file__).resolve().parents[1]
OVERLAY = ROOT / "src/main/java/me/xjqsh/lrtactical/client/overlay/UsingProgressOverlay.java"


def overlay_has_guarded_texture_and_fallback(source: str) -> bool:
    """Recognize the intended guard/branches, not the behavior of the actual GUI."""
    branch = re.search(
        r"if\s*\(\s*minecraft\.getResourceManager\(\)\.getResource\(ARROW_TEXTURE\)"
        r"\.isPresent\(\)\s*\)\s*\{([^{}]*)\}\s*else\s*\{([^{}]*)\}",
        source, re.S,
    )
    return bool(branch and "graphics.blit(" in branch.group(1)
                and "ARROW_TEXTURE" in branch.group(1)
                and branch.group(2).count("graphics.fill(") == 4)


class LrWithdrawalTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory(prefix="tacz-lr-real-withdrawal-")
        cls.addClassCleanup(cls.tmp.cleanup)
        cls.root = Path(cls.tmp.name) / "copy"
        for rel in ("src/lrtactical_assets", "src/lrtactical_placeholders",
                    "src/main/resources/assets/lrtactical", "src/main/resources/data/lrtactical"):
            source = ROOT / rel
            if rel == "src/lrtactical_assets" and not source.exists():
                continue  # A Git checkout may not retain empty optional directories.
            dest = cls.root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copytree(source, dest)
        for rel in ("LRTACTICAL_ASSETS.tsv", "scripts/verify_lr_assets.py",
                    "src/main/java/me/xjqsh/lrtactical/init/ModEffects.java"):
            dest = cls.root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / rel, dest)
        cls.main = cls.root / "src/main/resources"
        cls.assets = port.Assets(cls.root)
        cls.installed = port.has_isolated_assets(cls.assets.iso)
        problems = cls.assets.verify() if cls.installed else cls.assets.verify_withdrawn()
        if problems:
            raise AssertionError("temporary LR copy is incomplete or changed: " + "; ".join(problems[:3]))
        # A local translation added after import must survive removing the recorded keys.
        lang = cls.main / "assets/lrtactical/lang/en_us.json"
        values = json.loads(lang.read_text(encoding="utf-8"))
        values["test.local.preserve"] = "local translation"
        lang.write_bytes(port.encode_json(values))
        if cls.installed:
            cls.assets.remove()
        if problems := cls.assets.verify_withdrawn():
            raise AssertionError("temporary withdrawal differs: " + "; ".join(problems[:3]))

    def test_recorded_files_removed_and_placeholders_restored(self):
        self.assertFalse(port.has_isolated_assets(self.assets.iso))
        for path, expected in self.assets.metadata["backup_sha256"].items():
            with self.subTest(path=path):
                self.assertEqual(expected, port.sha256((self.main / path).read_bytes()))
                self.assertEqual((self.assets.backups / path).read_bytes(), (self.main / path).read_bytes())
        for path, keys in self.assets.metadata["merged_keys"].items():
            data = json.loads((self.main / path).read_text(encoding="utf-8"))
            self.assertFalse(set(keys) & set(data), path)
        english = json.loads((self.main / "assets/lrtactical/lang/en_us.json").read_text(encoding="utf-8"))
        self.assertEqual("local translation", english["test.local.preserve"])
        sounds = json.loads((self.main / "assets/lrtactical/sounds.json").read_text(encoding="utf-8"))
        self.assertNotIn("player.ring", sounds)
        self.assertIn("entity.stun_grenade.ringing", sounds)

    def test_effect_icons_and_smoke_placeholder_remain_available(self):
        for name in ("blinded", "deafened", "flammable"):
            with self.subTest(effect=name):
                path = self.main / f"assets/lrtactical/textures/mob_effect/{name}.png"
                self.assertTrue(path.is_file(), f"missing post-withdrawal effect icon: {name}")
                self.assertTrue(path.read_bytes().startswith(b"\x89PNG\r\n\x1a\n"))
        smoke = json.loads((self.main / "assets/lrtactical/particles/smoke_cloud.json").read_text(encoding="utf-8"))
        self.assertTrue(smoke["textures"])
        self.assertTrue(all(texture.startswith("minecraft:") for texture in smoke["textures"]))
        result = subprocess.run([sys.executable, str(self.root / "scripts/verify_lr_assets.py"), "--strict"],
                                capture_output=True, text=True, check=False)
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_workbench_carrier_icons_have_project_owned_fallback_models(self):
        table = json.loads((self.main / "data/lrtactical/data/blocks/smith_table.json").read_text(encoding="utf-8"))
        self.assertEqual("lrtactical:default", table["filter"])
        self.assertTrue((self.main / "data/lrtactical/recipe_filters/default.json").is_file())
        for tab in table["tabs"]:
            carrier = tab["icon"]["id"].split(":", 1)[1]
            item = json.loads((self.main / f"assets/lrtactical/items/{carrier}.json").read_text(encoding="utf-8"))
            model = item["model"]
            self.assertEqual("lrtactical:has_custom_display", model["property"])
            self.assertEqual("minecraft:model", model["on_false"]["type"])
            namespace, name = model["on_false"]["model"].split(":", 1)
            fallback = json.loads((self.main / f"assets/{namespace}/models/{name}.json").read_text(encoding="utf-8"))
            self.assertTrue(fallback["textures"]["layer0"].startswith("minecraft:"), carrier)

    def test_low_throw_indicator_guards_the_withdrawn_texture(self):
        self.assertFalse((self.main / "assets/lrtactical/textures/gui/arrow.png").exists())
        source = OVERLAY.read_text(encoding="utf-8")
        self.assertTrue(overlay_has_guarded_texture_and_fallback(source))
        mutant = source.replace("minecraft.getResourceManager().getResource(ARROW_TEXTURE).isPresent()", "false")
        self.assertNotEqual(source, mutant)
        self.assertFalse(overlay_has_guarded_texture_and_fallback(mutant))

    def test_empty_optional_root_is_not_mistaken_for_a_partial_install(self):
        with tempfile.TemporaryDirectory(prefix="tacz-lr-presence-") as directory:
            root = Path(directory) / "resources"
            self.assertFalse(port.has_isolated_assets(root))
            (root / "assets/lrtactical").mkdir(parents=True)
            self.assertFalse(port.has_isolated_assets(root))
            (root / "assets/lrtactical/local.json").write_text("{}", encoding="utf-8")
            self.assertTrue(port.has_isolated_assets(root))

    def test_generated_placeholder_is_reproducible_and_preview_is_read_only(self):
        generator = ROOT / "scripts/gen_effect_icons.py"
        with tempfile.TemporaryDirectory(prefix="tacz-lr-icon-") as directory:
            dest = Path(directory) / "output"
            for name in ("blinded", "flammable"):
                subprocess.run([sys.executable, str(generator), "--output-dir", str(dest), "--print", name],
                               capture_output=True, text=True, check=True)
                self.assertFalse(dest.exists(), "ASCII preview must not write either icon")
            subprocess.run([sys.executable, str(generator), "--output-dir", str(dest)],
                           capture_output=True, text=True, check=True)
            generated = (dest / "flammable.png").read_bytes()
            path = "assets/lrtactical/textures/mob_effect/flammable.png"
            backup = self.assets.backups / path
            self.assertEqual(backup.read_bytes(), generated)
            original_hash = self.assets.by_path[path]["sha256"]
            self.assertNotEqual(original_hash, port.sha256(generated))
            current = (ROOT / "src/main/resources" / path).read_bytes()
            self.assertEqual(original_hash if self.installed else port.sha256(generated), port.sha256(current))


if __name__ == "__main__":
    unittest.main(verbosity=2)
