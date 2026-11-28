package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.GunPackSync;
import com.tacz.guns.resource.network.GunPackSyncCodec;
import com.tacz.guns.resource.network.GunPackSyncSchema;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** One immutable server snapshot can be sent to every player in a datapack-sync event. */
public final class GunPackSyncSnapshot {
    // Leave headroom below the vanilla 1 MiB payload cap for packet/channel framing.
    private static final int MAX_LEGACY_BYTES = 1024 * 1024 - 1024;
    private final List<ServerMessageSyncGunPackPart> parts;
    private final @Nullable ServerMessageSyncGunPack legacy;

    private GunPackSyncSnapshot(List<ServerMessageSyncGunPackPart> parts, @Nullable ServerMessageSyncGunPack legacy) {
        this.parts = parts;
        this.legacy = legacy;
    }

    public static GunPackSyncSnapshot prepare(Map<DataType, Map<Identifier, String>> input) throws IOException {
        if (!GunPackSyncSchema.supportsV1(input)) {
            // A separate negotiated schema must be introduced when the 1.2 attachment consumers land.
            throw new IOException("This gun pack requires a newer attachment sync schema");
        }
        var cache = new EnumMap<DataType, Map<Identifier, String>>(DataType.class);
        input.forEach((type, entries) -> {
            if (GunPackSyncSchema.isV1Type(type)) cache.put(type, Map.copyOf(entries));
        });
        var snapshot = Map.copyOf(cache);
        byte[] raw = GunPackSyncCodec.encode(snapshot);
        var chunks = GunPackSync.compressAndSplit(raw);
        var parts = chunks.stream().map(ServerMessageSyncGunPackPart::new).toList();
        ServerMessageSyncGunPack legacy = new ServerMessageSyncGunPack(snapshot);
        if (!fitsLegacyCodec(legacy)) legacy = null;
        GunMod.LOGGER.info("Prepared gun-pack sync: {} bytes -> {} bytes in {} part(s); legacy={}",
                raw.length, chunks.getFirst().compressedSize(), chunks.size(), legacy != null);
        return new GunPackSyncSnapshot(parts, legacy);
    }

    private static boolean fitsLegacyCodec(ServerMessageSyncGunPack message) {
        var buffer = new FriendlyByteBuf(Unpooled.buffer(256, MAX_LEGACY_BYTES));
        try {
            // This is the real established NeoForge codec, including its NBT-encoded type names
            // and 32767-character JSON limit; Fabric's enum-ordinal size is not equivalent.
            ServerMessageSyncGunPack.STREAM_CODEC.encode(buffer, message);
            return true;
        } catch (RuntimeException notRepresentable) {
            return false;
        } finally {
            buffer.release();
        }
    }

    // Package-private access permits exercising both production wire codecs without a running server.
    List<ServerMessageSyncGunPackPart> parts() { return parts; }
    @Nullable ServerMessageSyncGunPack legacy() { return legacy; }

    public void send(ServerPlayer player) {
        if (player.connection.hasChannel(ServerMessageSyncGunPackPart.TYPE)) {
            for (var part : parts) NetworkHandler.sendToClientPlayer(part, player);
        } else if (legacy != null) {
            NetworkHandler.sendToClientPlayer(legacy, player);
        } else {
            player.connection.disconnect(Component.literal("This gun pack needs a TaCZ client with chunked pack synchronization."));
        }
    }
}
