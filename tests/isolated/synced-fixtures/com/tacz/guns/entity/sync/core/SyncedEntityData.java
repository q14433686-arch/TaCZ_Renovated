package com.tacz.guns.entity.sync.core;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
/** Minimal explicit key registry; no real mod lifecycle, packet IDs, or tick dispatch. */
public final class SyncedEntityData {
    private static final SyncedEntityData INSTANCE = new SyncedEntityData();
    private final Map<Identifier, SyncedClassKey<?>> classes = new HashMap<>();
    private final Map<String, SyncedDataKey<?, ?>> keys = new HashMap<>();
    public static SyncedEntityData instance() { return INSTANCE; }
    public void clear() { classes.clear(); keys.clear(); }
    public void register(SyncedDataKey<?, ?> key) {
        classes.put(key.classKey().id(), key.classKey());
        keys.put(key.classKey().id() + "/" + key.id(), key);
    }
    public SyncedClassKey<?> getClassKey(Identifier id) { return classes.get(id); }
    public SyncedDataKey<?, ?> getKey(SyncedClassKey<?> key, Identifier id) { return keys.get(key.id() + "/" + id); }
    public SyncedDataKey<?, ?> getKey(int id) { return null; }
    public int getInternalId(SyncedDataKey<?, ?> key) { return 0; }
    public boolean hasSyncedDataKey(Class<? extends Entity> type) {
        return classes.values().stream().anyMatch(key -> key.entityClass().isAssignableFrom(type));
    }
    public DataHolder getDataHolder(Entity entity) { return DataHolderCapabilityProvider.get(entity).getDataHolder().orElseThrow(); }
    public <E extends Entity, T> void set(E entity, SyncedDataKey<?, ?> key, T value) { getDataHolder(entity).set(entity, key, value); }
    public <E extends Entity, T> T get(E entity, SyncedDataKey<E, T> key) { return getDataHolder(entity).get(key); }
}
