package com.tacz.guns.client.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 客户端网络小工具（Fabric {@code ClientPlayNetworking} 的 NeoForge 等价物）。 */
public final class ClientNetworkCompat {
    private ClientNetworkCompat() {
    }

    /**
     * 等价于姊妹线的 {@code ClientNetworkCompat.canSend(type)}：服务端是否协商过这个载荷通道。
     * NeoForge 侧用 {@code ICommonPacketListener#hasChannel}（未协商时发过去会被对端拒收）。
     */
    public static boolean canSend(CustomPacketPayload.Type<?> type) {
        ClientPacketListener handler = Minecraft.getInstance().getConnection();
        return handler != null && handler.hasChannel(type);
    }
}
