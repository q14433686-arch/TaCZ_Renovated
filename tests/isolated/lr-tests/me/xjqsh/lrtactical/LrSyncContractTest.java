package me.xjqsh.lrtactical;

import me.xjqsh.lrtactical.init.ModCapabilities;
import me.xjqsh.lrtactical.network.ServerMessageCustomCooldown;
import me.xjqsh.lrtactical.network.ServerMessageSyncLrPack;
import me.xjqsh.lrtactical.resource.CommonAssetsManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Production packet/bridge/client handler against synthetic connections and index managers. */
class LrSyncContractTest {
    private static final class Context implements IPayloadContext {
        private final Connection source; private Runnable queued;
        Context(Connection source) { this.source = source; }
        public Connection connection() { return source; }
        public void enqueueWork(Runnable task) { queued = task; }
        void run() { assertNotNull(queued); queued.run(); }
    }

    private static void connect(Connection connection) {
        var player = new LocalPlayer();
        player.currentLevel = new net.minecraft.world.level.Level(true);
        player.connection = new ClientPacketListener(connection);
        var mc = Minecraft.getInstance();
        mc.player = player;
        mc.level = new ClientLevel();
        CommonAssetsManager.EVENTS.clear();
    }

    private static ServerMessageSyncLrPack message() {
        return new ServerMessageSyncLrPack(Map.of(Identifier.tryParse("pack:a"), "{}"), Map.of(), Map.of());
    }

    @AfterEach void clean() {
        Minecraft.getInstance().player = null;
        Minecraft.getInstance().level = null;
        CommonAssetsManager.EVENTS.clear();
    }

    @Test void remoteSyncRefreshesCreativeAfterApplyingAllThreeIndexes() {
        Connection remote = new Connection(false);
        connect(remote);
        var context = new Context(remote);
        ServerMessageSyncLrPack.handle(message(), context);
        context.run();
        assertEquals(List.of("throwable:1", "melee:0", "consumable:0", "rebuild:true", "rebuild:false", "search"),
                CommonAssetsManager.EVENTS);
    }

    @Test void integratedSyncRefreshesWithoutOverwritingSharedServerIndexes() {
        Connection memory = new Connection(true);
        connect(memory);
        var context = new Context(memory);
        ServerMessageSyncLrPack.handle(message(), context);
        context.run();
        assertEquals(List.of("rebuild:true", "rebuild:false", "search"), CommonAssetsManager.EVENTS);
    }

    @Test void queuedPacketFromOldConnectionCannotMutateOrRefreshNewWorld() {
        Connection old = new Connection(false);
        connect(old);
        var context = new Context(old);
        ServerMessageSyncLrPack.handle(message(), context);
        connect(new Connection(false));
        context.run();
        assertTrue(CommonAssetsManager.EVENTS.isEmpty());
    }

    @Test void creativeRebuildRestoresActualOperatorPermission() {
        Connection memory = new Connection(true);
        connect(memory);
        Minecraft.getInstance().player.gameMaster = true;
        var context = new Context(memory);
        ServerMessageSyncLrPack.handle(message(), context);
        context.run();
        assertEquals(List.of("rebuild:false", "rebuild:true", "search"), CommonAssetsManager.EVENTS);
    }

    @Test void queuedPacketAfterDisconnectDoesNothing() {
        Connection remote = new Connection(false);
        connect(remote);
        var context = new Context(remote);
        ServerMessageSyncLrPack.handle(message(), context);
        Minecraft.getInstance().player = null;
        context.run();
        assertTrue(CommonAssetsManager.EVENTS.isEmpty());
    }

    @Test void closedConnectionCannotApplyPackWhileTheOldPlayerIsStillPresent() {
        Connection remote = new Connection(false);
        connect(remote);
        var context = new Context(remote);
        ServerMessageSyncLrPack.handle(message(), context);
        remote.disconnect();
        context.run();
        assertTrue(CommonAssetsManager.EVENTS.isEmpty());
    }

    @Test void queuedCooldownFromTheOldConnectionCannotChangeTheNewPlayer() {
        Connection old = new Connection(false);
        connect(old);
        var context = new Context(old);
        var id = Identifier.tryParse("pack:cooldown");
        ServerMessageCustomCooldown.handle(new ServerMessageCustomCooldown(id, 25), context);
        connect(new Connection(false));
        context.run();
        assertTrue(ModCapabilities.coolDowns(Minecraft.getInstance().player).values.isEmpty());
    }

    @Test void currentCooldownAppliesAndAZeroDurationRemovesIt() {
        Connection remote = new Connection(false);
        connect(remote);
        var id = Identifier.tryParse("pack:cooldown");
        var add = new Context(remote);
        ServerMessageCustomCooldown.handle(new ServerMessageCustomCooldown(id, 25), add);
        add.run();
        assertEquals(25, ModCapabilities.coolDowns(Minecraft.getInstance().player).values.get(id));
        var remove = new Context(remote);
        ServerMessageCustomCooldown.handle(new ServerMessageCustomCooldown(id, 0), remove);
        remove.run();
        assertTrue(ModCapabilities.coolDowns(Minecraft.getInstance().player).values.isEmpty());
    }
}
