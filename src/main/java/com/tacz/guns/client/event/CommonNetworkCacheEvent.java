package com.tacz.guns.client.event;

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
        // Discard any partial chunked gun-pack snapshot from the departing connection.
        ClientPacketHandlers.clearPendingGunPackSync();
        // 1.2.0 批4：丢弃配方查看器待刷新标记。
        com.tacz.guns.client.compat.RecipeViewerReloadBridge.clear();
    }
}
