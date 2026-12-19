#!/usr/bin/env python3
"""Static contracts for bundled LR workbench resources; not a game/codec test."""
from __future__ import annotations

import json
from pathlib import Path
import unittest

from port_lrtactical_assets import has_isolated_assets

ROOT = Path(__file__).resolve().parent.parent
MAIN = ROOT / "src/main/resources"
ASSETS = ROOT / "src/lrtactical_assets/resources"
TABLE = MAIN / "data/lrtactical/data/blocks/smith_table.json"


def missing_recipe_groups(table: dict, recipes: list[dict]) -> set[str]:
    tabs = {entry["id"] for entry in table["tabs"]}
    return {recipe["result"]["group"] for recipe in recipes
            if recipe.get("type") == "tacz:gun_smith_table_crafting"
            and recipe.get("result", {}).get("group") not in tabs}


class LrWorkbenchResourcesTest(unittest.TestCase):
    def test_every_bundled_lr_workbench_recipe_has_a_matching_tab(self):
        table = json.loads(TABLE.read_text(encoding="utf-8"))
        paths = sorted((MAIN / "data/lrtactical/recipe").rglob("*.json"))
        paths += sorted((ASSETS / "data/lrtactical/recipe").rglob("*.json"))
        recipes = [json.loads(path.read_text(encoding="utf-8")) for path in paths]
        workbench_recipes = [r for r in recipes if r.get("type") == "tacz:gun_smith_table_crafting"]
        self.assertGreaterEqual(len(workbench_recipes), 9)  # project-owned sample recipes
        self.assertEqual(set(), missing_recipe_groups(table, workbench_recipes))

    def test_flash_shield_tab_matches_recipe_and_registered_item(self):
        table = json.loads(TABLE.read_text(encoding="utf-8"))
        tabs = {entry["id"]: entry for entry in table["tabs"]}
        self.assertEqual(len(table["tabs"]), len(tabs), "duplicate tab ids")
        self.assertEqual("lrtactical:flash_shield", tabs["lrtactical:misc"]["icon"]["id"])
        items = (ROOT / "src/main/java/me/xjqsh/lrtactical/init/ModItems.java").read_text(encoding="utf-8")
        self.assertIn('"flash_shield"', items)
        recipe = ASSETS / "data/lrtactical/recipe/flash_shield.json"
        if recipe.exists():  # The separate ARR set may be withdrawn.
            result = json.loads(recipe.read_text(encoding="utf-8"))["result"]
            self.assertEqual("lrtactical:misc", result["group"])
            self.assertEqual("lrtactical:flash_shield", result["item"]["id"])

    def test_icons_use_sister_items_and_component_ids(self):
        table = json.loads(TABLE.read_text(encoding="utf-8"))
        tabs = {entry["id"]: entry for entry in table["tabs"]}
        expected = {
            "melee": ("MeleeWeaponId", "karambit"),
            "throwable": ("ThrowableId", "flash_grenade"),
            "consumable": ("ConsumableId", "blood_pack"),
        }
        for category, (key, item) in expected.items():
            with self.subTest(category=category):
                icon = tabs["lrtactical:" + category]["icon"]
                self.assertEqual("lrtactical:" + category, icon["id"])
                self.assertEqual("lrtactical:" + item, icon["components"]["minecraft:custom_data"][key])
                self.assertNotIn("nbt", icon)
                # If the optional ARR set is present, the chosen definitions and displays exist.
                if has_isolated_assets(ASSETS):
                    self.assertTrue((ASSETS / "data/lrtactical/index" / category / (item + ".json")).is_file())
                    self.assertTrue((ASSETS / "assets/lrtactical/display" / category / (item + ".json")).is_file())

    def test_filter_is_the_bundled_lrtactical_filter(self):
        table = json.loads(TABLE.read_text(encoding="utf-8"))
        self.assertEqual("lrtactical:default", table["filter"])
        self.assertTrue((MAIN / "data/lrtactical/recipe_filters/default.json").is_file())

    def test_missing_group_is_detected(self):
        table = {"tabs": [{"id": "lrtactical:melee"}]}
        recipe = {"type": "tacz:gun_smith_table_crafting", "result": {"group": "lrtactical:misc"}}
        self.assertEqual({"lrtactical:misc"}, missing_recipe_groups(table, [recipe]))
        table["tabs"].append({"id": "lrtactical:misc"})
        self.assertEqual(set(), missing_recipe_groups(table, [recipe]))

    def test_all_tab_names_have_translations(self):
        table = json.loads(TABLE.read_text(encoding="utf-8"))
        for language in ("en_us", "zh_cn"):
            translations = json.loads((MAIN / "assets/lrtactical/lang" / (language + ".json")).read_text(encoding="utf-8"))
            for tab in table["tabs"]:
                with self.subTest(language=language, tab=tab["id"]):
                    self.assertIn(tab["name"], translations)


if __name__ == "__main__":
    unittest.main(verbosity=2)
