package com.tacz.guns.init;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Compiles ModAttributes against a minimal registry substitute, not the NeoForge event bus. */
class AttributeRegistryContractTest {
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("tacz", path); }

    @Test void canonicalAttributeAndItsGameplayBoundsRemainUnchanged() {
        assertEquals(id("bullet_resistance"), ModAttributes.BULLET_RESISTANCE.getId());
        var value = (RangedAttribute) ModAttributes.ATTRIBUTES.lookup(id("bullet_resistance"));
        assertSame(ModAttributes.BULLET_RESISTANCE.value(), value);
        assertEquals("attribute.name.tacz.bullet_resistance", value.description);
        assertEquals(0.0, value.defaultValue);
        assertEquals(0.0, value.min);
        assertEquals(1.0, value.max);
        assertTrue(value.syncable);
    }

    @Test void sisterAttributeIdResolvesToTheSameAttribute() {
        assertSame(ModAttributes.BULLET_RESISTANCE.value(),
                ModAttributes.ATTRIBUTES.lookup(id("tacz.bullet_resistance")));
        assertNull(ModAttributes.ATTRIBUTES.lookup(id("unknown")));
    }
}
