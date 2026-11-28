package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.ClientPacketBridge;
import com.tacz.guns.resource.network.GunPackSync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A new optional NeoForge-only channel; the established legacy payload is unchanged. */
public record ServerMessageSyncGunPackPart(GunPackSync.Part part) implements CustomPacketPayload {
    public static final Type<ServerMessageSyncGunPackPart> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_sync_gun_pack_part_v1"));
    public static final StreamCodec<FriendlyByteBuf, ServerMessageSyncGunPackPart> STREAM_CODEC = StreamCodec.ofMember(
            ServerMessageSyncGunPackPart::write, buf -> new ServerMessageSyncGunPackPart(new GunPackSync.Part(
                    buf.readUUID(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readByteArray(GunPackSync.CHUNK_SIZE))));

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(part.transferId());
        buf.writeVarInt(part.index());
        buf.writeVarInt(part.compressedSize());
        buf.writeVarInt(part.uncompressedSize());
        buf.writeByteArray(part.data());
    }

    @Override public Type<ServerMessageSyncGunPackPart> type() { return TYPE; }

    public static void handle(ServerMessageSyncGunPackPart message, IPayloadContext context) {
        ICommonPacketListener listener = context.listener();
        context.enqueueWork(() -> ClientPacketBridge.invoke("onSyncGunPackPart",
                new Class[]{ServerMessageSyncGunPackPart.class, ICommonPacketListener.class}, message, listener));
    }
}
