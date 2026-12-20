#!/usr/bin/env python3
"""Static wiring checks only; not a Java codec round-trip or game test.

26.2 adaptation (2026-10-27): the two serializer-wiring tests below are rewritten
for this line's codec. The 1.21.11 line decodes ingredients through
``ExtraCodecs.JSON`` and normalizes lazily in the adapter; this line keeps
``Ingredient.CODEC`` in the registry decoder and resolves through
``GunSmithTableIngredient#resolve``. That difference predates the R3-hotfix4 /
workbench sync and is NOT part of it - see
``docs/records/SISTER_SYNC_262_20261027.md``.
"""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/com/tacz/guns'


class RecipeSyncChecks(unittest.TestCase):
    def test_registry_decoder_uses_this_line_ingredient_codec(self):
        # 延迟读取原始 JSON，让旧的 tag/nbt 材料在适配器里归一化；不能直接把原文喂给 Ingredient.CODEC。
        serializer = (JAVA / 'crafting/GunSmithTableSerializer.java').read_text()
        ingredient = (JAVA / 'crafting/GunSmithTableIngredient.java').read_text()
        self.assertIn('ExtraCodecs.JSON.fieldOf("item")', serializer)
        self.assertNotIn('Ingredient.CODEC.fieldOf("item")', serializer)
        self.assertIn('GunSmithTableIngredient::new', serializer)
        self.assertIn('RecipeCompat.normalizeLegacyIngredient(raw)', ingredient)
        self.assertIn('rawIngredient.deepCopy()', ingredient)
        self.assertIn('public synchronized Ingredient resolve(', ingredient)

    def test_encoding_keeps_native_network_path(self):
        source = (JAVA / 'crafting/GunSmithTableSerializer.java').read_text()
        self.assertIn('Ingredient.CONTENTS_STREAM_CODEC.decode', source)
        self.assertIn('Ingredient.CONTENTS_STREAM_CODEC.encode', source)
        self.assertIn('Ingredient.CODEC.encodeStart(', source)
        self.assertIn('ingredient.getRawItem()', source)
        self.assertIn('GunSmithTableResult::encodeSpec', source)
        self.assertIn('recipe.getResult().getResult()', source)
        self.assertIn('ItemStack.OPTIONAL_STREAM_CODEC.encode', source)

    def test_workbench_consumers_check_whole_recipe_before_constructing(self):
        # Static wiring guard: execution and server/network behavior are covered by
        # the separate Java harness, not by this string check.
        for relative, expected_new, expected_validation in (
            ('client/gui/GunSmithTableScreen.java', 2, 2),
            ('inventory/GunSmithTableMenu.java', 1, 1),
            ('api/TimelessAPI.java', 2, 2),
        ):
            source = (JAVA / relative).read_text()
            with self.subTest(path=relative):
                self.assertEqual(expected_new, source.count('new GunSmithTableRecipe('))
                self.assertEqual(expected_validation, source.count('TableRecipe.validationError('))
                if expected_validation:
                    self.assertLess(source.index('TableRecipe.validationError('),
                                    source.index('new GunSmithTableRecipe('))
        # Recipe viewers share the validated ClientWorkbenchRecipes snapshot rather than constructing recipes.
        central = (JAVA / 'compat/recipeviewer/ClientWorkbenchRecipes.java').read_text()
        self.assertEqual(1, central.count('new GunSmithTableRecipe('))
        self.assertEqual(1, central.count('TableRecipe.validationError('))
        self.assertLess(central.index('TableRecipe.validationError('),
                        central.index('new GunSmithTableRecipe('))
        for relative in ('compat/jei/GunModPlugin.java', 'compat/rei/REIClientPlugin.java'):
            source = (JAVA / relative).read_text()
            with self.subTest(path=relative):
                self.assertIn('ClientWorkbenchRecipes.byTable()', source)
                self.assertNotIn('new GunSmithTableRecipe(', source)

    def test_rejected_server_recipes_are_not_synced_and_old_server_data_is_checked(self):
        server = (JAVA / 'resource/manager/TableRecipeManager.java').read_text()
        client = (JAVA / 'resource/network/CommonNetworkCache.java').read_text()
        self.assertIn('String error = TableRecipe.validationError(recipe)', server)
        self.assertLess(server.index('super.apply(ours,'), server.index('networkCache.forEach('))
        self.assertIn('if (dataMap.containsKey(id))', server)
        self.assertIn('networkCache = Map.copyOf(validNetworkCache)', server)
        self.assertIn('String error = TableRecipe.validationError(recipe)', client)
        self.assertLess(client.index('TableRecipe.validationError(recipe)'),
                        client.index('tableRecipe.put(entry.getKey(), recipe)'))


if __name__ == '__main__':
    unittest.main(verbosity=2)
