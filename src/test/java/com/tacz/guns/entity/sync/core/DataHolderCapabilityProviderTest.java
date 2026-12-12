package com.tacz.guns.entity.sync.core;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Real Entity equality and Guava map without a world. NeoForge's ephemeral server has no levels,
 * so these entities are allocated without constructors and must only be used for ID/map checks.
 */
@ExtendWith(EphemeralTestServerProvider.class)
class DataHolderCapabilityProviderTest {
    private static <T> T allocateWithoutWorld(Class<T> type) throws ReflectiveOperationException {
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        var field = unsafeClass.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(unsafeClass.getMethod("allocateInstance", Class.class).invoke(field.get(null), type));
    }

    @Test void equalNetworkIdsStillHaveSeparateProviders(MinecraftServer server) throws ReflectiveOperationException {
        assertNotNull(server.reloadableRegistries()); // initialize the game before resolving the entity class
        var original = allocateWithoutWorld(ArmorStand.class);
        var replacement = allocateWithoutWorld(ArmorStand.class);
        original.setId(918273);
        replacement.setId(original.getId());
        assertEquals(original, replacement);
        try {
            var first = DataHolderCapabilityProvider.get(original);
            var second = DataHolderCapabilityProvider.get(replacement);
            assertNotSame(first, second);
            assertNotSame(first.getDataHolder().orElseThrow(), second.getDataHolder().orElseThrow());
            DataHolderCapabilityProvider.remove(original);
            assertTrue(DataHolderCapabilityProvider.maybeGet(original).isEmpty());
            assertSame(second, DataHolderCapabilityProvider.maybeGet(replacement).orElseThrow());
        } finally {
            DataHolderCapabilityProvider.remove(original);
            DataHolderCapabilityProvider.remove(replacement);
        }
    }
}
