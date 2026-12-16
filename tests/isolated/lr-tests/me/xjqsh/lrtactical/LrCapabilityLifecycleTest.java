package me.xjqsh.lrtactical;

import me.xjqsh.lrtactical.init.ModCapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Actual ModCapabilities with owner-retaining state objects and an ordered fake event bus. */
class LrCapabilityLifecycleTest {
    @BeforeEach void reset() throws Exception {
        for (String name : new String[]{"SERVER_COOL_DOWNS", "SERVER_COMBAT", "CLIENT_COOL_DOWNS", "CLIENT_COMBAT"}) {
            var field = ModCapabilities.class.getDeclaredField(name);
            field.setAccessible(true);
            ((Map<?, ?>) field.get(null)).clear();
        }
        for (String name : new String[]{"lastClientPlayer", "lastClientLevel"}) {
            var last = ModCapabilities.class.getDeclaredField(name);
            last.setAccessible(true);
            last.set(null, null);
        }
        NeoForge.EVENT_BUS.listeners.clear();
        ModCapabilities.init();
    }

    @Test void logoutDiscardsBothStronglyOwnedServerStatesWithoutTouchingOthers() {
        var leaving = new ServerPlayer();
        var staying = new ServerPlayer();
        var cooldown = ModCapabilities.coolDowns(leaving);
        var combat = ModCapabilities.combatProperties(leaving);
        var otherCooldown = ModCapabilities.coolDowns(staying);
        var otherCombat = ModCapabilities.combatProperties(staying);
        assertSame(leaving, cooldown.owner);
        assertSame(leaving, combat.owner);
        assertEquals(4, NeoForge.EVENT_BUS.listeners.size(), "tick, clone, logout and client entity leave must all be wired");
        NeoForge.EVENT_BUS.fire(2, new PlayerEvent.PlayerLoggedOutEvent(leaving));
        assertNotSame(cooldown, ModCapabilities.coolDowns(leaving));
        assertNotSame(combat, ModCapabilities.combatProperties(leaving));
        assertSame(otherCooldown, ModCapabilities.coolDowns(staying));
        assertSame(otherCombat, ModCapabilities.combatProperties(staying));
    }

    @Test void clientAndServerWithSameNetworkIdTickIndependently() {
        var server = new ServerPlayer();
        var client = new Player();
        client.currentLevel = new Level(true);
        client.entityId = server.entityId;
        var serverCooldown = ModCapabilities.coolDowns(server);
        var clientCooldown = ModCapabilities.coolDowns(client);
        var serverCombat = ModCapabilities.combatProperties(server);
        var clientCombat = ModCapabilities.combatProperties(client);
        assertNotSame(serverCooldown, clientCooldown);
        assertNotSame(serverCombat, clientCombat);
        NeoForge.EVENT_BUS.fire(0, new PlayerTickEvent.Pre(server));
        NeoForge.EVENT_BUS.fire(0, new PlayerTickEvent.Pre(client));
        assertEquals(1, serverCooldown.ticks); assertEquals(1, clientCooldown.ticks);
        assertEquals(1, serverCombat.ticks); assertEquals(1, clientCombat.ticks);
    }

    @Test void cloneRemovesTheOldServerPlayerWithoutErasingReplacementState() {
        var old = new ServerPlayer();
        var replacement = new ServerPlayer();
        // Clone fires during restoreFrom, before the replacement receives the old network ID.
        var cooldown = ModCapabilities.coolDowns(old);
        var combat = ModCapabilities.combatProperties(old);
        var replacementCooldown = ModCapabilities.coolDowns(replacement);
        var replacementCombat = ModCapabilities.combatProperties(replacement);
        NeoForge.EVENT_BUS.fire(1, new PlayerEvent.Clone(replacement, old, true));
        replacement.entityId = old.entityId;
        assertSame(replacementCooldown, ModCapabilities.coolDowns(replacement));
        assertSame(replacementCombat, ModCapabilities.combatProperties(replacement));
        assertNotSame(cooldown, ModCapabilities.coolDowns(old));
        assertNotSame(combat, ModCapabilities.combatProperties(old));
    }

