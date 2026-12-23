package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/**
 * 仅在服务端确认本次主动卸弹实际减少了枪内弹药后发送给操作者。
 */
public class ServerMessageGunUnload implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ServerMessageGunUnload> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_message_gun_unload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerMessageGunUnload> STREAM_CODEC = StreamCodec.of(
        (buf, message) -> {
            Identifier.STREAM_CODEC.encode(buf, message.gunId);
            Identifier.STREAM_CODEC.encode(buf, message.gunDisplayId);
        },
        buf -> new ServerMessageGunUnload(Identifier.STREAM_CODEC.decode(buf), Identifier.STREAM_CODEC.decode(buf)));

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public final Identifier gunId;
    public final Identifier gunDisplayId;

    public ServerMessageGunUnload(Identifier gunId, Identifier gunDisplayId) {
        this.gunId = gunId;
        this.gunDisplayId = gunDisplayId;
    }

    public static void handle(ServerMessageGunUnload message, IPayloadContext context) {
        context.enqueueWork(() -> ClientPacketBridge.invoke("onGunUnload",
            new Class[]{ServerMessageGunUnload.class}, message));
    }
}
