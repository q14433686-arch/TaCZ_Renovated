package com.tacz.guns.client.event;

import com.tacz.guns.client.compat.RecipeViewerReloadBridge;
import com.tacz.guns.client.resource.ClientIndexManager;
import com.tacz.guns.network.message.ServerMessageSyncGunPackPart;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.network.CommonNetworkCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public class CommonNetworkCacheEvent {
    /** Retire teardown tasks discarded by a previous voluntary disconnect, before any pack
     * snapshot. Initial tags may already have arrived in CONFIGURATION, so immediately
     * bind the new PLAY listener's registry owners after retiring the old cache. */
    public static void onConnectionInit(ClientPacketListener handler, Minecraft client) {
        onLocalLogout(handler.getConnection());
        com.tacz.guns.util.ItemNbtUtils.updateRegistries(handler.registryAccess(), true);
    }

    /** Transport close (possibly off-thread). Never clear the snapshot of a newer server. */
    public static void onDisconnect(ClientPacketListener handler, Minecraft client) {
        // Packet application, viewer state and the chunk receiver are game-thread owned.
        client.execute(() -> {
            var current = client.getConnection();
            if (current == null || current == handler) onLocalLogout(handler.getConnection());
        });
    }

    /** Also called synchronously from both native client-level teardown paths. A voluntary
     * disconnect may discard queued client tasks; it must still retire the departing remote
     * server's indexes. A memory connection shares CommonAssetsManager with its server. */
    public static void onLocalLogout(net.minecraft.network.Connection connection) {
        if (connection == null) return;
        com.tacz.guns.util.ItemNbtUtils.clearRegistries(true);
        com.tacz.guns.client.network.ClientPacketHandlers.clearPendingSync();
        RecipeViewerReloadBridge.clear();
        if (connection.isMemoryConnection()) {
            return;
        }
        CommonAssetsManager.clearInstance();
        CommonNetworkCache.INSTANCE.clear();
        ClientIndexManager.clear();
    }

    public static void clearClientCaches() {
        com.tacz.guns.util.ItemNbtUtils.clearRegistries(true);
        com.tacz.guns.client.network.ClientPacketHandlers.clearPendingSync();
    }

    public static void onClientPlayerLoggingOut(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        var mc = Minecraft.getInstance();
        var listener = mc.getConnection();
        onLocalLogout(listener == null ? null : listener.getConnection());
    }
}
