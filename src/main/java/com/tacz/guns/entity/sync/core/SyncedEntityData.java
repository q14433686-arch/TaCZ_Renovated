package com.tacz.guns.entity.sync.core;

import com.google.common.collect.ImmutableSet;
import com.tacz.guns.GunMod;
import com.tacz.guns.init.CommonRegistry;
import it.unimi.dsi.fastutil.ints.Int2ReferenceMap;
import it.unimi.dsi.fastutil.ints.Int2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.*;
import net.neoforged.api.distmarker.Dist;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Author: MrCrayfish.
 * Open source at <a href="https://github.com/MrCrayfish/Framework">Github</a> under LGPL License.
 */
public class SyncedEntityData {
    private static final Marker SYNCED_ENTITY_DATA_MARKER = MarkerFactory.getMarker("SYNCED_ENTITY_DATA_TAC_COPY");
    private static SyncedEntityData INSTANCE;

    private final Object2ObjectMap<Identifier, SyncedClassKey<?>> idToClassKey = new Object2ObjectOpenHashMap<>();
    private final Object2ObjectMap<String, SyncedClassKey<?>> classNameToClassKey = new Object2ObjectOpenHashMap<>();
    private final Map<String, Boolean> clientClassNameCapabilityCache = new ConcurrentHashMap<>();
    private final Map<String, Boolean> serverClassNameCapabilityCache = new ConcurrentHashMap<>();

    private final Set<SyncedDataKey<?, ?>> registeredDataKeys = new HashSet<>();
    // The wire/disk identity is (class ID, data ID), not the class-key object's identity
    // or SyncedClassKey.equals(), which deliberately compares only entity class names.
    private final Map<Identifier, Map<Identifier, SyncedDataKey<?, ?>>> classToKeys = new HashMap<>();
    private final Reference2IntMap<SyncedDataKey<?, ?>> internalIds = new Reference2IntOpenHashMap<>();
    // Decoding may read on a network thread while the main thread installs a handshake.
    // Published maps are never mutated; replace the whole snapshot after validation.
    private volatile Int2ReferenceMap<SyncedDataKey<?, ?>> syncedIdToKey = new Int2ReferenceOpenHashMap<>();

    private final AtomicInteger nextIdTracker = new AtomicInteger();
    private final List<Entity> dirtyEntities = new ArrayList<>();
    private boolean dirty = false;

    private SyncedEntityData() {
    }

    public static SyncedEntityData instance() {
        if (INSTANCE == null) {
            INSTANCE = new SyncedEntityData();
        }
        return INSTANCE;
    }

    private <E extends Entity> void registerClassKey(SyncedClassKey<E> classKey) {
        SyncedClassKey<?> existing = this.idToClassKey.get(classKey.id());
        if (existing != null) {
            if (existing.entityClass() != classKey.entityClass()) {
                throw new IllegalArgumentException(String.format("The synced class key %s is already registered for %s, not %s",
                        classKey.id(), existing.entityClass().getName(), classKey.entityClass().getName()));
            }
            return;
        }
        this.idToClassKey.put(classKey.id(), classKey);
        this.classNameToClassKey.putIfAbsent(classKey.entityClass().getName(), classKey);
        // An early lookup may have cached false before this class was registered.
        this.clientClassNameCapabilityCache.clear();
        this.serverClassNameCapabilityCache.clear();
    }

