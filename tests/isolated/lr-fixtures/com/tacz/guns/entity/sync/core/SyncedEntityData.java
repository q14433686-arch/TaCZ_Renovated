package com.tacz.guns.entity.sync.core;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;

/** Records client applications only; it does not model registries or persistence. */
public final class SyncedEntityData {
    public record Update(Entity entity, Object key, Object value) { }
    private static final SyncedEntityData INSTANCE = new SyncedEntityData();
    public final List<Update> updates = new ArrayList<>();
    public static SyncedEntityData instance() { return INSTANCE; }
    public void set(Entity entity, Object key, Object value) { updates.add(new Update(entity, key, value)); }
}
