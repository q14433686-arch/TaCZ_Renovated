package com.tacz.guns.entity.sync.core;

import com.google.common.collect.MapMaker;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.Optional;

public class DataHolderCapabilityProvider {
    // Entity.equals/hashCode use the network ID. Client/server copies and respawn
    // replacements can therefore compare equal while requiring independent state.
    // Guava weakKeys() compares by identity and does not keep an entity alive by its key.
    // A custom stored value that itself references the entity can still retain it.
    private static final Map<Entity, DataHolderCapabilityProvider> INSTANCES =
            new MapMaker().weakKeys().makeMap();

    private final DataHolder holder = new DataHolder();

    public static DataHolderCapabilityProvider get(Entity entity) {
        synchronized (INSTANCES) {
            return INSTANCES.computeIfAbsent(entity, e -> new DataHolderCapabilityProvider());
        }
    }

    public static Optional<DataHolderCapabilityProvider> maybeGet(Entity entity) {
        synchronized (INSTANCES) {
            return Optional.ofNullable(INSTANCES.get(entity));
        }
    }

    public static void remove(Entity entity) {
        synchronized (INSTANCES) {
            INSTANCES.remove(entity);
        }
    }

    public void invalidate() {
    }

    public Optional<DataHolder> getDataHolder() {
        return Optional.of(this.holder);
    }
}