    /**
     * Registers a synced data key into the system.
     *
     * @param dataKey a synced data key instance
     */
    public synchronized <E extends Entity, T> void registerDataKey(SyncedDataKey<E, T> dataKey) {
        Identifier keyId = dataKey.id();
        SyncedClassKey<E> classKey = dataKey.classKey();
        if (CommonRegistry.isLoadComplete()) {
            throw new IllegalStateException(String.format("Tried to register synced data key %s for %s after game initialization", keyId, classKey.id()));
        }
        if (this.registeredDataKeys.contains(dataKey)) {
            throw new IllegalArgumentException(String.format("The synced data key %s for %s is already registered", keyId, classKey.id()));
        }
        // An ID can be shared by class-key instances for the same entity class, but not
        // by different entity classes. Other IDs may describe the same entity class.
        this.registerClassKey(classKey);
        this.registeredDataKeys.add(dataKey);
        this.classToKeys.computeIfAbsent(classKey.id(), c -> new HashMap<>()).put(keyId, dataKey);
        int nextId = this.nextIdTracker.getAndIncrement();
        this.internalIds.put(dataKey, nextId);
        Int2ReferenceMap<SyncedDataKey<?, ?>> mappings = new Int2ReferenceOpenHashMap<>(this.syncedIdToKey);
        mappings.put(nextId, dataKey);
        this.syncedIdToKey = mappings;
        GunMod.LOGGER.info(SYNCED_ENTITY_DATA_MARKER, "Registered synced data key {} for {}", dataKey.id(), classKey.id());
    }

    /**
     * Sets the value of a synced data key to the specified player
     *
     * @param entity the player to assign the value to
     * @param key    the registered synced data key instance (not just an equal ID)
     * @param value  a new value that matches the synced data key type
     */
    public <E extends Entity, T> void set(E entity, SyncedDataKey<?, ?> key, T value) {
        this.requireRegisteredKey(key);
        DataHolder holder = this.getDataHolder(entity);
        if (holder != null && holder.set(entity, key, value)) {
            if (!entity.level().isClientSide()) {
                this.dirty = true;
                this.dirtyEntities.add(entity);
            }
        }
    }

    /**
     * Gets the value for the synced data key from the specified player. It is best to check that
     * the player is alive before getting the value.
     *
     * @param entity the player to retrieve the data from
     * @param key    the registered synced data key instance (not just an equal ID)
     */
    public <E extends Entity, T> T get(E entity, SyncedDataKey<E, T> key) {
        this.requireRegisteredKey(key);
        DataHolder holder = this.getDataHolder(entity);
        return holder != null ? holder.get(key) : key.defaultValueSupplier().get();
    }

    private void requireRegisteredKey(SyncedDataKey<?, ?> key) {
        // Data keys compare by ID, but the wire-ID map uses reference identity. Accepting
        // an equal unregistered object could otherwise send ID 0 and use its own serializer.
        if (!this.internalIds.containsKey(key)) {
            String keys = this.registeredDataKeys.stream().map(k -> k.pairKey().toString()).collect(Collectors.joining(",", "[", "]"));
            GunMod.LOGGER.info(SYNCED_ENTITY_DATA_MARKER, "Registered keys before throwing exception: {}", keys);
            throw new IllegalArgumentException(String.format("The synced data key %s for %s is not the registered instance!", key.id(), key.classKey().id()));
        }
    }

    public int getInternalId(SyncedDataKey<?, ?> key) {
        this.requireRegisteredKey(key);
        return this.internalIds.getInt(key);
    }

    @Nullable
    public SyncedClassKey<?> getClassKey(Identifier id) {
        return idToClassKey.get(id);
    }

    @Nullable
    public SyncedDataKey<?, ?> getKey(int id) {
        return this.syncedIdToKey.get(id);
    }

    @Nullable
    public SyncedDataKey<?, ?> getKey(SyncedClassKey<?> classKey, Identifier dataKey) {
        SyncedClassKey<?> registered = this.idToClassKey.get(classKey.id());
        if (registered == null || registered.entityClass() != classKey.entityClass()) {
            return null;
        }
        Map<Identifier, SyncedDataKey<?, ?>> keys = this.classToKeys.get(classKey.id());
        return keys == null ? null : keys.get(dataKey);
    }

    public Set<SyncedDataKey<?, ?>> getKeys() {
        return ImmutableSet.copyOf(this.registeredDataKeys);
    }

