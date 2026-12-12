package me.xjqsh.lrtactical;

import com.tacz.guns.entity.sync.core.DataHolderCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual provider with ID-equal fake entities; the MapMaker stand-in is identity-only, not weak. */
class SyncedDataHolderIdentityTest {
    @Test void equalNetworkIdsOnOppositeSidesHaveIndependentProviders() {
        var server = new ServerPlayer();
        var client = new Player(); client.currentLevel = new Level(true); client.entityId = server.entityId;
        assertEquals(server, client, "the entity fixture models network-ID equality");
        var serverProvider = DataHolderCapabilityProvider.get(server);
        var clientProvider = DataHolderCapabilityProvider.get(client);
        assertNotSame(serverProvider, clientProvider);
        assertNotSame(serverProvider.getDataHolder().orElseThrow(), clientProvider.getDataHolder().orElseThrow());
        DataHolderCapabilityProvider.remove(client);
        assertTrue(DataHolderCapabilityProvider.maybeGet(client).isEmpty());
        assertSame(serverProvider, DataHolderCapabilityProvider.maybeGet(server).orElseThrow());
        DataHolderCapabilityProvider.remove(server);
    }

    @Test void equalIdRespawnObjectsRetainIndependentProviders() {
        var old = new ServerPlayer();
        var replacement = new ServerPlayer(); replacement.entityId = old.entityId;
        assertEquals(old, replacement);
        var oldProvider = DataHolderCapabilityProvider.get(old);
        var newProvider = DataHolderCapabilityProvider.get(replacement);
        assertNotSame(oldProvider, newProvider);
        DataHolderCapabilityProvider.remove(old);
        assertTrue(DataHolderCapabilityProvider.maybeGet(old).isEmpty());
        assertSame(newProvider, DataHolderCapabilityProvider.maybeGet(replacement).orElseThrow());
        DataHolderCapabilityProvider.remove(replacement);
    }
}