    @Test void clientReplacementClearsClientStatesButNotServerStates() {
        var server = new ServerPlayer();
        var old = new Player(); old.currentLevel = new Level(true); old.entityId = server.entityId;
        var next = new Player(); next.currentLevel = new Level(true); next.entityId = old.entityId;
        var serverCooldown = ModCapabilities.coolDowns(server);
        var serverCombat = ModCapabilities.combatProperties(server);
        ModCapabilities.onClientPlayerTick(old);
        var oldCooldown = ModCapabilities.coolDowns(old);
        var oldCombat = ModCapabilities.combatProperties(old);
        ModCapabilities.onClientPlayerTick(next);
        assertNotSame(oldCooldown, ModCapabilities.coolDowns(next));
        assertNotSame(oldCombat, ModCapabilities.combatProperties(next));
        assertSame(serverCooldown, ModCapabilities.coolDowns(server));
        assertSame(serverCombat, ModCapabilities.combatProperties(server));
        ModCapabilities.onClientPlayerTick(null);
    }

    @Test void remotePlayerLeavingClientLevelDiscardsItsOwnStateOnly() {
        var level = new Level(true);
        var local = new Player(); local.currentLevel = level;
        var remote = new Player(); remote.currentLevel = level;
        var server = new ServerPlayer(); server.entityId = remote.entityId;
        var localCooldown = ModCapabilities.coolDowns(local);
        var localCombat = ModCapabilities.combatProperties(local);
        var remoteCooldown = ModCapabilities.coolDowns(remote);
        var remoteCombat = ModCapabilities.combatProperties(remote);
        var serverCooldown = ModCapabilities.coolDowns(server);
        var serverCombat = ModCapabilities.combatProperties(server);
        NeoForge.EVENT_BUS.fire(3, new EntityLeaveLevelEvent(remote, level));
        assertNotSame(remoteCooldown, ModCapabilities.coolDowns(remote));
        assertNotSame(remoteCombat, ModCapabilities.combatProperties(remote));
        assertSame(localCooldown, ModCapabilities.coolDowns(local));
        assertSame(localCombat, ModCapabilities.combatProperties(local));
        assertSame(serverCooldown, ModCapabilities.coolDowns(server));
        assertSame(serverCombat, ModCapabilities.combatProperties(server));
    }

    @Test void concurrentEqualIdRemotePlayersKeepIndependentStateAndLeaveByIdentity() {
        var level = new Level(true);
        var old = new Player(); old.currentLevel = level;
        var replacement = new Player(); replacement.currentLevel = level; replacement.entityId = old.entityId;
        var oldCooldown = ModCapabilities.coolDowns(old);
        var oldCombat = ModCapabilities.combatProperties(old);
        var nextCooldown = ModCapabilities.coolDowns(replacement);
        var nextCombat = ModCapabilities.combatProperties(replacement);
        assertNotSame(oldCooldown, nextCooldown);
        assertNotSame(oldCombat, nextCombat);
        assertSame(replacement, nextCooldown.owner);
        assertSame(replacement, nextCombat.owner);
        NeoForge.EVENT_BUS.fire(3, new EntityLeaveLevelEvent(old, level));
        assertSame(nextCooldown, ModCapabilities.coolDowns(replacement));
        assertSame(nextCombat, ModCapabilities.combatProperties(replacement));
        assertNotSame(oldCooldown, ModCapabilities.coolDowns(old));
        assertNotSame(oldCombat, ModCapabilities.combatProperties(old));
    }

    @Test void concurrentEqualIdServerPlayersKeepIndependentStateAndLogoutByIdentity() {
        var old = new ServerPlayer();
        var replacement = new ServerPlayer(); replacement.entityId = old.entityId;
        var oldCooldown = ModCapabilities.coolDowns(old);
        var oldCombat = ModCapabilities.combatProperties(old);
        var nextCooldown = ModCapabilities.coolDowns(replacement);
        var nextCombat = ModCapabilities.combatProperties(replacement);
        assertNotSame(oldCooldown, nextCooldown);
        assertNotSame(oldCombat, nextCombat);
        assertSame(replacement, nextCooldown.owner);
        assertSame(replacement, nextCombat.owner);
        NeoForge.EVENT_BUS.fire(2, new PlayerEvent.PlayerLoggedOutEvent(old));
        assertSame(nextCooldown, ModCapabilities.coolDowns(replacement));
        assertSame(nextCombat, ModCapabilities.combatProperties(replacement));
        assertNotSame(oldCooldown, ModCapabilities.coolDowns(old));
        assertNotSame(oldCombat, ModCapabilities.combatProperties(old));
    }

    @Test void replacingLocalPlayerPreservesAlreadyCreatedReplacementState() {
        var level = new Level(true);
        var old = new Player(); old.currentLevel = level;
        var replacement = new Player(); replacement.currentLevel = level; replacement.entityId = old.entityId;
        ModCapabilities.onClientPlayerTick(old);
        var nextCooldown = ModCapabilities.coolDowns(replacement);
        var nextCombat = ModCapabilities.combatProperties(replacement);
        ModCapabilities.onClientPlayerTick(replacement);
        assertSame(nextCooldown, ModCapabilities.coolDowns(replacement));
        assertSame(nextCombat, ModCapabilities.combatProperties(replacement));
    }

