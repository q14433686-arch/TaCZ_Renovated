package com.tacz.guns.entity.sync.core;

import com.tacz.guns.GunMod;
import com.tacz.guns.event.SyncedEntityDataEventExtract;
import com.tacz.guns.init.CapabilityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Production holder, serializer and clone body; NBT, registry and entities are substitutes. */
class DataHolderPersistenceContractTest {
    private static final IDataSerializer<Integer> INTS = new IDataSerializer<>() {
        @Override public void write(FriendlyByteBuf buf, Integer value) { buf.writeVarInt(value); }
        @Override public Integer read(FriendlyByteBuf buf) { return buf.readVarInt(); }
        @Override public Tag write(Integer value) { return IntTag.valueOf(value); }
        @Override public Integer read(Tag tag) { return ((IntTag) tag).intValue(); }
    };
    private static final IDataSerializer<Integer> NULLABLE_INTS = new IDataSerializer<>() {
        @Override public void write(FriendlyByteBuf buf, Integer value) { throw new UnsupportedOperationException("not a packet test"); }
        @Override public Integer read(FriendlyByteBuf buf) { throw new UnsupportedOperationException("not a packet test"); }
        @Override public Tag write(Integer value) { return value == null ? StringTag.valueOf("null") : IntTag.valueOf(value); }
        @Override public Integer read(Tag tag) { return tag instanceof StringTag ? null : ((IntTag) tag).intValue(); }
    };

    private SyncedDataKey<LivingEntity, Integer> saved;
    private SyncedDataKey<LivingEntity, Integer> transientKey;
    private SyncedDataKey<LivingEntity, Integer> resetOnDeath;

    private static final class Storage implements ValueInput, ValueOutput {
        private final Map<String, Object> values = new HashMap<>();
        @Override public <T> void store(String name, com.mojang.serialization.Codec<T> codec, T value) { values.put(name, value); }
        @SuppressWarnings("unchecked")
        @Override public <T> Optional<T> read(String name, com.mojang.serialization.Codec<T> codec) { return Optional.ofNullable((T) values.get(name)); }
    }

    private static final class OtherEntity extends Entity { }

