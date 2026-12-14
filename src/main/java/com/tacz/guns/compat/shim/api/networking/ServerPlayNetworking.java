package com.tacz.guns.compat.shim.api.networking;

import com.tacz.guns.network.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 26.2 的服务端发包入口；实际实现走本仓 {@link NetworkHandler}。 */
public final class ServerPlayNetworking {
    private ServerPlayNetworking() {
    }

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        NetworkHandler.sendToClientPlayer(payload, player);
    }
}
