package com.tacz.guns.entity.sync.core;

import com.tacz.guns.init.CapabilityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

/** Real NBT/attachment APIs on a headless server, but no world or actual entity save/load. */
@ExtendWith(EphemeralTestServerProvider.class)
class DataHolderPersistenceTest {
    private static ArmorStand allocateWithoutWorld() throws ReflectiveOperationException {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        var field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return (ArmorStand) unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), ArmorStand.class);
    }

    private static SyncedDataKey<LivingEntity, Integer> key(String id, boolean save) {
        var builder = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, Serializers.INTEGER)
                .id(id).defaultValueSupplier(() -> 0);
        if (save) builder.saveToFile();
        return builder.build();
    }

    private static void put(DataHolder holder, SyncedDataKey<LivingEntity, Integer> key, int value) {
        DataEntry<LivingEntity, Integer> entry = new DataEntry<>(key);
        entry.setValue(value, false);
        holder.dataMap.put(key, entry);
    }

    @Test void realNbtAndValueIoRoundTripOnlySaveableKeys(MinecraftServer server) {
        var saved = key("tacz_persistence_test:saved", true);
        var temporary = key("tacz_persistence_test:temporary", false);
        DataHolder original = new DataHolder();
        put(original, saved, 47);
        put(original, temporary, 91);
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
        assertTrue(DataHolderPersistence.INSTANCE.write(original, output));
        ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), output.buildResult());
        CompoundTag stored = input.read("data", CompoundTag.CODEC).orElseThrow();
        assertEquals(1, stored.getListOrEmpty("DataHolder").size());
        DataHolder restored = DataHolderPersistence.readTag(stored, ArmorStand.class,
                (classId, dataId) -> classId.equals(saved.classKey().id()) && dataId.equals(saved.id()) ? saved : null);
        assertEquals(47, restored.get(saved));
        assertFalse(restored.dataMap.containsKey(temporary));
        assertFalse(restored.isDirty());
    }

    @Test void registeredNativeAttachmentInvokesTheSerializer(MinecraftServer server) throws ReflectiveOperationException {
        var entity = allocateWithoutWorld();
        var saved = key("tacz_persistence_test:attachment", true);
        var temporary = key("tacz_persistence_test:not_saved", false);
        try {
            DataHolder holder = DataHolderCapabilityProvider.get(entity).getDataHolder().orElseThrow();
            assertSame(holder, entity.getData(CapabilityRegistry.DATA_HOLDER));
            put(holder, saved, 63);
            put(holder, temporary, 5);
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
            entity.serializeAttachments(output);
            CompoundTag attachment = output.buildResult().getCompoundOrEmpty("tacz:synced_entity_data");
            var list = attachment.getCompoundOrEmpty("data").getListOrEmpty("DataHolder");
            assertEquals(1, list.size());
            assertEquals(saved.id().toString(), list.getCompoundOrEmpty(0).getStringOr("DataKey", ""));
            assertEquals(63, list.getCompoundOrEmpty(0).getIntOr("Value", -1));
        } finally {
            DataHolderCapabilityProvider.remove(entity);
        }
    }

    @Test void nullFromMalformedIdentifierCanBeComparedWithoutAWorld(MinecraftServer server) throws ReflectiveOperationException {
        assertNotNull(server.registryAccess());
        var key = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, Serializers.RESOURCE_LOCATION)
                .id("tacz_persistence_test:identifier")
                .defaultValueSupplier(() -> Identifier.parse("tacz_persistence_test:default"))
                .saveToFile().build();
        var entry = new CompoundTag();
        entry.putString("ClassKey", key.classKey().id().toString());
        entry.putString("DataKey", key.id().toString());
        entry.put("Value", StringTag.valueOf("invalid identifier !"));
        var entries = new ListTag();
        entries.add(entry);
        var tag = new CompoundTag();
        tag.put("DataHolder", entries);
        var restored = DataHolderPersistence.readTag(tag, ArmorStand.class, (classId, dataId) -> key);
        assertNull(restored.get(key)); // the real RESOURCE_LOCATION reader returns null for invalid IDs
        // A no-op comparison does not consult this unconstructed entity's missing world.
        assertFalse(restored.set(allocateWithoutWorld(), key, null));
        assertFalse(restored.isDirty());
    }

    @Test void copiedEntriesKeepIndependentValueSlotsAndDirtyFlags() {
        var saved = key("tacz_persistence_test:copy", true);
        DataEntry<LivingEntity, Integer> original = new DataEntry<>(saved);
        original.setValue(12, true);
        DataEntry<LivingEntity, Integer> copy = original.copy();
        assertNotSame(original, copy);
        original.clean();
        assertTrue(copy.isDirty());
        copy.setValue(37, true);
        assertEquals(12, original.getValue());
        assertEquals(37, copy.getValue());
    }

    @Test void replacingEntriesRebuildsTheHolderDirtyFlag() {
        var saved = key("tacz_persistence_test:pending", true);
        DataEntry<LivingEntity, Integer> entry = new DataEntry<>(saved);
        entry.setValue(12, true);
        DataHolder holder = new DataHolder();
        holder.replaceEntries(new java.util.HashMap<>(java.util.Map.of(saved, entry)));
        assertTrue(holder.isDirty());
        assertEquals(1, holder.gatherDirty().size());
        holder.clean();
        assertFalse(holder.isDirty());
        assertFalse(entry.isDirty());
    }

    @Test void entityBaseClassKeyInvalidatesAnEarlyNegativeLookup(MinecraftServer server) throws ReflectiveOperationException {
        assertNotNull(server.registryAccess());
        var constructor = SyncedEntityData.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        var registry = constructor.newInstance();
        assertFalse(registry.hasSyncedDataKey(ArmorStand.class));
        var register = SyncedEntityData.class.getDeclaredMethod("registerClassKey", SyncedClassKey.class);
        register.setAccessible(true);
        register.invoke(registry, new SyncedClassKey<>(Entity.class, net.minecraft.resources.Identifier.parse("tacz_persistence_test:entity")));
        assertTrue(registry.hasSyncedDataKey(Entity.class));
        assertTrue(registry.hasSyncedDataKey(ArmorStand.class));
    }

    @Test void legacyImportInjectionTargetsExistInRealEntity(MinecraftServer server) throws NoSuchMethodException {
        assertNotNull(server.registryAccess());
        assertNotNull(Entity.class.getDeclaredMethod("load", ValueInput.class));
        assertNotNull(Entity.class.getDeclaredMethod("readAdditionalSaveData", ValueInput.class));
    }
}
