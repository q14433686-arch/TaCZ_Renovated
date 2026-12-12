package com.tacz.guns.network.message.handshake;

import com.tacz.guns.entity.sync.core.Serializers;
import com.tacz.guns.entity.sync.core.SyncedClassKey;
import com.tacz.guns.entity.sync.core.SyncedDataKey;
import com.tacz.guns.entity.sync.core.SyncedEntityData;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2ReferenceOpenHashMap;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Real handler/registry and NeoForge interface, with a fake scheduler and connection. */
@ExtendWith(EphemeralTestServerProvider.class)
class SyncedHandshakeTest {
    private static final class RecordingConnection extends Connection {
        Component reason;
        boolean connected = true;
        RecordingConnection() { super(PacketFlow.CLIENTBOUND); }
        @Override public boolean isConnected() { return connected; }
        @Override public void disconnect(Component reason) { this.reason = reason; this.connected = false; }
    }

    private static final class Context {
        final RecordingConnection connection = new RecordingConnection();
        final BlockingQueue<Runnable> work = new LinkedBlockingQueue<>();
        final CountDownLatch queued = new CountDownLatch(1);
        int replies;
        Object lastReply;
        final IPayloadContext proxy = (IPayloadContext) Proxy.newProxyInstance(
                IPayloadContext.class.getClassLoader(), new Class<?>[]{IPayloadContext.class}, (ignored, method, args) -> {
                    switch (method.getName()) {
                        case "enqueueWork" -> {
                            if (!(args[0] instanceof Runnable task)) throw new AssertionError("unexpected supplier task");
                            var future = new CompletableFuture<Void>();
                            work.add(() -> {
                                try {
                                    task.run();
                                    future.complete(null);
                                } catch (Throwable error) {
                                    future.completeExceptionally(error);
                                }
                            });
                            queued.countDown();
                            return future;
                        }
                        case "connection" -> { return connection; }
                        case "reply" -> { replies++; lastReply = args[0]; return null; }
                        default -> throw new AssertionError("unexpected context call: " + method.getName());
                    }
                });
    }

    private static void submitAndVerifyReturn(ExecutorService network, Context context,
                                               ServerMessageSyncedEntityDataMapping message) throws Exception {
        var future = network.submit(() -> message.handle(context.proxy));
        try {
            assertTrue(context.queued.await(2, TimeUnit.SECONDS));
            assertDoesNotThrow(() -> future.get(2, TimeUnit.SECONDS), "network handler must not wait for main work");
        } finally {
            if (!future.isDone()) {
                var pending = context.work.poll();
                if (pending != null) pending.run();
                future.cancel(true);
            }
        }
    }

    @Test void realDecoderRejectsNegativeAndImpossibleCounts(MinecraftServer server) {
        assertNotNull(server.registryAccess());
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeInt(-1);
            assertThrows(IllegalArgumentException.class, () -> ServerMessageSyncedEntityDataMapping.decode(buffer));
            buffer.clear();
            buffer.writeInt(Integer.MAX_VALUE);
            assertThrows(IllegalArgumentException.class, () -> ServerMessageSyncedEntityDataMapping.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test void realDecoderAcceptsAValidMapping(MinecraftServer server) {
        assertNotNull(server.registryAccess());
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var classId = Identifier.parse("tacz_handshake_test:living");
            var first = Identifier.parse("tacz_handshake_test:first");
            var second = Identifier.parse("tacz_handshake_test:second");
            buffer.writeInt(2);
            buffer.writeIdentifier(classId);
            buffer.writeIdentifier(first);
            buffer.writeVarInt(7);
            buffer.writeIdentifier(classId);
            buffer.writeIdentifier(second);
            buffer.writeVarInt(128);
            assertEquals(Map.of(classId, List.of(Pair.of(first, 7), Pair.of(second, 128))),
                    ServerMessageSyncedEntityDataMapping.decode(buffer).getKeyMap());
            assertEquals(0, buffer.readableBytes());
            buffer.clear();
            buffer.writeInt(0);
            assertTrue(ServerMessageSyncedEntityDataMapping.decode(buffer).getKeyMap().isEmpty());
        } finally {
            buffer.release();
        }
    }

    @Test void realHandlerRepliesAfterQueuedWorkAndRejectsUnknownKeys(MinecraftServer server) throws Exception {
        assertNotNull(server.registryAccess());
        var registry = SyncedEntityData.instance();
        var field = SyncedEntityData.class.getDeclaredField("syncedIdToKey");
        field.setAccessible(true);
        var originalMappings = field.get(registry);
        var network = Executors.newSingleThreadExecutor(task -> {
            var thread = new Thread(task, "test-network-thread");
            thread.setDaemon(true);
            return thread;
        });
        try {
            var success = new Context();
            submitAndVerifyReturn(network, success, new ServerMessageSyncedEntityDataMapping());
            assertEquals(0, success.replies);
            success.work.remove().run();
            assertEquals(1, success.replies);
            assertSame(Acknowledge.INSTANCE, success.lastReply);
            assertNull(success.connection.reason);

            var unknown = new Context();
            var message = new ServerMessageSyncedEntityDataMapping();
            message.keyMap.put(Identifier.parse("tacz_handshake_test:missing_class"),
                    List.of(Pair.of(Identifier.parse("tacz_handshake_test:missing_key"), 31)));
            submitAndVerifyReturn(network, unknown, message);
            unknown.work.remove().run();
            assertNotNull(unknown.connection.reason);
            assertEquals(0, unknown.replies);

            // The queued task may run after the originating channel closed. It must not
            // clear the mappings now in use by a later connection.
            var marker = SyncedDataKey.builder(SyncedClassKey.LIVING_ENTITY, Serializers.INTEGER)
                    .id("tacz_handshake_test:marker").defaultValueSupplier(() -> 0).build();
            int markerId = Integer.MAX_VALUE;
            var laterMappings = new Int2ReferenceOpenHashMap<SyncedDataKey<?, ?>>();
            laterMappings.put(markerId, marker);
            field.set(registry, laterMappings);
            var disconnected = new Context();
            submitAndVerifyReturn(network, disconnected, new ServerMessageSyncedEntityDataMapping());
            disconnected.connection.connected = false;
            disconnected.work.remove().run();
            assertSame(marker, registry.getKey(markerId));
            assertEquals(0, disconnected.replies);
        } finally {
            network.shutdownNow();
            network.awaitTermination(2, TimeUnit.SECONDS);
            field.set(registry, originalMappings);
        }
    }
}
