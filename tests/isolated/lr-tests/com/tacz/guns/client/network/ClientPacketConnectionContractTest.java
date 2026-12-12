package com.tacz.guns.client.network;

import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import com.tacz.guns.entity.sync.core.DataEntry;
import com.tacz.guns.entity.sync.core.SyncedEntityData;
import com.tacz.guns.network.message.ClientMessageSyncBaseTimestamp;
import com.tacz.guns.network.message.ServerMessageSyncBaseTimestamp;
import com.tacz.guns.network.message.ServerMessageUpdateEntityData;
import com.tacz.guns.util.time.GunTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Extracted production handlers and real reflection bridge, with synthetic client/connection state. */
class ClientPacketConnectionContractTest {
    private static final int ENTITY_ID = 41;
    private static final long ORIGINAL_TIMESTAMP = -1L;
    private static final long CURRENT_TIME = 12345L;

    /** Models NeoForge's network-to-main wrapper and its immediate same-thread enqueueWork. */
    private static final class Context implements IPayloadContext {
        private final Connection source;
        private Runnable queued;
        private boolean onMain;
        private Context(Connection source) { this.source = source; }
        public Connection connection() { return source; }
        public void enqueueWork(Runnable task) {
            if (onMain) task.run();
            else {
                assertNull(queued, "Only the wrapper should be queued in this fixture");
                queued = task;
            }
        }
        void runQueued() {
            assertNotNull(queued);
            var task = queued;
            queued = null;
            onMain = true;
            try { task.run(); } finally { onMain = false; }
        }
    }

    private static Entity connect(Connection connection) {
        var player = new LocalPlayer();
        player.connection = new ClientPacketListener(connection);
        var level = new ClientLevel();
        var entity = new Entity();
        level.addEntity(ENTITY_ID, entity);
        Minecraft.getInstance().player = player;
        Minecraft.getInstance().level = level;
        return entity;
    }

    private static Context queueUpdate(Connection source) {
        var context = new Context(source);
        var message = new ServerMessageUpdateEntityData(ENTITY_ID, List.of(new DataEntry("key", "value")));
        context.enqueueWork(() -> ServerMessageUpdateEntityData.handle(message, context));
        return context;
    }

    private static Context queueTimestamp(Connection source) {
        var context = new Context(source);
        context.enqueueWork(() -> ServerMessageSyncBaseTimestamp.handle(ServerMessageSyncBaseTimestamp.INSTANCE, context));
        return context;
    }

    @BeforeEach void prepare() {
        FMLEnvironment.dist = Dist.CLIENT;
        GunTime.current = CURRENT_TIME;
        LocalPlayerDataHolder.clientBaseTimestamp = ORIGINAL_TIMESTAMP;
        ClientPacketDistributor.sent.clear();
        SyncedEntityData.instance().updates.clear();
    }

    @AfterEach void cleanup() {
        Minecraft.getInstance().player = null;
        Minecraft.getInstance().level = null;
        ClientPacketDistributor.sent.clear();
        SyncedEntityData.instance().updates.clear();
    }

    @Test void currentEntityUpdateAppliesToTheCurrentWorld() {
        var connection = new Connection(false);
        var entity = connect(connection);
        queueUpdate(connection).runQueued();
        assertEquals(List.of(new SyncedEntityData.Update(entity, "key", "value")), SyncedEntityData.instance().updates);
    }

    @Test void oldOpenConnectionCannotApplyItsEntityUpdateToTheNewWorld() {
        var old = new Connection(false);
        connect(old);
        var queued = queueUpdate(old);
        connect(new Connection(false)); // same entity ID, different world; old channel is still open
        queued.runQueued();
        assertTrue(SyncedEntityData.instance().updates.isEmpty());
    }

    @Test void closedConnectionCannotApplyItsEntityUpdateEvenBeforePlayerCleanup() {
        var connection = new Connection(false);
        connect(connection);
        var queued = queueUpdate(connection);
        connection.disconnect();
        queued.runQueued();
        assertTrue(SyncedEntityData.instance().updates.isEmpty());
    }

    @Test void entityUpdateWithoutCurrentPlayerCannotApplyToALingeringLevel() {
        var connection = new Connection(false);
        connect(connection);
        var queued = queueUpdate(connection);
        Minecraft.getInstance().player = null;
        queued.runQueued();
        assertTrue(SyncedEntityData.instance().updates.isEmpty());
    }

    @Test void currentTimestampUpdatesAndRepliesOnce() {
        var connection = new Connection(false);
        connect(connection);
        queueTimestamp(connection).runQueued();
        assertEquals(CURRENT_TIME, LocalPlayerDataHolder.clientBaseTimestamp);
        assertEquals(List.of(ClientMessageSyncBaseTimestamp.INSTANCE), ClientPacketDistributor.sent);
    }

    @Test void oldOpenConnectionCannotChangeTimestampOrReplyOnNewConnection() {
        var old = new Connection(false);
        connect(old);
        var queued = queueTimestamp(old);
        connect(new Connection(false));
        queued.runQueued();
        assertAll(
                () -> assertEquals(ORIGINAL_TIMESTAMP, LocalPlayerDataHolder.clientBaseTimestamp),
                () -> assertTrue(ClientPacketDistributor.sent.isEmpty()));
    }

    @Test void closedConnectionCannotChangeTimestampOrReplyBeforePlayerCleanup() {
        var connection = new Connection(false);
        connect(connection);
        var queued = queueTimestamp(connection);
        connection.disconnect();
        queued.runQueued();
        assertAll(
                () -> assertEquals(ORIGINAL_TIMESTAMP, LocalPlayerDataHolder.clientBaseTimestamp),
                () -> assertTrue(ClientPacketDistributor.sent.isEmpty()));
    }

    @Test void timestampWithoutCurrentPlayerDoesNothing() {
        var connection = new Connection(false);
        connect(connection);
        var queued = queueTimestamp(connection);
        Minecraft.getInstance().player = null;
        queued.runQueued();
        assertAll(
                () -> assertEquals(ORIGINAL_TIMESTAMP, LocalPlayerDataHolder.clientBaseTimestamp),
                () -> assertTrue(ClientPacketDistributor.sent.isEmpty()));
    }

    @Test void timestampQueuedBeforePlayerCreationCanApplyAfterLogin() {
        var connection = new Connection(false);
        Minecraft.getInstance().player = null;
        Minecraft.getInstance().level = null;
        var queued = queueTimestamp(connection);
        connect(connection);
        queued.runQueued();
        assertEquals(CURRENT_TIME, LocalPlayerDataHolder.clientBaseTimestamp);
        assertEquals(List.of(ClientMessageSyncBaseTimestamp.INSTANCE), ClientPacketDistributor.sent);
    }
}
