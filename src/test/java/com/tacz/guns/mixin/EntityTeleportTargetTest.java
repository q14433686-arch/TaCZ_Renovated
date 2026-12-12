package com.tacz.guns.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the target ABI in the Gradle test runtime, not mixin application or teleport behavior. */
class EntityTeleportTargetTest {
    @Test
    void crossDimensionHookTargetHasTheExpectedDescriptor() throws NoSuchMethodException {
        var method = Entity.class.getDeclaredMethod("teleportCrossDimension",
                ServerLevel.class, ServerLevel.class, TeleportTransition.class);
        assertEquals(Entity.class, method.getReturnType());
        assertTrue(Modifier.isPrivate(method.getModifiers()));
        assertFalse(Modifier.isStatic(method.getModifiers()));
    }
}
