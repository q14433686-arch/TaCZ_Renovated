package com.tacz.guns.network.message;

import com.tacz.guns.network.ClientPacketBridge;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 仅在服务端确认本次主动卸弹实际减少了枪内弹药后发送给操作者。
 */
public class ServerMessageGunUnload implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ServerMessageGunUnload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tacz", "server_message_gun_unload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerMessageGunUnload> STREAM_CODEC =
            StreamCodec.of((buf, message) -> encode(message, buf), ServerMessageGunUnload::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private final Identifier gunId;
    private final Identifier gunDisplayId;

    public ServerMessageGunUnload(Identifier gunId, Identifier gunDisplayId) {
        this.gunId = gunId;
        this.gunDisplayId = gunDisplayId;
    }

    public static void encode(ServerMessageGunUnload message, RegistryFriendlyByteBuf buf) {
        buf.writeIdentifier(message.gunId);
        buf.writeIdentifier(message.gunDisplayId);
    }

    public static ServerMessageGunUnload decode(RegistryFriendlyByteBuf buf) {
        return new ServerMessageGunUnload(buf.readIdentifier(), buf.readIdentifier());
    }

    public Identifier getGunId() { return gunId; }

    public Identifier getGunDisplayId() { return gunDisplayId; }

    public static void handle(ServerMessageGunUnload message, IPayloadContext context) {
        var listener = context.listener();
        context.enqueueWork(() -> ClientPacketBridge.invoke("onGunUnload",
                new Class[]{ServerMessageGunUnload.class, net.neoforged.neoforge.common.extensions.ICommonPacketListener.class}, message, listener));
    }
}
