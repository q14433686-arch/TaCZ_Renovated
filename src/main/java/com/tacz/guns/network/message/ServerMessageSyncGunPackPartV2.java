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

/**
 * Negotiated gun-pack channel carrying the extended 1.2 schema.
 *
 * <p>This is a <b>distinct</b> channel from {@code server_sync_gun_pack_part_v1}. A client
 * that only knows v1 never advertises this channel, so the server keeps using the v1 gate and
 * never pushes variants or slot adapters to it. The receiver additionally re-checks the
 * schema before installing anything.</p>
 */
public record ServerMessageSyncGunPackPartV2(GunPackSync.Part part) implements CustomPacketPayload {
    public static final Type<ServerMessageSyncGunPackPartV2> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_sync_gun_pack_part_v2"));
    public static final StreamCodec<FriendlyByteBuf, ServerMessageSyncGunPackPartV2> STREAM_CODEC = StreamCodec.ofMember(
            ServerMessageSyncGunPackPartV2::write, buf -> new ServerMessageSyncGunPackPartV2(new GunPackSync.Part(
                    buf.readUUID(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readByteArray(GunPackSync.CHUNK_SIZE))));

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(part.transferId());
        buf.writeVarInt(part.index());
        buf.writeVarInt(part.compressedSize());
        buf.writeVarInt(part.uncompressedSize());
        buf.writeByteArray(part.data());
    }

    @Override public Type<ServerMessageSyncGunPackPartV2> type() { return TYPE; }

    public static void handle(ServerMessageSyncGunPackPartV2 message, IPayloadContext context) {
        ICommonPacketListener listener = context.listener();
        context.enqueueWork(() -> ClientPacketBridge.invoke("onSyncGunPackPartV2",
                new Class[]{ServerMessageSyncGunPackPartV2.class, ICommonPacketListener.class}, message, listener));
    }
}
