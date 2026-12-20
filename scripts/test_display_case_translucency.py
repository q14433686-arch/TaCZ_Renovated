#!/usr/bin/env python3
"""Static checks of display-case model data, not a Minecraft/Iris rendering test."""
from __future__ import annotations

import copy
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
MODEL_DIR = ROOT / "src/main/resources/assets/tacz/models/block"
GLASS = {
    "center", "corner_left_down", "corner_left_up", "corner_right_down", "corner_right_up", "door",
    "edge_down", "edge_left", "edge_right", "edge_up", "single", "single_center_horizontal",
    "single_center_vertical", "single_down", "single_left", "single_right", "single_up",
}


def glass_material_is_translucent(model: dict) -> bool:
    return model.get("textures", {}).get("1") == {
        "force_translucent": True,
        "sprite": "tacz:block/display_case_all",
    }


class DisplayCaseTranslucencyTest(unittest.TestCase):
    def test_all_glass_models_select_the_translucent_material(self):
        files = {p.stem.removeprefix("display_case_glass_"): p
                 for p in MODEL_DIR.glob("display_case_glass_*.json")}
        self.assertEqual(GLASS, set(files), "review the manifest if a glass model is added or removed")
        for name, path in files.items():
            with self.subTest(model=name):
                self.assertTrue(glass_material_is_translucent(json.loads(path.read_text(encoding="utf-8"))))

    def test_old_string_material_is_a_negative_control(self):
        self.assertFalse(glass_material_is_translucent({"textures": {"1": "tacz:block/display_case_all"}}))

    def test_missing_flag_or_wrong_sprite_is_rejected(self):
        good = {"textures": {"1": {"force_translucent": True, "sprite": "tacz:block/display_case_all"}}}
        self.assertTrue(glass_material_is_translucent(good))
        missing = copy.deepcopy(good)
        del missing["textures"]["1"]["force_translucent"]
        self.assertFalse(glass_material_is_translucent(missing))
        for key, value in (("force_translucent", False), ("sprite", "tacz:block/other")):
            bad = copy.deepcopy(good)
            bad["textures"]["1"][key] = value
            with self.subTest(key=key):
                self.assertFalse(glass_material_is_translucent(bad))


if __name__ == "__main__":
    unittest.main(verbosity=2)
