package com.tacz.guns.entity.sync.core;

import com.tacz.guns.GunMod;
import com.tacz.guns.init.CapabilityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

import java.util.function.BiFunction;

/** Disk representation of synced keys that explicitly opted in with {@code saveToFile()}. */
public final class DataHolderPersistence implements IAttachmentSerializer<DataHolder> {
    public static final DataHolderPersistence INSTANCE = new DataHolderPersistence();
    private static final String LIST_KEY = "DataHolder";
    private static final String ATTACHMENT_FIELD = "data";

    private DataHolderPersistence() {
    }

    @Override
    public DataHolder read(IAttachmentHolder owner, ValueInput input) {
        if (!(owner instanceof Entity entity)) {
            GunMod.LOGGER.warn("Ignoring synced entity data on a non-entity attachment holder");
            return new DataHolder();
        }
        return input.read(ATTACHMENT_FIELD, CompoundTag.CODEC)
                .map(tag -> readTag(tag, entity.getClass(), DataHolderPersistence::findKey))
                .orElseGet(DataHolder::new);
    }

    @Override
    public boolean write(DataHolder holder, ValueOutput output) {
        CompoundTag tag = writeTag(holder);
        if (tag.getListOrEmpty(LIST_KEY).isEmpty()) {
            return false;
        }
        output.store(ATTACHMENT_FIELD, CompoundTag.CODEC, tag);
        return true;
    }

    static CompoundTag writeTag(DataHolder holder) {
        ListTag entries = new ListTag();
        holder.dataMap.forEach((key, entry) -> {
            if (key.save()) {
                try {
                    Tag value = java.util.Objects.requireNonNull(entry.writeValue(), "serializer returned null");
                    CompoundTag item = new CompoundTag();
                    item.putString("ClassKey", key.classKey().id().toString());
                    item.putString("DataKey", key.id().toString());
                    item.put("Value", value);
                    entries.add(item);
                } catch (RuntimeException ex) {
                    // One broken extension serializer must not make NeoForge discard the
                    // entire attachment. This particular key will not survive this save.
                    GunMod.LOGGER.warn("Could not save synced entity data key {} / {}; skipping it",
                            key.classKey().id(), key.id(), ex);
                }
            }
        });
        CompoundTag tag = new CompoundTag();
        tag.put(LIST_KEY, entries);
        return tag;
    }

    static DataHolder readTag(CompoundTag tag, Class<? extends Entity> entityClass,
                              BiFunction<Identifier, Identifier, SyncedDataKey<?, ?>> findKey) {
        DataHolder holder = new DataHolder();
        for (Tag raw : tag.getListOrEmpty(LIST_KEY)) {
            if (!(raw instanceof CompoundTag item)) {
                GunMod.LOGGER.warn("Ignoring malformed synced entity data entry");
                continue;
            }
            Identifier classId = Identifier.tryParse(item.getStringOr("ClassKey", ""));
            Identifier dataId = Identifier.tryParse(item.getStringOr("DataKey", ""));
            Tag value = item.get("Value");
            if (classId == null || dataId == null || value == null) {
                GunMod.LOGGER.warn("Ignoring malformed synced entity data entry");
                continue;
            }
            SyncedDataKey<?, ?> key = findKey.apply(classId, dataId);
            if (key == null || !key.save() || !key.classKey().entityClass().isAssignableFrom(entityClass)) {
                // As on the sister line, unregistered and no-longer-saveable keys are not retained.
                GunMod.LOGGER.warn("Ignoring unavailable synced entity data key {} / {}", classId, dataId);
                continue;
            }
            try {
                DataEntry<?, ?> entry = new DataEntry<>(key);
                entry.readValue(value);
                holder.dataMap.put(key, entry);
            } catch (RuntimeException ex) {
                GunMod.LOGGER.warn("Ignoring invalid synced entity data value for {} / {}", classId, dataId, ex);
            }
        }
        return holder;
    }

    private static SyncedDataKey<?, ?> findKey(Identifier classId, Identifier dataId) {
        SyncedEntityData registry = SyncedEntityData.instance();
        SyncedClassKey<?> classKey = registry.getClassKey(classId);
        return classKey == null ? null : registry.getKey(classKey, dataId);
    }

    /**
     * Import the sister Fabric line's {@code ForgeData.DataHolder} only when no native
     * attachment is present in this input. Other ForgeData entries are outside this migration.
     */
    public static void loadLegacy(Entity entity, ValueInput input) {
        input.read("ForgeData", CompoundTag.CODEC).ifPresent(tag -> {
            if (tag.getListOrEmpty(LIST_KEY).isEmpty()
                    || !SyncedEntityData.instance().hasSyncedDataKey(entity.getClass())) {
                return;
            }
            boolean hasNativeData = input.read(AttachmentHolder.ATTACHMENTS_NBT_KEY, CompoundTag.CODEC)
                    .map(attachments -> attachments.contains(GunMod.MOD_ID + ":" + CapabilityRegistry.DATA_HOLDER_PATH))
                    .orElse(false);
            if (hasNativeData) {
                return;
            }
            DataHolder loaded = readTag(tag, entity.getClass(), DataHolderPersistence::findKey);
            if (!loaded.dataMap.isEmpty()) {
                // A constructor or another mod may already have accessed the default holder.
                // Preserve that holder and its transient keys instead of replacing its facade.
                entity.getExistingData(CapabilityRegistry.DATA_HOLDER).ifPresentOrElse(
                        existing -> existing.dataMap.putAll(loaded.dataMap),
                        () -> entity.setData(CapabilityRegistry.DATA_HOLDER, loaded));
            }
        });
    }
}
