package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** Sent only when the server actually removed at least one loaded round. */
public final class ServerMessageGunUnload implements CustomPacketPayload {
    public static final Type<ServerMessageGunUnload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_gun_unload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerMessageGunUnload> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, message -> message.gunId,
            Identifier.STREAM_CODEC, message -> message.gunDisplayId,
            ServerMessageGunUnload::new);

    public final Identifier gunId;
    public final Identifier gunDisplayId;

    public ServerMessageGunUnload(Identifier gunId, Identifier gunDisplayId) {
        this.gunId = gunId;
        this.gunDisplayId = gunDisplayId;
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerMessageGunUnload message, IPayloadContext context) {
        ICommonPacketListener listener = context.listener();
        context.enqueueWork(() -> ClientPacketBridge.invoke("onGunUnload",
                new Class[]{ServerMessageGunUnload.class, ICommonPacketListener.class}, message, listener));
    }
}
