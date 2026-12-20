#!/usr/bin/env python3
"""Static contracts for bundled LR workbench resources; not a game/codec test."""
from __future__ import annotations

import json
from pathlib import Path
import re
import unittest

from lr_retired_samples import RETIRED_LR_IDS, RETIRED_LR_RESOURCE_PATHS, RETIRED_LR_SAMPLES
from port_lrtactical_assets import has_isolated_assets

ROOT = Path(__file__).resolve().parent.parent
MAIN = ROOT / "src/main/resources"
ASSETS = ROOT / "src/lrtactical_assets/resources"
GENERATED = ROOT / "src/generated/resources"
TABLE = MAIN / "data/lrtactical/data/blocks/smith_table.json"


def missing_recipe_groups(table: dict, recipes: list[dict]) -> set[str]:
    tabs = {entry["id"] for entry in table["tabs"]}
    return {recipe["result"]["group"] for recipe in recipes
            if recipe.get("type") == "tacz:gun_smith_table_crafting"
            and recipe.get("result", {}).get("group") not in tabs}


def retired_result_ids(value: object) -> set[str]:
    """Find retired IDs in old NBT or new component-shaped recipe results."""
    if isinstance(value, str):
        # Old recipe NBT may be either a JSON object or an SNBT string. Do not
        # confuse another namespace or a longer identifier with a retired ID.
        return {item_id for item_id in RETIRED_LR_IDS
                if re.search(r"(?<![a-z0-9_.-])" + re.escape(item_id) + r"(?![a-z0-9/._-])", value)}
    if isinstance(value, dict):
        return set().union(*(retired_result_ids(child) for child in value.values()))
    if isinstance(value, list):
        return set().union(*(retired_result_ids(child) for child in value))
    return set()


class LrWorkbenchResourcesTest(unittest.TestCase):
    def test_every_bundled_lr_workbench_recipe_has_a_matching_tab(self):
        table = json.loads(TABLE.read_text(encoding="utf-8"))
        paths = sorted((MAIN / "data/lrtactical/recipe").rglob("*.json"))
        paths += sorted((ASSETS / "data/lrtactical/recipe").rglob("*.json"))
        recipes = [json.loads(path.read_text(encoding="utf-8")) for path in paths]
        workbench_recipes = [r for r in recipes if r.get("type") == "tacz:gun_smith_table_crafting"]
        if has_isolated_assets(ASSETS):
            # Official LR recipes are optional and can be withdrawn; retired samples
            # are not a minimum viable set and must never be shipped as a fallback.
            self.assertGreaterEqual(len(workbench_recipes), 18)
        self.assertEqual(set(), missing_recipe_groups(table, workbench_recipes))

    def test_retired_samples_are_not_shipped_or_in_creative_fallbacks(self):
        creative = (ROOT / "src/main/java/me/xjqsh/lrtactical/init/ModCreativeTabs.java").read_text(encoding="utf-8")
        translations = {
            lang: json.loads((MAIN / "assets/lrtactical/lang" / (lang + ".json")).read_text(encoding="utf-8"))
            for lang in ("en_us", "zh_cn")
        }
        for resource_root in (MAIN, ASSETS, GENERATED):
            for rel in RETIRED_LR_RESOURCE_PATHS:
                with self.subTest(resource_root=resource_root, path=rel):
                    self.assertFalse((resource_root / rel).exists(), f"retired sample is bundled: {rel}")
        for names in RETIRED_LR_SAMPLES.values():
            for name in names:
                with self.subTest(name=name):
                    self.assertNotIn(f'"{name}"', creative)
                    for lang, values in translations.items():
                        self.assertNotIn("item.lrtactical." + name, values, lang)

    def test_no_bundled_recipe_outputs_retired_ids_even_if_renamed(self):
        for root in (MAIN, ASSETS, GENERATED):
            for directory in ("recipe", "recipes"):
                for path in (root / "data/lrtactical" / directory).rglob("*.json"):
                    with self.subTest(path=path):
                        recipe = json.loads(path.read_text(encoding="utf-8"))
                        self.assertEqual(set(), retired_result_ids(recipe.get("result")), path)

    def test_retired_result_detection_covers_nbt_components_and_other_namespaces(self):
        old = {"item": {"nbt": {"ThrowableId": "lrtactical:test_grenade"}}}
        new = {"item": {"components": {"minecraft:custom_data": {"MeleeWeaponId": "lrtactical:test_knife"}}}}
        snbt = {"item": {"nbt": '{ThrowableId:"lrtactical:test_grenade"}'}}
        other = {"item": {"nbt": {"ThrowableId": "another_pack:test_grenade"}}}
        longer = {"item": {"nbt": {"ThrowableId": "lrtactical:test_grenade_mk2"}}}
        self.assertEqual({"lrtactical:test_grenade"}, retired_result_ids(old))
        self.assertEqual({"lrtactical:test_knife"}, retired_result_ids(new))
        self.assertEqual({"lrtactical:test_grenade"}, retired_result_ids(snbt))
        self.assertEqual(set(), retired_result_ids(other))
        self.assertEqual(set(), retired_result_ids(longer))

    def test_official_item_indexes_and_fallbacks_remain_intact(self):
        official = {
            "throwable": ("m67", "c4", "flash_grenade", "molotov", "rgn", "smoke_grenade"),
            "consumable": ("blood_pack", "ai2", "amoxycillin", "carfak", "cms", "condensed_milk",
                           "goldenstar", "ibuprofen", "surv12", "vaseline"),
            "melee": ("karambit", "baseball_bat", "dagger"),
        }
        creative = (ROOT / "src/main/java/me/xjqsh/lrtactical/init/ModCreativeTabs.java").read_text(encoding="utf-8")
        for category, names in official.items():
            for name in names:
                with self.subTest(category=category, name=name):
                    self.assertIn(f'"{name}"', creative)
                    if has_isolated_assets(ASSETS):
                        self.assertTrue((ASSETS / "data/lrtactical/index" / category / (name + ".json")).is_file())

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
