package com.tacz.guns.entity.sync.core;

import com.tacz.guns.init.CapabilityRegistry;
import net.minecraft.world.entity.Entity;

import java.util.Optional;

/** Compatibility facade over the entity's own NeoForge data attachment. */
public class DataHolderCapabilityProvider {
    private final DataHolder holder;

    /** Retained for callers that construct an unattached provider directly. */
    public DataHolderCapabilityProvider() {
        this(new DataHolder());
    }

    DataHolderCapabilityProvider(DataHolder holder) {
        this.holder = holder;
    }

    public static DataHolderCapabilityProvider get(Entity entity) {
        // Entity attachments are stored per object, not by Entity.equals/network ID.
        return entity.getData(CapabilityRegistry.DATA_HOLDER).provider;
    }

    public static Optional<DataHolderCapabilityProvider> maybeGet(Entity entity) {
        return entity.getExistingData(CapabilityRegistry.DATA_HOLDER).map(holder -> holder.provider);
    }

    public static void remove(Entity entity) {
        entity.removeData(CapabilityRegistry.DATA_HOLDER);
    }

    public void invalidate() {
    }

    public Optional<DataHolder> getDataHolder() {
        return Optional.of(this.holder);
    }
}
