#!/usr/bin/env python3
"""Static wiring checks only; not a Java codec round-trip or game test."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/com/tacz/guns'


class RecipeSyncChecks(unittest.TestCase):
    def test_registry_decoder_defers_to_existing_legacy_path(self):
        serializer = (JAVA / 'crafting/GunSmithTableSerializer.java').read_text()
        ingredient = (JAVA / 'crafting/GunSmithTableIngredient.java').read_text()
        self.assertIn('ExtraCodecs.JSON.fieldOf("item")', serializer)
        self.assertNotIn('Ingredient.CODEC.fieldOf("item")', serializer)
        self.assertIn('GunSmithTableIngredient::new', serializer)
        self.assertIn('RecipeCompat.normalizeLegacyIngredient(raw)', ingredient)
        self.assertIn('rawIngredient.deepCopy()', ingredient)

    def test_encoding_keeps_native_network_path_and_raw_fallback(self):
        source = (JAVA / 'crafting/GunSmithTableSerializer.java').read_text()
        self.assertIn('Ingredient.CODEC.encodeStart(ops, resolved)', source)
        self.assertLess(source.index('ingredient.getRawIngredient()'), source.index('Ingredient resolved = ingredient.getIngredient()'))
        self.assertIn('return raw != null ? raw : com.google.gson.JsonNull.INSTANCE', source)
        self.assertIn('recipe.init();', source)
        self.assertIn('Ingredient.CONTENTS_STREAM_CODEC.encode', source)

    def test_workbench_consumers_check_whole_recipe_before_constructing(self):
        # Static wiring guard: execution and server/network behavior are covered by
        # the separate Java harness, not by this string check.
        for relative, expected in (
            ('client/gui/GunSmithTableScreen.java', 2),
            ('inventory/GunSmithTableMenu.java', 1),
            ('api/TimelessAPI.java', 2),
            ('compat/jei/GunModPlugin.java', 1),
            ('compat/rei/REIClientPlugin.java', 1),
        ):
            source = (JAVA / relative).read_text()
            with self.subTest(path=relative):
                self.assertEqual(expected, source.count('new GunSmithTableRecipe('))
                self.assertEqual(expected, source.count('TableRecipe.validationError('))
                self.assertLess(source.index('TableRecipe.validationError('),
                                source.index('new GunSmithTableRecipe('))

    def test_chunk_sync_is_optional_connection_scoped_and_before_native_recipe_barrier(self):
        registrar = (JAVA / 'network/NetworkHandler.java').read_text()
        legacy = (JAVA / 'network/message/ServerMessageSyncGunPack.java').read_text()
        sender = (JAVA / 'network/message/GunPackSyncSnapshot.java').read_text()
        server = (JAVA / 'resource/CommonAssetsManager.java').read_text()
        client = (JAVA / 'client/network/ClientPacketHandlers.java').read_text()
        session = (JAVA / 'client/network/ClientPacketSession.java').read_text()
        logout = (JAVA / 'client/event/CommonNetworkCacheEvent.java').read_text()
        self.assertIn('registrar.optional().playToClient(ServerMessageSyncGunPackPart.TYPE', registrar)
        self.assertIn('"server_sync_gun_pack"', legacy)
        self.assertIn('ByteBufCodecs.fromCodec(DataType.CODEC)', legacy)
        self.assertIn('player.connection.hasChannel(ServerMessageSyncGunPackPart.TYPE)', sender)
        self.assertIn('ServerMessageSyncGunPack.STREAM_CODEC.encode(buffer, message)', sender)
        self.assertLess(server.index('GunPackSyncSnapshot.prepare('), server.index('snapshot.send(player)'))
        self.assertLess(server.index('snapshot.send(player)'), server.index('event.sendRecipes('))
        # A play-listener identity is stricter than the old connection check: a
        # socket can be reused for another play session after reconfiguration.
        for name in ('ServerMessageSyncGunPack', 'ServerMessageSyncGunPackPart', 'ServerMessageSyncBaseTimestamp'):
            payload = (JAVA / f'network/message/{name}.java').read_text()
            with self.subTest(payload=name):
                capture = 'ICommonPacketListener listener = context.listener()'
                self.assertIn(capture, payload)
                self.assertLess(payload.index(capture), payload.index('context.enqueueWork('))
                self.assertIn('ICommonPacketListener.class}, message, listener)', payload)
        self.assertIn('ClientPacketSession.accepts(client.getConnection(), listener,', client)
        self.assertIn('currentPlayListener == payloadListener', session)
        self.assertIn('connected && !worldEnding', session)
        self.assertIn('connection != null && connection.isConnected()', client)
        self.assertIn('ClientGunTimeLifecycle.isWorldEnding(client)', client)
        self.assertIn('gunPackListener != listener', client)
        self.assertLess(client.index('GUN_PACK_RECEIVER.accept('), client.index('GunPackSyncCodec.decode(complete)'))
        self.assertIn('ClientPacketHandlers.clearPendingGunPackSync()', logout)
        self.assertIn('listener.disconnect(', client)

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