    @Test void changingLevelDoesNotErasePlayersAlreadyCreatedInTheNewLevel() {
        var oldLevel = new Level(true);
        var newLevel = new Level(true);
        var oldLocal = new Player(); oldLocal.currentLevel = oldLevel;
        var oldRemote = new Player(); oldRemote.currentLevel = oldLevel;
        var nextLocal = new Player(); nextLocal.currentLevel = newLevel; nextLocal.entityId = oldLocal.entityId;
        var nextRemote = new Player(); nextRemote.currentLevel = newLevel; nextRemote.entityId = oldRemote.entityId;
        ModCapabilities.onClientPlayerTick(oldLocal);
        var oldCooldown = ModCapabilities.coolDowns(oldRemote);
        var oldCombat = ModCapabilities.combatProperties(oldRemote);
        var localCooldown = ModCapabilities.coolDowns(nextLocal);
        var localCombat = ModCapabilities.combatProperties(nextLocal);
        var remoteCooldown = ModCapabilities.coolDowns(nextRemote);
        var remoteCombat = ModCapabilities.combatProperties(nextRemote);
        ModCapabilities.onClientPlayerTick(nextLocal);
        assertSame(localCooldown, ModCapabilities.coolDowns(nextLocal));
        assertSame(localCombat, ModCapabilities.combatProperties(nextLocal));
        assertSame(remoteCooldown, ModCapabilities.coolDowns(nextRemote));
        assertSame(remoteCombat, ModCapabilities.combatProperties(nextRemote));
        assertNotSame(oldCooldown, ModCapabilities.coolDowns(oldRemote));
        assertNotSame(oldCombat, ModCapabilities.combatProperties(oldRemote));
    }

    @Test void lateClientLeaveForOldObjectDoesNotDiscardEqualIdReplacement() {
        var level = new Level(true);
        var old = new Player(); old.currentLevel = level;
        var replacement = new Player(); replacement.currentLevel = level; replacement.entityId = old.entityId;
        ModCapabilities.onClientPlayerTick(old);
        ModCapabilities.coolDowns(old);
        ModCapabilities.combatProperties(old);
        ModCapabilities.onClientPlayerTick(replacement);
        var nextCooldown = ModCapabilities.coolDowns(replacement);
        var nextCombat = ModCapabilities.combatProperties(replacement);
        NeoForge.EVENT_BUS.fire(3, new EntityLeaveLevelEvent(old, level));
        assertSame(nextCooldown, ModCapabilities.coolDowns(replacement));
        assertSame(nextCombat, ModCapabilities.combatProperties(replacement));
    }

    @Test void droppingOrSwitchingClientLevelClearsEvenRemoteStateWithoutLeaveEvents() {
        var level = new Level(true);
        var local = new Player(); local.currentLevel = level;
        var remote = new Player(); remote.currentLevel = level;
        var server = new ServerPlayer(); server.entityId = remote.entityId;
        ModCapabilities.onClientPlayerTick(local);
        var remoteCooldown = ModCapabilities.coolDowns(remote);
        var remoteCombat = ModCapabilities.combatProperties(remote);
        var serverCooldown = ModCapabilities.coolDowns(server);
        var serverCombat = ModCapabilities.combatProperties(server);
        ModCapabilities.onClientPlayerTick(null);
        assertNotSame(remoteCooldown, ModCapabilities.coolDowns(remote));
        assertNotSame(remoteCombat, ModCapabilities.combatProperties(remote));
        assertSame(serverCooldown, ModCapabilities.coolDowns(server));
        assertSame(serverCombat, ModCapabilities.combatProperties(server));

        ModCapabilities.onClientPlayerTick(local);
        remoteCooldown = ModCapabilities.coolDowns(remote);
        remoteCombat = ModCapabilities.combatProperties(remote);
        var newLocal = new Player(); newLocal.currentLevel = new Level(true); newLocal.entityId = local.entityId;
        ModCapabilities.onClientPlayerTick(newLocal);
        assertNotSame(remoteCooldown, ModCapabilities.coolDowns(remote));
        assertNotSame(remoteCombat, ModCapabilities.combatProperties(remote));
        assertSame(serverCooldown, ModCapabilities.coolDowns(server));
        assertSame(serverCombat, ModCapabilities.combatProperties(server));
    }
}
