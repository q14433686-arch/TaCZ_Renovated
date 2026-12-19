#!/usr/bin/env python3
"""Static LR shield asset/render routing checks, not a GPU or reload integration test."""
from __future__ import annotations

import json
from pathlib import Path
import unittest

from port_lrtactical_assets import has_isolated_assets

ROOT = Path(__file__).resolve().parent.parent
MAIN = ROOT / "src/main/resources"
ASSETS = ROOT / "src/lrtactical_assets/resources"
RENDERER = ROOT / "src/main/java/me/xjqsh/lrtactical/client/renderer/item/FlashShieldItemRenderer.java"


def missing_display_assets(display: dict, roots: tuple[Path, ...]) -> list[str]:
    missing = []
    for key, directory, suffix in (("model", "geo_models", ".json"),
                                   ("animation", "animations", ".animation.json"),
                                   ("state_machine", "scripts", ".lua"),
                                   ("texture", "textures", ".png"),
                                   ("slot_texture", "textures", ".png")):
        value = display.get(key)
        if key == "slot_texture" and value is None:
            continue
        if not isinstance(value, str) or ":" not in value:
            missing.append(key)
            continue
        namespace, path = value.split(":", 1)
        rel = Path("assets") / namespace / directory / (path + suffix)
        if not any((root / rel).is_file() for root in roots):
            missing.append(key)
    return missing


def shield_material_routing(renderer: str) -> bool:
    """Deliberately limited source shape check; pixel behavior still requires a renderer."""
    return ("return RenderTypes.itemTranslucent(getTextureLocation(stack));" in renderer
            and renderer.count("model.submit(poseStack, ctx, collector, getRenderType(stack), light,") == 2
            and "RenderTypes.entityCutout(display.getTexture())" not in renderer)


class ShieldDisplayStaticTest(unittest.TestCase):
    def test_installed_display_references_exist_across_both_roots(self):
        display_path = ASSETS / "assets/lrtactical/display/shield/flash_shield.json"
        if not has_isolated_assets(ASSETS):  # An empty directory is also a full withdrawal.
            self.skipTest("separate ARR set withdrawn")
        display = json.loads(display_path.read_text(encoding="utf-8"))
        self.assertEqual([], missing_display_assets(display, (MAIN, ASSETS)))
        display["model"] = "lrtactical:shield/missing"
        self.assertEqual(["model"], missing_display_assets(display, (MAIN, ASSETS)))

    def test_render_paths_use_translucent_material_and_detect_regression(self):
        renderer = RENDERER.read_text(encoding="utf-8")
        self.assertTrue(shield_material_routing(renderer))
        mutated = renderer.replace("model.submit(poseStack, ctx, collector, getRenderType(stack), light, overlay);",
                                   "model.submit(poseStack, ctx, collector, RenderTypes.entityCutout(display.getTexture()), light, overlay);")
        self.assertFalse(shield_material_routing(mutated))

    def test_model_has_dynamic_and_absent_display_fallbacks(self):
        model = json.loads((MAIN / "assets/lrtactical/items/flash_shield.json").read_text(encoding="utf-8"))["model"]
        self.assertEqual("lrtactical:has_custom_display", model["property"])
        self.assertEqual("lrtactical:dynamic_item", model["on_true"]["type"])
        self.assertEqual("minecraft:model", model["on_false"]["type"])
        namespace, path = model["on_false"]["model"].split(":", 1)
        self.assertTrue((MAIN / "assets" / namespace / "models" / (path + ".json")).is_file())


if __name__ == "__main__":
    unittest.main(verbosity=2)
