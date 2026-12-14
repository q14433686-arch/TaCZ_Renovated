package com.tacz.guns.entity.sync.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public class DataHolderCapabilityProvider {
    private static final Map<Entity, DataHolderCapabilityProvider> INSTANCES =
            Collections.synchronizedMap(new WeakHashMap<>());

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

    /**
     * 序列化「会存档」的键值（{@code saveToFile()} 声明过的）。
     *
     * <p>同步实体的状态（开镜进度、换弹状态、射击冷却等）必须跟实体一起进存档，否则
     * 玩家重连后枪械动画/冷却会回到默认值。条目按 {@code ClassKey} + {@code DataKey}
     * 两个 id 写，读取时走注册表反查，因此与注册顺序无关。</p>
     */
    private ListTag serializeNBT() {
        ListTag list = new ListTag();
        this.holder.dataMap.forEach((key, entry) -> {
            if (key.save()) {
                CompoundTag keyTag = new CompoundTag();
                keyTag.putString("ClassKey", key.classKey().id().toString());
                keyTag.putString("DataKey", key.id().toString());
                keyTag.put("Value", entry.writeValue());
                list.add(keyTag);
            }
        });
        return list;
    }

    private void deserializeNBT(ListTag listTag) {
        this.holder.dataMap.clear();
        listTag.forEach(entryTag -> {
            if (!(entryTag instanceof CompoundTag keyTag)) {
                return;
            }
            Identifier classKey = Identifier.tryParse(keyTag.getStringOr("ClassKey", ""));
            Identifier dataKey = Identifier.tryParse(keyTag.getStringOr("DataKey", ""));
            if (classKey == null || dataKey == null) {
                return;
            }
            SyncedClassKey<?> syncedClassKey = SyncedEntityData.instance().getClassKey(classKey);
            if (syncedClassKey == null) {
                return;
            }
            SyncedDataKey<?, ?> syncedDataKey = SyncedEntityData.instance().getKey(syncedClassKey, dataKey);
            if (syncedDataKey == null || !syncedDataKey.save()) {
                return;
            }
            Tag value = keyTag.get("Value");
            if (value == null) {
                return;
            }
            DataEntry<?, ?> entry = new DataEntry<>(syncedDataKey);
            entry.readValue(value);
            this.holder.dataMap.put(syncedDataKey, entry);
        });
    }

    public void readFromNbt(CompoundTag tag) {
        deserializeNBT(tag.getListOrEmpty("DataHolder"));
    }

    public void writeToNbt(CompoundTag tag) {
        tag.put("DataHolder", serializeNBT());
    }
}
