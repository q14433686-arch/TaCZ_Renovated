package com.tacz.guns.advancement;

import com.tacz.guns.GunMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

/** Runs after NeoForge's JUnit bootstrap and checks the actual registered instances. */
class CriteriaRegistrationTest {
    @Test
    void targetHitIsRegisteredWithTheInstanceUsedByHitHandlers() {
        var key = Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "target_hit");
        assertSame(TargetHitTrigger.INSTANCE, BuiltInRegistries.TRIGGER_TYPES.getValue(key));
    }

    @Test
    void gunRefitIsRegisteredWithTheInstanceUsedByRefitHandlers() {
        var key = Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "gun_refit");
        assertSame(GunRefitTrigger.INSTANCE, BuiltInRegistries.TRIGGER_TYPES.getValue(key));
    }
}