    @BeforeEach void setUp() {
        SyncedEntityData.instance().clear();
        net.neoforged.neoforge.network.PacketDistributor.sent.clear();
        net.neoforged.fml.loading.FMLEnvironment.dist = net.neoforged.api.distmarker.Dist.DEDICATED_SERVER;
        GunMod.LOGGER.warnings.clear();
        saved = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, INTS).id("test:saved")
                .defaultValueSupplier(() -> 0).saveToFile().build();
        transientKey = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, INTS).id("test:temporary")
                .defaultValueSupplier(() -> 0).build();
        resetOnDeath = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, INTS).id("test:reset")
                .defaultValueSupplier(() -> 0).saveToFile().resetOnDeath().build();
        SyncedEntityData.instance().register(saved);
        SyncedEntityData.instance().register(transientKey);
        SyncedEntityData.instance().register(resetOnDeath);
    }

    private static DataHolder holder(Entity entity) {
        return DataHolderCapabilityProvider.get(entity).getDataHolder().orElseThrow();
    }

    private static SyncedDataKey<LivingEntity, Integer> modeKey(String name, SyncedDataKey.SyncMode mode) {
        var key = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, INTS).id("test:" + name)
                .defaultValueSupplier(() -> 0).syncMode(mode).build();
        SyncedEntityData.instance().register(key);
        return key;
    }

    private static Set<SyncedDataKey<?, ?>> sentKeys(PacketDistributor.Sent packet) {
        Set<SyncedDataKey<?, ?>> keys = new HashSet<>();
        packet.payload().entries().forEach(entry -> keys.add(entry.getKey()));
        return keys;
    }

    private static CompoundTag entry(String classId, String dataId, Tag value) {
        CompoundTag item = new CompoundTag();
        item.putString("ClassKey", classId);
        item.putString("DataKey", dataId);
        if (value != null) item.put("Value", value);
        return item;
    }

    private Storage legacyWithValue(int value) {
        var entity = new LivingEntity();
        holder(entity).set(entity, saved, value);
        var storage = new Storage();
        storage.values.put("ForgeData", DataHolderPersistence.writeTag(holder(entity)));
        return storage;
    }

    @Test void savesOnlyOptedInKeysAndRestoresTheirValues() {
        var entity = new LivingEntity();
        DataHolder original = holder(entity);
        original.set(entity, saved, 42);
        original.set(entity, transientKey, 77);
        Storage output = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.write(original, output));
        DataHolder restored = DataHolderPersistence.INSTANCE.read(new LivingEntity(), output);
        assertEquals(42, restored.get(saved));
        assertFalse(restored.dataMap.containsKey(transientKey));
        assertEquals(0, restored.get(transientKey));
        assertFalse(restored.isDirty());
        assertTrue(restored.gatherDirty().isEmpty());
    }

    @Test void emptyOrTransientOnlyHolderDoesNotProduceAnAttachmentOnDisk() {
        var entity = new LivingEntity();
        Storage output = new Storage();
        assertFalse(DataHolderPersistence.INSTANCE.write(holder(entity), output));
        holder(entity).set(entity, transientKey, 13);
        assertFalse(DataHolderPersistence.INSTANCE.write(holder(entity), output));
        assertTrue(output.values.isEmpty());
    }

    @Test void saveAndDeathFlagsAreIndependentOfTheSyncMode() {
        var hidden = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, INTS).id("test:hidden")
                .defaultValueSupplier(() -> 0).syncMode(SyncedDataKey.SyncMode.NONE).saveToFile().resetOnDeath().build();
        SyncedEntityData.instance().register(hidden);
        var entity = new LivingEntity();
        holder(entity).set(entity, hidden, 8);
        Storage output = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.write(holder(entity), output));
        assertEquals(8, DataHolderPersistence.INSTANCE.read(new LivingEntity(), output).get(hidden));
    }

    @Test void malformedUnknownInapplicableAndInvalidEntriesDoNotBlockValidOnes() {
        var unrelatedClass = new SyncedClassKey<>(OtherEntity.class, Identifier.parse("test:other_entity"));
        var unrelated = SyncedDataKey.builder(unrelatedClass, INTS).id("test:other")
                .defaultValueSupplier(() -> 0).saveToFile().build();
        SyncedEntityData.instance().register(unrelated);
        ListTag list = new ListTag();
        list.add(StringTag.valueOf("not a compound"));
        list.add(entry("bad identifier", "test:saved", IntTag.valueOf(1)));
        list.add(entry("minecraft:living_entity", "test:saved", null));
        list.add(entry("minecraft:living_entity", "test:not_registered", IntTag.valueOf(2)));
        list.add(entry("minecraft:living_entity", "test:temporary", IntTag.valueOf(3)));
        list.add(entry("test:other_entity", "test:other", IntTag.valueOf(4)));
        list.add(entry("minecraft:living_entity", "test:saved", StringTag.valueOf("wrong value")));
        list.add(entry("minecraft:living_entity", "test:saved", IntTag.valueOf(9)));
        CompoundTag root = new CompoundTag(); root.put("DataHolder", list);
        Storage input = new Storage(); input.values.put("data", root);
        DataHolder result = DataHolderPersistence.INSTANCE.read(new LivingEntity(), input);
        assertEquals(9, result.get(saved));
        assertEquals(1, result.dataMap.size());
        assertEquals(7, GunMod.LOGGER.warnings.size());
    }

    @Test void nonEntityHolderIsRejectedWithoutCrashing() {
        Storage output = new Storage();
        var entity = new LivingEntity(); holder(entity).set(entity, saved, 4);
        assertTrue(DataHolderPersistence.INSTANCE.write(holder(entity), output));
        var nonEntity = new net.neoforged.neoforge.attachment.IAttachmentHolder() { };
        assertTrue(DataHolderPersistence.INSTANCE.read(nonEntity, output).dataMap.isEmpty());
        assertEquals(1, GunMod.LOGGER.warnings.size());
    }

    @Test void absentOrWrongListShapeDoesNotInventSavedKeys() {
        Storage input = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.read(new LivingEntity(), input).dataMap.isEmpty());
        CompoundTag tag = new CompoundTag(); tag.put("DataHolder", StringTag.valueOf("not a list"));
        input.values.put("data", tag);
        assertTrue(DataHolderPersistence.INSTANCE.read(new LivingEntity(), input).dataMap.isEmpty());
    }

    @Test void legacyFabricDataIsImportedIntoTheNativeHolder() {
        Storage legacy = legacyWithValue(31);
        var replacement = new LivingEntity();
        assertTrue(DataHolderCapabilityProvider.maybeGet(replacement).isEmpty());
        DataHolderPersistence.loadLegacy(replacement, legacy);
        assertEquals(31, holder(replacement).get(saved));
        Storage nativeOutput = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.write(holder(replacement), nativeOutput));
        assertEquals(31, DataHolderPersistence.INSTANCE.read(new LivingEntity(), nativeOutput).get(saved));
    }

    private static void markNativeFieldPresent(Storage storage) {
        CompoundTag attachments = new CompoundTag();
        attachments.put("tacz:synced_entity_data", new CompoundTag());
        storage.values.put("neoforge:attachments", attachments);
    }

    @Test void nativeDataTakesPrecedenceOverAStaleLegacyField() {
        Storage legacy = legacyWithValue(31);
        markNativeFieldPresent(legacy);
        var entity = new LivingEntity();
        holder(entity).set(entity, saved, 99); // models the already-deserialized native attachment
        DataHolderPersistence.loadLegacy(entity, legacy);
        assertEquals(99, holder(entity).get(saved));
    }

    @Test void emptyNativeFieldAlsoPreventsLegacyResurrection() {
        Storage legacy = legacyWithValue(31);
        markNativeFieldPresent(legacy);
        var entity = new LivingEntity();
        DataHolderPersistence.loadLegacy(entity, legacy);
        assertTrue(DataHolderCapabilityProvider.maybeGet(entity).isEmpty());
    }

    @Test void defaultHolderCreatedBeforeLoadDoesNotBlockLegacyImport() {
        Storage legacy = legacyWithValue(31);
        var entity = new LivingEntity();
        DataHolder original = holder(entity); // e.g. another mod touched a key during construction
        original.set(entity, transientKey, 22);
        DataHolderPersistence.loadLegacy(entity, legacy);
        assertSame(original, holder(entity), "existing provider references remain valid");
        assertEquals(31, original.get(saved));
        assertEquals(22, original.get(transientKey));
    }

    @Test void legacyImportDoesNotCreateHoldersForEmptyOrUnrelatedEntities() {
        var living = new LivingEntity();
        DataHolderPersistence.loadLegacy(living, new Storage());
        assertFalse(living.hasData(CapabilityRegistry.DATA_HOLDER));
        Storage empty = new Storage(); empty.values.put("ForgeData", new CompoundTag());
        DataHolderPersistence.loadLegacy(living, empty);
        assertFalse(living.hasData(CapabilityRegistry.DATA_HOLDER));
        var unrelated = new OtherEntity();
        DataHolderPersistence.loadLegacy(unrelated, legacyWithValue(3));
        assertFalse(unrelated.hasData(CapabilityRegistry.DATA_HOLDER));
    }

    @Test void legacyDataWithOnlyUnknownKeysDoesNotCreateAHolder() {
        var entity = new LivingEntity();
        ListTag list = new ListTag();
        list.add(entry("minecraft:living_entity", "test:missing", IntTag.valueOf(5)));
        CompoundTag root = new CompoundTag(); root.put("DataHolder", list);
        Storage input = new Storage(); input.values.put("ForgeData", root);
        DataHolderPersistence.loadLegacy(entity, input);
        assertTrue(DataHolderCapabilityProvider.maybeGet(entity).isEmpty());
        assertEquals(1, GunMod.LOGGER.warnings.size());
    }

    @Test void providersBelongToObjectsEvenWhenNetworkIdsAreEqual() {
        var first = new LivingEntity(); var second = new LivingEntity();
        assertEquals(first, second);
        assertTrue(DataHolderCapabilityProvider.maybeGet(first).isEmpty());
        var firstProvider = DataHolderCapabilityProvider.get(first);
        assertSame(firstProvider, DataHolderCapabilityProvider.get(first));
        assertNotSame(firstProvider, DataHolderCapabilityProvider.get(second));
        holder(first).set(first, saved, 10);
        assertEquals(0, holder(second).get(saved));
        DataHolderCapabilityProvider.remove(first);
        assertTrue(DataHolderCapabilityProvider.maybeGet(first).isEmpty());
        assertNotSame(firstProvider, DataHolderCapabilityProvider.get(first));
        assertTrue(DataHolderCapabilityProvider.maybeGet(second).isPresent());
    }

    @Test void playerClonePreservesTransientKeysWhenNotDeath() {
        var original = new Player(); var replacement = new Player();
        holder(original).set(original, saved, 12);
        holder(original).set(original, transientKey, 23);
        holder(original).set(original, resetOnDeath, 34);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, false));
        assertEquals(12, holder(replacement).get(saved));
        assertEquals(23, holder(replacement).get(transientKey));
        assertEquals(34, holder(replacement).get(resetOnDeath));
    }

    @Test void aNonSyncedChangeDoesNotClearAPendingSyncedChange() {
        var hidden = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, INTS).id("test:server_only")
                .defaultValueSupplier(() -> 0).syncMode(SyncedDataKey.SyncMode.NONE).build();
        var entity = new LivingEntity();
        DataHolder data = holder(entity);
        data.set(entity, saved, 10);
        assertTrue(data.isDirty());
        data.set(entity, hidden, 20);
        assertTrue(data.isDirty(), "a later server-only update must not hide a pending network update");
        assertEquals(1, data.gatherDirty().size());
        assertEquals(saved, data.gatherDirty().getFirst().getKey());
        data.clean();
        assertFalse(data.isDirty());
        assertTrue(data.gatherDirty().isEmpty());
    }

    @Test void playerCloneOwnsDistinctEntryWrappers() {
        var original = new Player(); var replacement = new Player();
        holder(original).set(original, saved, 12);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, false));
        assertNotSame(holder(original).dataMap.get(saved), holder(replacement).dataMap.get(saved));
        holder(original).set(original, saved, 19);
        assertEquals(12, holder(replacement).get(saved));
        holder(replacement).set(replacement, saved, 37);
        assertEquals(19, holder(original).get(saved));
    }

    @Test void cleaningOldPlayerDoesNotClearReplacementDirtyEntry() {
        var original = new Player(); var replacement = new Player();
        holder(original).set(original, saved, 12);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, false));
        holder(replacement).set(replacement, saved, 50);
        holder(original).clean();
        assertTrue(holder(replacement).isDirty());
        assertEquals(1, holder(replacement).gatherDirty().size());
        assertEquals(50, holder(replacement).get(saved));
    }

    @Test void playerCloneTransfersQueuedUpdatesToTheReplacementByIdentity() {
        var original = new Player(); var replacement = new Player(); var other = new Player();
        // All fixture players deliberately compare equal by their reused entity ID.
        assertEquals(original, replacement);
        assertEquals(original, other);
        var registry = SyncedEntityData.instance();
        registry.set(original, saved, 12);
        registry.set(original, saved, 13); // duplicate old entries in the pending queue
        registry.set(other, saved, 37);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, false));
        assertTrue(holder(replacement).isDirty(), "copied dirty entries must make the holder dirty");
        assertTrue(registry.isDirty());
        assertEquals(2, registry.getDirtyEntities().size());
        assertTrue(registry.getDirtyEntities().stream().anyMatch(entity -> entity == replacement));
        assertTrue(registry.getDirtyEntities().stream().anyMatch(entity -> entity == other));
        assertTrue(registry.getDirtyEntities().stream().noneMatch(entity -> entity == original));
        assertEquals(13, holder(replacement).get(saved));
        assertEquals(1, holder(replacement).gatherDirty().size());
    }

    @Test void deathCloneDiscardsQueuedResetKeysButKeepsOtherEntitiesPending() {
        var original = new Player(); var replacement = new Player(); var other = new Player();
        var registry = SyncedEntityData.instance();
        registry.set(original, resetOnDeath, 34);
        registry.set(other, saved, 37);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, true));
        assertFalse(holder(replacement).isDirty());
        assertFalse(holder(replacement).dataMap.containsKey(resetOnDeath));
        assertTrue(registry.isDirty());
        assertEquals(1, registry.getDirtyEntities().size());
        assertSame(other, registry.getDirtyEntities().getFirst(), "ID equality must not remove another object");
    }

    @Test void deathCloneClearsTheGlobalFlagWhenNothingSurvives() {
        var original = new Player(); var replacement = new Player();
        var registry = SyncedEntityData.instance();
        registry.set(original, resetOnDeath, 34);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, true));
        assertTrue(registry.getDirtyEntities().isEmpty());
        assertFalse(registry.isDirty());
    }

    @Test void clientCloneDoesNotRewriteTheServerDirtyQueue() {
        var serverPlayer = new Player();
        var original = new Player(); original.level = new net.minecraft.world.level.Level(true);
        var replacement = new Player(); replacement.level = new net.minecraft.world.level.Level(true);
        var registry = SyncedEntityData.instance();
        registry.set(serverPlayer, saved, 37);
        holder(original).set(original, saved, 12);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, false));
        assertTrue(registry.isDirty());
        assertEquals(1, registry.getDirtyEntities().size());
        assertSame(serverPlayer, registry.getDirtyEntities().getFirst());
        assertEquals(12, holder(replacement).get(saved));
    }

    @Test void serverTickSendsPendingUpdatesForTheReplacementNotTheRemovedPlayer() {
        var original = new net.minecraft.server.level.ServerPlayer();
        var replacement = new net.minecraft.server.level.ServerPlayer();
        var registry = SyncedEntityData.instance();
        registry.set(original, saved, 12);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, false));
        SyncedEntityDataEventExtract.onServerTick(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post());
        var packets = net.neoforged.neoforge.network.PacketDistributor.sent;
        assertEquals(2, packets.size()); // self and tracking
        assertTrue(packets.stream().allMatch(packet -> packet.target() == replacement));
        assertTrue(packets.stream().allMatch(packet -> packet.payload().entries().size() == 1));
        assertTrue(packets.stream().allMatch(packet -> packet.payload().entries().getFirst().getValue().equals(12)));
        assertFalse(holder(replacement).isDirty());
        assertTrue(registry.getDirtyEntities().isEmpty());
        assertFalse(registry.isDirty());
    }

    @Test void serverTickAfterDeathNeverSendsResetOnDeathEntriesFromTheOldPlayer() {
        var original = new net.minecraft.server.level.ServerPlayer();
        var replacement = new net.minecraft.server.level.ServerPlayer();
        var registry = SyncedEntityData.instance();
        registry.set(original, saved, 12);
        registry.set(original, resetOnDeath, 34);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, true));
        SyncedEntityDataEventExtract.onServerTick(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post());
        var packets = net.neoforged.neoforge.network.PacketDistributor.sent;
        assertEquals(2, packets.size());
        assertTrue(packets.stream().allMatch(packet -> packet.target() == replacement));
        assertTrue(packets.stream().allMatch(packet -> packet.payload().entries().size() == 1));
        assertTrue(packets.stream().allMatch(packet -> packet.payload().entries().getFirst().getKey().equals(saved)));
        assertTrue(registry.getDirtyEntities().isEmpty());
    }

    @Test void nullDefaultCanStayNullOrChangeWithoutThrowing() {
        var key = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, NULLABLE_INTS).id("test:nullable_default")
                .defaultValueSupplier(() -> null).build();
        var entity = new LivingEntity();
        var data = holder(entity);
        assertFalse(data.set(entity, key, null));
        assertNull(data.get(key));
        assertFalse(data.isDirty());
        assertTrue(data.set(entity, key, 8));
        assertEquals(8, data.get(key));
        assertTrue(data.set(entity, key, null));
        assertNull(data.get(key));
        assertFalse(data.set(entity, key, null));
        assertTrue(data.isDirty());
    }

    @Test void nullableDeserializedValueCanBeReplacedAndSaved() {
        var key = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, NULLABLE_INTS).id("test:nullable_saved")
                .defaultValueSupplier(() -> 0).saveToFile().build();
        SyncedEntityData.instance().register(key);
        var source = new LivingEntity();
        holder(source).set(source, key, null);
        Storage output = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.write(holder(source), output));
        var replacement = new LivingEntity();
        var restored = DataHolderPersistence.INSTANCE.read(replacement, output);
        assertNull(restored.get(key));
        assertTrue(restored.set(replacement, key, 7));
        assertEquals(7, restored.get(key));
        assertTrue(restored.isDirty());
        Storage secondOutput = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.write(restored, secondOutput));
        assertEquals(7, DataHolderPersistence.INSTANCE.read(new LivingEntity(), secondOutput).get(key));
    }

    @Test void nullableClonedValueCanBeUpdatedIndependently() {
        var key = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, NULLABLE_INTS).id("test:nullable_clone")
                .defaultValueSupplier(() -> 0).build();
        SyncedEntityData.instance().register(key);
        var original = new Player(); var replacement = new Player();
        holder(original).set(original, key, null);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, false));
        assertNull(holder(replacement).get(key));
        assertTrue(holder(replacement).set(replacement, key, 17));
        assertEquals(17, holder(replacement).get(key));
        assertNull(holder(original).get(key));
    }

    @Test void playerJoinSendsOnlyAllAndSelfOnlyKeysToTheOwner() {
        var player = new ServerPlayer(); player.id = 42;
        var tracking = modeKey("tracking", SyncedDataKey.SyncMode.TRACKING_ONLY);
        var self = modeKey("self", SyncedDataKey.SyncMode.SELF_ONLY);
        var none = modeKey("none", SyncedDataKey.SyncMode.NONE);
        holder(player).set(player, saved, 1);
        holder(player).set(player, tracking, 2);
        holder(player).set(player, self, 3);
        holder(player).set(player, none, 4);
        SyncedEntityDataEventExtract.onPlayerJoinWorld(new EntityJoinLevelEvent(player, player.level()));
        assertEquals(1, PacketDistributor.sent.size());
        var packet = PacketDistributor.sent.getFirst();
        assertSame(player, packet.target());
        assertEquals(42, packet.payload().entityId());
        assertEquals(Set.of(saved, self), sentKeys(packet));
    }

    @Test void playerJoinWithOnlyTrackingOrNoneKeysSendsNothingToTheOwner() {
        var player = new ServerPlayer();
        var tracking = modeKey("tracking", SyncedDataKey.SyncMode.TRACKING_ONLY);
        var none = modeKey("none", SyncedDataKey.SyncMode.NONE);
        holder(player).set(player, tracking, 2);
        holder(player).set(player, none, 4);
        SyncedEntityDataEventExtract.onPlayerJoinWorld(new EntityJoinLevelEvent(player, player.level()));
        assertTrue(PacketDistributor.sent.isEmpty());
    }

    @Test void playerJoinIgnoresClientWorldAndNonPlayerEntities() {
        var player = new ServerPlayer(); player.level = new Level(true);
        holder(player).set(player, saved, 1);
        SyncedEntityDataEventExtract.onPlayerJoinWorld(new EntityJoinLevelEvent(player, player.level()));
        var entity = new LivingEntity();
        holder(entity).set(entity, saved, 2);
        SyncedEntityDataEventExtract.onPlayerJoinWorld(new EntityJoinLevelEvent(entity, entity.level()));
        assertTrue(PacketDistributor.sent.isEmpty());
    }

    @Test void startTrackingSendsOnlyAllAndTrackingOnlyKeys() {
        var target = new LivingEntity(); target.id = 43;
        var tracker = new ServerPlayer();
        var tracking = modeKey("tracking", SyncedDataKey.SyncMode.TRACKING_ONLY);
        var self = modeKey("self", SyncedDataKey.SyncMode.SELF_ONLY);
        var none = modeKey("none", SyncedDataKey.SyncMode.NONE);
        holder(target).set(target, saved, 1);
        holder(target).set(target, tracking, 2);
        holder(target).set(target, self, 3);
        holder(target).set(target, none, 4);
        SyncedEntityDataEventExtract.onStartTracking(new PlayerEvent.StartTracking(tracker, target));
        assertEquals(1, PacketDistributor.sent.size());
        var packet = PacketDistributor.sent.getFirst();
        assertSame(tracker, packet.target());
        assertEquals(43, packet.payload().entityId());
        assertEquals(Set.of(saved, tracking), sentKeys(packet));
    }

    @Test void clientTrackingDoesNotSendAPacket() {
        var target = new LivingEntity();
        var tracker = new ServerPlayer(); tracker.level = new Level(true);
        holder(target).set(target, saved, 1);
        SyncedEntityDataEventExtract.onStartTracking(new PlayerEvent.StartTracking(tracker, target));
        assertTrue(PacketDistributor.sent.isEmpty());
    }

    @Test void serverTickRespectsAllFourSyncModes() {
        var player = new ServerPlayer();
        var tracking = modeKey("tracking", SyncedDataKey.SyncMode.TRACKING_ONLY);
        var self = modeKey("self", SyncedDataKey.SyncMode.SELF_ONLY);
        var none = modeKey("none", SyncedDataKey.SyncMode.NONE);
        var registry = SyncedEntityData.instance();
        registry.set(player, saved, 1);
        registry.set(player, tracking, 2);
        registry.set(player, self, 3);
        registry.set(player, none, 4);
        SyncedEntityDataEventExtract.onServerTick(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post());
        assertEquals(2, PacketDistributor.sent.size());
        var selfPacket = PacketDistributor.sent.stream().filter(packet -> packet.mode().equals("self")).findFirst().orElseThrow();
        var trackingPacket = PacketDistributor.sent.stream().filter(packet -> packet.mode().equals("tracking")).findFirst().orElseThrow();
        assertSame(player, selfPacket.target());
        assertSame(player, trackingPacket.target());
        assertEquals(Set.of(saved, self), sentKeys(selfPacket));
        assertEquals(Set.of(saved, tracking), sentKeys(trackingPacket));
        assertFalse(holder(player).isDirty());
        assertTrue(registry.getDirtyEntities().isEmpty());
    }

    @Test void entityBaseClassKeysApplyToEntityAndAllItsSubclasses() {
        var registry = new SyncedEntityDataRegistryExtract();
        registry.register(new SyncedClassKey<>(Entity.class, Identifier.parse("test:entity")));
        assertTrue(registry.hasSyncedDataKey(Entity.class));
        assertTrue(registry.hasSyncedDataKey(LivingEntity.class));
        assertTrue(registry.hasSyncedDataKey(Player.class));
        assertTrue(registry.hasSyncedDataKey(OtherEntity.class));
    }

    @Test void hierarchyLookupRejectsUnrelatedEntityTypes() {
        var registry = new SyncedEntityDataRegistryExtract();
        registry.register(SyncedClassKey.LIVING_ENTITY);
        assertTrue(registry.hasSyncedDataKey(Player.class));
        assertFalse(registry.hasSyncedDataKey(OtherEntity.class));
        assertFalse(registry.hasSyncedDataKey(Entity.class));
    }

    @Test void registeringAClassKeyInvalidatesNegativeCachesOnBothSides() {
        var registry = new SyncedEntityDataRegistryExtract();
        net.neoforged.fml.loading.FMLEnvironment.dist = net.neoforged.api.distmarker.Dist.CLIENT;
        assertFalse(registry.hasSyncedDataKey(Player.class));
        net.neoforged.fml.loading.FMLEnvironment.dist = net.neoforged.api.distmarker.Dist.DEDICATED_SERVER;
        assertFalse(registry.hasSyncedDataKey(Player.class));
        registry.register(SyncedClassKey.LIVING_ENTITY);
        assertTrue(registry.hasSyncedDataKey(Player.class));
        net.neoforged.fml.loading.FMLEnvironment.dist = net.neoforged.api.distmarker.Dist.CLIENT;
        assertTrue(registry.hasSyncedDataKey(Player.class));
    }

    @Test void aBrokenSerializerCannotDiscardOtherSavedKeys() {
        IDataSerializer<Integer> broken = new IDataSerializer<>() {
            @Override public void write(FriendlyByteBuf buf, Integer value) { buf.writeVarInt(value); }
            @Override public Integer read(FriendlyByteBuf buf) { return buf.readVarInt(); }
            @Override public Tag write(Integer value) { throw new IllegalStateException("bad serializer"); }
            @Override public Integer read(Tag tag) { return 0; }
        };
        var badKey = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, broken).id("test:broken")
                .defaultValueSupplier(() -> 0).saveToFile().build();
        SyncedEntityData.instance().register(badKey);
        var entity = new LivingEntity();
        holder(entity).set(entity, saved, 12);
        holder(entity).set(entity, badKey, 9);
        Storage output = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.write(holder(entity), output));
        DataHolder restored = DataHolderPersistence.INSTANCE.read(new LivingEntity(), output);
        assertEquals(12, restored.get(saved));
        assertFalse(restored.dataMap.containsKey(badKey));
        assertEquals(1, GunMod.LOGGER.warnings.size());
    }

    @Test void nullSerializedTagDoesNotPoisonAnOtherwiseValidAttachment() {
        IDataSerializer<Integer> broken = new IDataSerializer<>() {
            @Override public void write(FriendlyByteBuf buf, Integer value) { buf.writeVarInt(value); }
            @Override public Integer read(FriendlyByteBuf buf) { return buf.readVarInt(); }
            @Override public Tag write(Integer value) { return null; }
            @Override public Integer read(Tag tag) { return 0; }
        };
        var badKey = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, broken).id("test:null")
                .defaultValueSupplier(() -> 0).saveToFile().build();
        SyncedEntityData.instance().register(badKey);
        var entity = new LivingEntity();
        holder(entity).set(entity, saved, 12);
        holder(entity).set(entity, badKey, 9);
        Storage output = new Storage();
        assertTrue(DataHolderPersistence.INSTANCE.write(holder(entity), output));
        CompoundTag stored = (CompoundTag) output.values.get("data");
        assertEquals(1, stored.getListOrEmpty("DataHolder").size());
        assertEquals(1, GunMod.LOGGER.warnings.size());
    }

    @Test void playerDeathRetainsPersistentKeysButResetsOptedOutKeys() {
        var original = new Player(); var replacement = new Player();
        holder(original).set(original, saved, 12);
        holder(original).set(original, transientKey, 23);
        holder(original).set(original, resetOnDeath, 34);
        SyncedEntityDataEventExtract.onPlayerClone(new PlayerEvent.Clone(replacement, original, true));
        assertEquals(12, holder(replacement).get(saved));
        assertEquals(23, holder(replacement).get(transientKey));
        assertFalse(holder(replacement).dataMap.containsKey(resetOnDeath));
        assertEquals(0, holder(replacement).get(resetOnDeath));
    }
}
