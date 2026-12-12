package com.tacz.guns.entity.sync.core;

import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;

import java.util.AbstractList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Actual registry, holder and persistence code with fastutil/NeoForge/NBT substitutes. */
class SyncedKeyRegistryContractTest {
    private static final IDataSerializer<Integer> INTS = new IDataSerializer<>() {
        @Override public void write(FriendlyByteBuf buf, Integer value) { buf.writeVarInt(value); }
        @Override public Integer read(FriendlyByteBuf buf) { return buf.readVarInt(); }
        @Override public Tag write(Integer value) { return IntTag.valueOf(value); }
        @Override public Integer read(Tag tag) { return ((IntTag) tag).intValue(); }
    };

    private static SyncedEntityData freshRegistry() throws ReflectiveOperationException {
        var constructor = SyncedEntityData.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static SyncedClassKey<LivingEntity> living(String id) {
        return new SyncedClassKey<>(LivingEntity.class, Identifier.parse(id));
    }

    private static <E extends Entity> SyncedDataKey<E, Integer> key(SyncedClassKey<E> type, String id) {
        return SyncedDataKey.builder(type, INTS).id(id).defaultValueSupplier(() -> 0).saveToFile().build();
    }

    @Test void distinctInstancesForTheSameClassIdBothResolve() throws Exception {
        var registry = freshRegistry();
        var firstType = living("test:living");
        var secondType = living("test:living");
        assertNotSame(firstType, secondType);
        var a = key(firstType, "test:a");
        var b = key(secondType, "test:b");
        registry.registerDataKey(a);
        registry.registerDataKey(b);
        var registered = registry.getClassKey(firstType.id());
        assertNotNull(registered);
        assertSame(a, registry.getKey(registered, a.id()));
        assertSame(b, registry.getKey(registered, b.id()));
        assertSame(a, registry.getKey(secondType, a.id()));
        assertSame(b, registry.getKey(firstType, b.id()));
    }

    @Test void separateClassIdsCanAddressTheSameEntityClass() throws Exception {
        var registry = freshRegistry();
        var firstType = living("test:first");
        var secondType = living("test:second");
        assertEquals(firstType, secondType, "class-key equality is based on the entity class");
        var a = key(firstType, "test:value");
        var b = key(secondType, "test:value");
        registry.registerDataKey(a);
        registry.registerDataKey(b);
        assertNotNull(registry.getClassKey(firstType.id()));
        assertNotNull(registry.getClassKey(secondType.id()));
        assertSame(a, registry.getKey(registry.getClassKey(firstType.id()), a.id()));
        assertSame(b, registry.getKey(registry.getClassKey(secondType.id()), b.id()));
    }

    @Test void aClassIdCannotBeReusedForADifferentEntityClass() throws Exception {
        var registry = freshRegistry();
        var originalType = living("test:class");
        var otherType = new SyncedClassKey<>(Entity.class, originalType.id());
        var a = key(originalType, "test:a");
        var b = key(otherType, "test:b");
        registry.registerDataKey(a);
        assertThrows(IllegalArgumentException.class, () -> registry.registerDataKey(b));
        assertSame(originalType, registry.getClassKey(originalType.id()));
        assertSame(a, registry.getKey(originalType, a.id()));
        assertEquals(1, registry.getKeys().size(), "a failed registration must not leak a key");
        assertNull(registry.getKey(originalType, b.id()));
    }

    @Test void serverMappingsResolveKeysRegisteredWithDifferentClassKeyInstances() throws Exception {
        var registry = freshRegistry();
        var a = key(living("test:living"), "test:a");
        var b = key(living("test:living"), "test:b");
        var c = key(living("test:other"), "test:a");
        registry.registerDataKey(a);
        registry.registerDataKey(b);
        registry.registerDataKey(c);
        assertTrue(registry.updateMappings(Map.of(
                a.classKey().id(), List.of(Pair.of(a.id(), 5), Pair.of(b.id(), 8)),
                c.classKey().id(), List.of(Pair.of(c.id(), 9)))));
        assertSame(a, registry.getKey(5));
        assertSame(b, registry.getKey(8));
        assertSame(c, registry.getKey(9));
    }

    private record MappingFixture(SyncedEntityData registry, SyncedDataKey<LivingEntity, Integer> a,
                                  SyncedDataKey<LivingEntity, Integer> b) { }

    private static MappingFixture mappedRegistry() throws Exception {
        var registry = freshRegistry();
        var a = key(living("test:mapping"), "test:a");
        var b = key(living("test:mapping"), "test:b");
        registry.registerDataKey(a);
        registry.registerDataKey(b);
        assertTrue(registry.updateMappings(Map.of(a.classKey().id(),
                List.of(Pair.of(a.id(), 5), Pair.of(b.id(), 6)))));
        return new MappingFixture(registry, a, b);
    }

    private static void assertRejectedWithoutReplacingMappings(MappingFixture fixture,
            List<Pair<Identifier, Integer>> mappings) {
        assertFalse(fixture.registry().updateMappings(Map.of(fixture.a().classKey().id(), mappings)));
        assertSame(fixture.a(), fixture.registry().getKey(5));
        assertSame(fixture.b(), fixture.registry().getKey(6));
        assertNull(fixture.registry().getKey(7));
        assertNull(fixture.registry().getKey(8));
    }

    @Test void unknownKeyCannotPartiallyReplaceAnExistingMapping() throws Exception {
        var fixture = mappedRegistry();
        assertRejectedWithoutReplacingMappings(fixture, List.of(
                Pair.of(fixture.a().id(), 7), Pair.of(Identifier.parse("test:missing"), 8)));
    }

    @Test void iterationFailureCannotPartiallyReplaceAnExistingMapping() throws Exception {
        var fixture = mappedRegistry();
        var broken = new AbstractList<Pair<Identifier, Integer>>() {
            @Override public int size() { return 2; }
            @Override public Pair<Identifier, Integer> get(int index) {
                if (index == 0) return Pair.of(fixture.a().id(), 7);
                throw new IllegalStateException("synthetic iteration failure");
            }
        };
        assertThrows(IllegalStateException.class,
                () -> fixture.registry().updateMappings(Map.of(fixture.a().classKey().id(), broken)));
        assertSame(fixture.a(), fixture.registry().getKey(5));
        assertSame(fixture.b(), fixture.registry().getKey(6));
        assertNull(fixture.registry().getKey(7));
    }

    @Test void duplicateWireIdCannotMapTwoKeys() throws Exception {
        var fixture = mappedRegistry();
        assertRejectedWithoutReplacingMappings(fixture, List.of(
                Pair.of(fixture.a().id(), 7), Pair.of(fixture.b().id(), 7)));
    }

    @Test void oneKeyCannotAppearUnderTwoWireIds() throws Exception {
        var fixture = mappedRegistry();
        assertRejectedWithoutReplacingMappings(fixture, List.of(
                Pair.of(fixture.a().id(), 7), Pair.of(fixture.a().id(), 8)));
    }

    @Test void negativeWireIdIsRejectedWithoutReplacingMappings() throws Exception {
        var fixture = mappedRegistry();
        assertRejectedWithoutReplacingMappings(fixture, List.of(Pair.of(fixture.a().id(), -1)));
    }

    @Test void registrationDoesNotMutateAnEarlierPublishedMapping() throws Exception {
        var registry = freshRegistry();
        var a = key(living("test:registration"), "test:a");
        var b = key(living("test:registration"), "test:b");
        registry.registerDataKey(a);
        var field = SyncedEntityData.class.getDeclaredField("syncedIdToKey");
        field.setAccessible(true);
        var earlier = (Map<?, ?>) field.get(registry);
        registry.registerDataKey(b);
        assertNotSame(earlier, field.get(registry));
        assertEquals(1, earlier.size());
        assertSame(a, earlier.get(0));
        assertNull(earlier.get(1));
        assertSame(b, registry.getKey(1));
    }

    @Test void readersSeeThePreviousMappingUntilTheNewOneIsComplete() throws Exception {
        var fixture = mappedRegistry();
        var paused = new CountDownLatch(1);
        var resume = new CountDownLatch(1);
        var values = List.of(Pair.of(fixture.a().id(), 7), Pair.of(fixture.b().id(), 8));
        var slow = new AbstractList<Pair<Identifier, Integer>>() {
            @Override public int size() { return values.size(); }
            @Override public Pair<Identifier, Integer> get(int index) {
                if (index == 1) {
                    paused.countDown();
                    try {
                        if (!resume.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("test timed out");
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(ex);
                    }
                }
                return values.get(index);
            }
        };
        var executor = Executors.newSingleThreadExecutor(task -> {
            var thread = new Thread(task, "synthetic-mapping-thread");
            thread.setDaemon(true);
            return thread;
        });
        var result = executor.submit(() -> fixture.registry().updateMappings(Map.of(fixture.a().classKey().id(), slow)));
        try {
            assertTrue(paused.await(2, TimeUnit.SECONDS));
            assertSame(fixture.a(), fixture.registry().getKey(5));
            assertSame(fixture.b(), fixture.registry().getKey(6));
            assertNull(fixture.registry().getKey(7));
            assertNull(fixture.registry().getKey(8));
        } finally {
            resume.countDown();
            executor.shutdown();
            assertTrue(executor.awaitTermination(2, TimeUnit.SECONDS));
        }
        assertTrue(result.get(2, TimeUnit.SECONDS));
        assertNull(fixture.registry().getKey(5));
        assertNull(fixture.registry().getKey(6));
        assertSame(fixture.a(), fixture.registry().getKey(7));
        assertSame(fixture.b(), fixture.registry().getKey(8));
    }

    @Test void bothDistinctClassIdsRoundTripThroughTheAttachmentFormat() throws Exception {
        var registry = freshRegistry();
        var a = key(living("test:first"), "test:value");
        var b = key(living("test:second"), "test:value");
        registry.registerDataKey(a);
        registry.registerDataKey(b);
        var entity = new LivingEntity();
        var original = new DataHolder();
        original.set(entity, a, 11);
        original.set(entity, b, 22);
        var tag = DataHolderPersistence.writeTag(original);
        var restored = DataHolderPersistence.readTag(tag, LivingEntity.class, (classId, dataId) -> {
            var classKey = registry.getClassKey(classId);
            return classKey == null ? null : registry.getKey(classKey, dataId);
        });
        assertEquals(11, restored.get(a));
        assertEquals(22, restored.get(b));
    }

    @Test void duplicateClassAndDataIdRemainsRejected() throws Exception {
        var registry = freshRegistry();
        var a = key(living("test:living"), "test:value");
        var b = key(living("test:living"), "test:value");
        registry.registerDataKey(a);
        assertThrows(IllegalArgumentException.class, () -> registry.registerDataKey(b));
    }

    @Test void matchingClassIdWithTheWrongEntityTypeCannotResolveAKey() throws Exception {
        var registry = freshRegistry();
        var a = key(living("test:living"), "test:value");
        registry.registerDataKey(a);
        var wrongType = new SyncedClassKey<>(Entity.class, a.classKey().id());
        assertNull(registry.getKey(wrongType, a.id()));
    }

    @Test void unregisteredEqualDataKeyCannotSilentlyBecomeWireIdZero() throws Exception {
        var registry = freshRegistry();
        var first = key(living("test:living"), "test:first");
        var registered = key(living("test:living"), "test:second");
        var alias = key(living("test:living"), "test:second");
        registry.registerDataKey(first);
        registry.registerDataKey(registered);
        assertEquals(registered, alias);
        assertNotSame(registered, alias);
        assertEquals(0, registry.getInternalId(first));
        assertEquals(1, registry.getInternalId(registered));
        assertThrows(IllegalArgumentException.class, () -> registry.getInternalId(alias));
    }

    @Test void unregisteredEqualDataKeyCannotEnterAHoldersEntries() throws Exception {
        var registry = freshRegistry();
        var registered = key(living("test:living"), "test:value");
        var alias = key(living("test:living"), "test:value");
        registry.registerDataKey(registered);
        var entity = new LivingEntity();
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> registry.set(entity, alias, 99)),
                () -> assertThrows(IllegalArgumentException.class, () -> registry.get(entity, alias)));
        registry.set(entity, registered, 4);
        assertEquals(4, registry.get(entity, registered));
    }
}