    @Nullable
    public DataHolder getDataHolder(Entity entity) {
        if (!this.hasSyncedDataKey(entity.getClass())) {
            return null;
        }
        // Lazy creation closes the old lifecycle hole where every caller used maybeGet(), so no
        // provider ever existed and all set() calls silently discarded their values.
        return DataHolderCapabilityProvider.get(entity).getDataHolder().orElse(null);
    }

//    public boolean hasSyncedDataKey(Class<? extends Entity> entityClass) {
//        // Gets the class name capability cache for the effective side.
//        // This is needed to avoid concurrency issue due to client and server threads;
//        // fast util does not support concurrent maps.
//        Object2BooleanMap<String> cache = EffectiveSide.get().isClient() ? this.clientClassNameCapabilityCache : this.serverClassNameCapabilityCache;
//        // It's possible that the entity doesn't have a key, but it's superclass or subsequent does have a synced data key.
//        // In order to prevent checking this every time we attach the capability, a simple one time check can be performed then cache the result.
//        return cache.computeIfAbsent(entityClass.getName(), c -> {
//            Class<?> targetClass = entityClass;
//            // Should be good enough
//            while (!targetClass.isAssignableFrom(Entity.class)) {
//                if (this.classNameToClassKey.containsKey(targetClass.getName())) {
//                    return true;
//                }
//                targetClass = targetClass.getSuperclass();
//            }
//            return false;
//        });
//    }

    public boolean hasSyncedDataKey(Class<? extends Entity> entityClass) {
        /* It's possible that the entity doesn't have a key, but it's superclass or subsequent does
         * have a synced data key. In order to prevent checking this every time we attach the
         * capability, a simple one time check can be performed then cache the result. */
        return this.getClassNameCapabilityCache(net.neoforged.fml.loading.FMLEnvironment.getDist() == Dist.CLIENT)
                .computeIfAbsent(entityClass.getName(), c ->
                {
                    Class<?> targetClass = entityClass;
                    // Include Entity itself: third parties may register a key for every entity.
                    while (targetClass != null && Entity.class.isAssignableFrom(targetClass)) {
                        if (this.classNameToClassKey.containsKey(targetClass.getName())) {
                            return true;
                        }
                        targetClass = targetClass.getSuperclass();
                    }
                    return false;
                });
    }

    private Map<String, Boolean> getClassNameCapabilityCache(boolean client) {
        return client ? this.clientClassNameCapabilityCache : this.serverClassNameCapabilityCache;
    }

    public synchronized boolean updateMappings(Map<Identifier, List<Pair<Identifier, Integer>>> keyMap) {
        Int2ReferenceMap<SyncedDataKey<?, ?>> mappings = new Int2ReferenceOpenHashMap<>();
        Set<SyncedDataKey<?, ?>> seenKeys = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Pair<Identifier, Identifier>> missingKeys = new ArrayList<>();
        for (var entry : keyMap.entrySet()) {
            Identifier classId = entry.getKey();
            Map<Identifier, SyncedDataKey<?, ?>> keys = this.classToKeys.get(classId);
            for (var pair : entry.getValue()) {
                SyncedDataKey<?, ?> syncedDataKey = keys == null ? null : keys.get(pair.getLeft());
                if (syncedDataKey == null) {
                    missingKeys.add(Pair.of(classId, pair.getLeft()));
                    continue;
                }
                Integer id = pair.getRight();
                if (id == null || id < 0 || mappings.containsKey(id.intValue()) || !seenKeys.add(syncedDataKey)) {
                    GunMod.LOGGER.warn("Received invalid or duplicate synced key mapping: {} / {} -> {}",
                            classId, pair.getLeft(), id);
                    return false;
                }
                mappings.put(id.intValue(), syncedDataKey);
            }
        }

        if (!missingKeys.isEmpty()) {
            String keys = missingKeys.stream().map(Object::toString).collect(Collectors.joining(",", "[", "]"));
            GunMod.LOGGER.info(SYNCED_ENTITY_DATA_MARKER, "Received unknown synced keys: {}", keys);
            return false;
        }

        this.syncedIdToKey = mappings;
        return true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public List<Entity> getDirtyEntities() {
        return dirtyEntities;
    }
}
