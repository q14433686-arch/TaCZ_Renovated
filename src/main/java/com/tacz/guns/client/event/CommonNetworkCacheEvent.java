package com.tacz.guns.client.event;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import com.tacz.guns.client.resource.ClientIndexManager;
import com.tacz.guns.client.network.ClientPacketHandlers;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.network.CommonNetworkCache;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** Clears client-side synchronized pack state whenever the client leaves a world. */
public final class CommonNetworkCacheEvent {
    private CommonNetworkCacheEvent() {
    }

    public static void onClientPlayerLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        // 1.2.0：断开时丢弃未完成的分片同步（姊妹线 clearDisconnected 的第一步）。
        ClientPacketHandlers.clearPendingGunPackSync();
        // An integrated server shares the static CommonAssetsManager instance with the
        // client, so do not clear that server-owned instance while it is still shutting
        // down. The client network cache must nevertheless be cleared on memory
        // connections; otherwise the next world in the same JVM can reuse the previous
        // world's gun state and recipe/index data.
        if (event.getConnection() != null && !event.getConnection().isMemoryConnection()) {
            CommonAssetsManager.clearInstance();
        }
        CommonNetworkCache.INSTANCE.clear();
        ClientIndexManager.clear();
        // Drop any coalesced recipe-viewer refresh that never got to run in that world.
        com.tacz.guns.client.compat.RecipeViewerReloadBridge.clear();
        // Reset the static base timestamp so a stale value from a previous world does
        // not corrupt the first shoot packet sent after joining the next world.
        LocalPlayerDataHolder.clientBaseTimestamp = -1L;
    }
}
