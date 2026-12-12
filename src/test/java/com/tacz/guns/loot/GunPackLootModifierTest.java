package com.tacz.guns.loot;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.tacz.guns.init.ModLoot;
import com.tacz.guns.resource.pojo.data.loot.LootTableInjection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests registry/codec and bundled JSON only; the ephemeral server has no playable world. */
@ExtendWith(EphemeralTestServerProvider.class)
class GunPackLootModifierTest {
    @Test void registeredModifierCanBeDecodedFromPackagedJson(MinecraftServer server) throws Exception {
        assertNotNull(server.registryAccess());
        assertSame(GunPackLootModifier.CODEC, ModLoot.GUN_PACK_INJECTION.get());
        assertEquals(Identifier.parse("tacz:gun_pack_injection"),
                NeoForgeRegistries.GLOBAL_LOOT_MODIFIER_SERIALIZERS.getKey(GunPackLootModifier.CODEC));
        try (var stream = getClass().getResourceAsStream("/data/tacz/loot_modifiers/gun_pack_injection.json")) {
            assertNotNull(stream);
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            var modifier = IGlobalLootModifier.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow();
            assertInstanceOf(GunPackLootModifier.class, modifier);
            assertEquals(IGlobalLootModifier.DEFAULT_PRIORITY, modifier.priority());
        }
    }

    @Test void defaultBonusChestInjectionParsesAgainstRealLootCodec(MinecraftServer server) throws Exception {
        assertNotNull(server.registryAccess());
        String path = "/assets/tacz/custom/tacz_default_gun/data/tacz/tacz_loot_injectors/spawn_bonus_chest_taurus943.json";
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream);
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            var injection = LootTableInjection.fromJson(Identifier.parse("tacz:test_bonus_chest"), json);
            assertEquals(List.of(Identifier.parse("minecraft:chests/spawn_bonus_chest")), injection.lootTables());
        }
    }
}
