package com.tacz.guns.init;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Exercises the real registry and attribute codec in the Gradle test runtime. */
class BulletResistanceAliasTest {
    private static final Identifier CANONICAL = Identifier.fromNamespaceAndPath("tacz", "bullet_resistance");
    private static final Identifier SISTER = Identifier.fromNamespaceAndPath("tacz", "tacz.bullet_resistance");

    @Test
    void bothNamesResolveToTheExistingCanonicalHolder() {
        assertEquals(CANONICAL, ModAttributes.BULLET_RESISTANCE.getId());
        var registry = BuiltInRegistries.ATTRIBUTE;
        var canonical = registry.get(CANONICAL).orElseThrow();
        var alias = registry.get(SISTER).orElseThrow();
        assertSame(canonical, alias);
        assertSame(ModAttributes.BULLET_RESISTANCE.value(), alias.value());
    }

    @Test
    void sisterSavedAttributeDecodesAndWritesBackTheCanonicalId() {
        var saved = JsonParser.parseString("{\"id\":\"tacz:tacz.bullet_resistance\",\"base\":0.625}");
        var packed = AttributeInstance.Packed.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertSame(ModAttributes.BULLET_RESISTANCE.value(), packed.attribute().value());
        assertEquals(0.625, packed.baseValue());
        var encoded = AttributeInstance.Packed.CODEC.encodeStart(JsonOps.INSTANCE, packed).getOrThrow();
        assertEquals(CANONICAL.toString(), encoded.getAsJsonObject().get("id").getAsString());
    }
}
