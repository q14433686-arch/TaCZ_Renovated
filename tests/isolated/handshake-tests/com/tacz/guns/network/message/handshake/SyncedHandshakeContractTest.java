package com.tacz.guns.network.message.handshake;

import com.tacz.guns.entity.sync.core.IDataSerializer;
import com.tacz.guns.entity.sync.core.SyncedClassKey;
import com.tacz.guns.entity.sync.core.SyncedDataKey;
import com.tacz.guns.entity.sync.core.SyncedEntityData;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Production handler body and registry; scheduler, connection and payload are substitutes. */
class SyncedHandshakeContractTest {
    private static final IDataSerializer<Integer> INTS = new IDataSerializer<>() {
        @Override public void write(FriendlyByteBuf buf, Integer value) { throw new UnsupportedOperationException(); }
        @Override public Integer read(FriendlyByteBuf buf) { throw new UnsupportedOperationException(); }
        @Override public Tag write(Integer value) { return IntTag.valueOf(value); }
        @Override public Integer read(Tag tag) { return ((IntTag) tag).intValue(); }
    };
    private static final SyncedDataKey<LivingEntity, Integer> KEY =
            SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, INTS).id("handshake_test:known")
                    .defaultValueSupplier(() -> 0).build();
    private static final int WIRE_ID = 137;

    @BeforeAll static void registerKey() { SyncedEntityData.instance().registerDataKey(KEY); }
    @BeforeEach void clearMappings() { assertTrue(SyncedEntityData.instance().updateMappings(Map.of())); }

    private static Map<Identifier, List<Pair<Identifier, Integer>>> validMapping() {
        return Map.of(KEY.classKey().id(), List.of(Pair.of(KEY.id(), WIRE_ID)));
    }

    private static final class Context implements IPayloadContext {
        final Connection connection = new Connection();
        final BlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
        final CountDownLatch enqueued = new CountDownLatch(1);
        volatile int replies;
        volatile boolean mappingVisibleAtReply;
        volatile boolean failReply;
        volatile Throwable guardedTaskFailure;

        @Override public CompletableFuture<Void> enqueueWork(Runnable task) {
            var result = new CompletableFuture<Void>();
            tasks.add(() -> {
                try {
                    task.run();
                    result.complete(null);
                } catch (Throwable error) {
                    // NeoForge's network-thread enqueueWork guards task exceptions in a future.
                    guardedTaskFailure = error;
                    result.completeExceptionally(error);
                }
            });
            enqueued.countDown();
            return result;
        }
        @Override public Connection connection() { return connection; }
        @Override public void reply(Object payload) {
            if (failReply) throw new IllegalStateException("synthetic send failure");
            assertSame(Acknowledge.INSTANCE, payload);
            mappingVisibleAtReply = SyncedEntityData.instance().getKey(WIRE_ID) == KEY;
            replies++;
        }
        void runQueued() throws InterruptedException {
            var task = tasks.poll(2, TimeUnit.SECONDS);
            assertNotNull(task, "handler must enqueue main-thread work");
            task.run();
        }
    }

    private static final class Invocation implements AutoCloseable {
        final Context context;
        final ExecutorService network = Executors.newSingleThreadExecutor(task -> {
            var thread = new Thread(task, "synthetic-network-thread");
            thread.setDaemon(true);
            return thread;
        });
        final Future<?> future;
        Invocation(Context context, Map<Identifier, List<Pair<Identifier, Integer>>> mapping) throws InterruptedException {
            this.context = context;
            future = network.submit(() -> new ServerMessageSyncedEntityDataMappingExtract(mapping).handle(context));
            assertTrue(context.enqueued.await(2, TimeUnit.SECONDS), "handler did not enqueue work");
        }
        void assertReturned() {
            assertDoesNotThrow(() -> future.get(2, TimeUnit.SECONDS),
                    "network handler must not wait for the queued main-thread task");
        }
        @Override public void close() throws InterruptedException {
            var pending = context.tasks.poll();
            if (pending != null) pending.run();
            future.cancel(true);
            network.shutdownNow();
            network.awaitTermination(2, TimeUnit.SECONDS);
        }
    }

    @Test void handlerReturnsWithoutBlockingAndAcknowledgesOnlyAfterMappingsApply() throws Exception {
        var context = new Context();
        try (var invocation = new Invocation(context, validMapping())) {
            invocation.assertReturned();
            assertEquals(0, context.replies);
            assertNull(SyncedEntityData.instance().getKey(WIRE_ID));
            context.runQueued();
            assertEquals(1, context.replies);
            assertTrue(context.mappingVisibleAtReply);
            assertNull(context.connection.disconnectReason);
            assertNull(context.guardedTaskFailure);
        }
    }

    @Test void connectionClosedBeforeDispatchDoesNotChangeMappingsOrReply() throws Exception {
        assertTrue(SyncedEntityData.instance().updateMappings(validMapping()));
        var context = new Context();
        try (var invocation = new Invocation(context, Map.of())) {
            invocation.assertReturned();
            context.connection.connected = false;
            context.runQueued();
            assertSame(KEY, SyncedEntityData.instance().getKey(WIRE_ID));
            assertEquals(0, context.replies);
            assertNull(context.guardedTaskFailure);
        }
    }

    @Test void connectionClosedDuringMappingDoesNotSendAcknowledgement() throws Exception {
        var context = new Context();
        Map<Identifier, List<Pair<Identifier, Integer>>> closeDuringMapping = new AbstractMap<>() {
            @Override public Set<Entry<Identifier, List<Pair<Identifier, Integer>>>> entrySet() {
                context.connection.connected = false;
                return validMapping().entrySet();
            }
        };
        try (var invocation = new Invocation(context, closeDuringMapping)) {
            invocation.assertReturned();
            context.runQueued();
            assertSame(KEY, SyncedEntityData.instance().getKey(WIRE_ID));
            assertEquals(0, context.replies);
            assertNull(context.guardedTaskFailure);
        }
    }

    @Test void unknownKeyDisconnectsWithoutAcknowledgement() throws Exception {
        var context = new Context();
        var unknown = Map.of(KEY.classKey().id(), List.of(Pair.of(Identifier.parse("handshake_test:missing"), WIRE_ID)));
        try (var invocation = new Invocation(context, unknown)) {
            context.runQueued();
            invocation.assertReturned();
            assertNotNull(context.connection.disconnectReason);
            assertEquals(0, context.replies);
            assertNull(context.guardedTaskFailure);
        }
    }

    @Test void duplicateKeyMappingDisconnectsWithoutAcknowledgement() throws Exception {
        var context = new Context();
        var duplicate = Map.of(KEY.classKey().id(), List.of(Pair.of(KEY.id(), WIRE_ID), Pair.of(KEY.id(), WIRE_ID + 1)));
        try (var invocation = new Invocation(context, duplicate)) {
            invocation.assertReturned();
            context.runQueued();
            assertNotNull(context.connection.disconnectReason);
            assertEquals(0, context.replies);
            assertNull(context.guardedTaskFailure);
        }
    }

    @Test void aMappingExceptionCannotStrandTheNetworkThread() throws Exception {
        var context = new Context();
        Map<Identifier, List<Pair<Identifier, Integer>>> broken = new AbstractMap<>() {
            @Override public Set<Entry<Identifier, List<Pair<Identifier, Integer>>>> entrySet() {
                throw new IllegalStateException("synthetic registry failure");
            }
        };
        try (var invocation = new Invocation(context, broken)) {
            context.runQueued();
            invocation.assertReturned();
            assertNotNull(context.connection.disconnectReason);
            assertEquals(0, context.replies);
            assertNull(context.guardedTaskFailure);
        }
    }

    @Test void acknowledgementFailureDisconnectsInsteadOfLeavingConfigurationOpen() throws Exception {
        var context = new Context(); context.failReply = true;
        try (var invocation = new Invocation(context, validMapping())) {
            context.runQueued();
            invocation.assertReturned();
            assertNotNull(context.connection.disconnectReason);
            assertEquals(0, context.replies);
            assertNull(context.guardedTaskFailure);
        }
    }

    @Test void decoderRejectsNegativeMappingCount() {
        var buffer = new FriendlyByteBuf();
        buffer.writeInt(-1);
        assertThrows(IllegalArgumentException.class,
                () -> ServerMessageSyncedEntityDataMappingExtract.decode(buffer));
    }

    @Test void decoderRejectsADeclaredCountImpossibleForRemainingBytes() {
        var buffer = new FriendlyByteBuf();
        buffer.writeInt(Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class,
                () -> ServerMessageSyncedEntityDataMappingExtract.decode(buffer));
    }

    @Test void decoderAcceptsPlausibleMappings() {
        var buffer = new FriendlyByteBuf();
        var classId = Identifier.parse("handshake_test:living");
        var first = Identifier.parse("handshake_test:first");
        var second = Identifier.parse("handshake_test:second");
        buffer.writeInt(2);
        buffer.writeIdentifier(classId);
        buffer.writeIdentifier(first);
        buffer.writeVarInt(7);
        buffer.writeIdentifier(classId);
        buffer.writeIdentifier(second);
        buffer.writeVarInt(128);
        assertEquals(Map.of(classId, List.of(Pair.of(first, 7), Pair.of(second, 128))),
                ServerMessageSyncedEntityDataMappingExtract.decode(buffer).getKeyMap());
        assertEquals(0, buffer.readableBytes());
    }
}
