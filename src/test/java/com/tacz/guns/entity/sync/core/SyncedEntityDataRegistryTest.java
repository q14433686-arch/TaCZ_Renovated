package com.tacz.guns.entity.sync.core;

import com.tacz.guns.init.CommonRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Real fastutil/registry/NBT APIs on a headless server; no live entities or packets. */
@ExtendWith(EphemeralTestServerProvider.class)
class SyncedEntityDataRegistryTest {
    private static SyncedDataKey<LivingEntity, Integer> key(String classId, String dataId) {
        return SyncedDataKey.builder(new SyncedClassKey<>(LivingEntity.class, Identifier.parse(classId)), Serializers.INTEGER)
                .id(dataId).defaultValueSupplier(() -> 0).saveToFile().build();
    }

    private static void put(DataHolder holder, SyncedDataKey<LivingEntity, Integer> key, int value) {
        var entry = new DataEntry<>(key);
        entry.setValue(value, false);
        holder.dataMap.put(key, entry);
    }

    @Test void multipleClassKeyInstancesResolveWithoutConfusingDataKeyIdentity(MinecraftServer server) throws Exception {
        assertNotNull(server.registryAccess());
        var constructor = SyncedEntityData.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        var registry = constructor.newInstance();
        var a = key("tacz_registry_test:first", "tacz_registry_test:a");
        var b = key("tacz_registry_test:first", "tacz_registry_test:b");
        var c = key("tacz_registry_test:second", "tacz_registry_test:a");
        var alias = key("tacz_registry_test:first", "tacz_registry_test:b");
        var wrongType = new SyncedClassKey<>(Entity.class, a.classKey().id());
        var conflicting = SyncedDataKey.builder(wrongType, Serializers.INTEGER)
                .id("tacz_registry_test:conflict").defaultValueSupplier(() -> 0).build();

        // This ephemeral server has already finished mod loading. Exercise the real registration
        // method in a fresh registry as if setup were in progress, then restore the global flag.
        var loadComplete = CommonRegistry.class.getDeclaredField("LOAD_COMPLETE");
        loadComplete.setAccessible(true);
        synchronized (CommonRegistry.class) {
            boolean wasComplete = loadComplete.getBoolean(null);
            try {
                loadComplete.setBoolean(null, false);
                registry.registerDataKey(a);
                registry.registerDataKey(b);
                registry.registerDataKey(c);
                assertThrows(IllegalArgumentException.class, () -> registry.registerDataKey(alias));
                assertThrows(IllegalArgumentException.class, () -> registry.registerDataKey(conflicting));
            } finally {
                loadComplete.setBoolean(null, wasComplete);
            }
        }

        assertEquals(a.classKey(), c.classKey(), "class-key equality alone does not distinguish IDs");
        assertNotSame(a.classKey(), b.classKey());
        assertSame(a, registry.getKey(registry.getClassKey(a.classKey().id()), a.id()));
        assertSame(b, registry.getKey(registry.getClassKey(b.classKey().id()), b.id()));
        assertSame(c, registry.getKey(registry.getClassKey(c.classKey().id()), c.id()));
        assertNull(registry.getKey(wrongType, a.id()));
        assertEquals(0, registry.getInternalId(a));
        assertEquals(1, registry.getInternalId(b));
        assertThrows(IllegalArgumentException.class, () -> registry.getInternalId(alias));
        assertThrows(IllegalArgumentException.class, () -> registry.set(null, alias, 99));
        assertThrows(IllegalArgumentException.class, () -> registry.get(null, alias));

        assertTrue(registry.updateMappings(Map.of(
                a.classKey().id(), List.of(Pair.of(a.id(), 3), Pair.of(b.id(), 4)),
                c.classKey().id(), List.of(Pair.of(c.id(), 5)))));
        assertSame(a, registry.getKey(3));
        assertSame(b, registry.getKey(4));
        assertSame(c, registry.getKey(5));
        // Failed or ambiguous server mappings must leave the published fastutil map intact.
        assertFalse(registry.updateMappings(Map.of(a.classKey().id(),
                List.of(Pair.of(a.id(), 31), Pair.of(Identifier.parse("tacz_registry_test:missing"), 32)))));
        assertFalse(registry.updateMappings(Map.of(a.classKey().id(),
                List.of(Pair.of(a.id(), 31), Pair.of(b.id(), 31)))));
        assertFalse(registry.updateMappings(Map.of(a.classKey().id(),
                List.of(Pair.of(a.id(), 31), Pair.of(a.id(), 32)))));
        assertFalse(registry.updateMappings(Map.of(a.classKey().id(), List.of(Pair.of(a.id(), -1)))));
        assertSame(a, registry.getKey(3));
        assertSame(b, registry.getKey(4));
        assertSame(c, registry.getKey(5));
        assertNull(registry.getKey(31));

        var holder = new DataHolder();
        put(holder, a, 11);
        put(holder, b, 22);
        put(holder, c, 33);
        var tag = DataHolderPersistence.writeTag(holder);
        var restored = DataHolderPersistence.readTag(tag, LivingEntity.class, (classId, dataId) -> {
            var type = registry.getClassKey(classId);
            return type == null ? null : registry.getKey(type, dataId);
        });
        assertEquals(11, restored.get(a));
        assertEquals(22, restored.get(b));
        assertEquals(33, restored.get(c));
    }
}
