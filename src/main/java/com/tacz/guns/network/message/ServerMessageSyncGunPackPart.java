package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.ClientPacketBridge;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.GunPackSync;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.EncoderException;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** New channel rather than reinterpreting an R1-hotfix3 payload as compressed bytes. */
public record ServerMessageSyncGunPackPart(GunPackSync.Part part) implements CustomPacketPayload {
    public static final Type<ServerMessageSyncGunPackPart> TYPE = new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "s2c_sync_gunpack_part"));
    public static final StreamCodec<FriendlyByteBuf, ServerMessageSyncGunPackPart> CODEC = StreamCodec.ofMember(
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

    // An A-batch client understands chunks but not the additional index ordinals / object-form OEMs.
    // Negotiate a distinct schema before sending any bytes; keep A and published R1 usable with old packs.
    public record Extended(ServerMessageSyncGunPackPart payload) implements CustomPacketPayload {
        public static final Type<Extended> TYPE = new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "s2c_pack_part_120"));
        public static final StreamCodec<FriendlyByteBuf, Extended> CODEC = ServerMessageSyncGunPackPart.CODEC.map(Extended::new, Extended::payload);
        @Override public Type<Extended> type() { return TYPE; }
    }

    /** Keep the established 26.2 name-based codec on its ORIGINAL channel. */
    public record Neo262V1(ServerMessageSyncGunPackPart payload) implements CustomPacketPayload {
        public static final Type<Neo262V1> TYPE = new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_sync_gun_pack_part_v1"));
        public static final StreamCodec<FriendlyByteBuf, Neo262V1> CODEC = ServerMessageSyncGunPackPart.CODEC.map(Neo262V1::new, Neo262V1::payload);
        @Override public Type<Neo262V1> type() { return TYPE; }
    }

    public record Snapshot(List<ServerMessageSyncGunPackPart> messages, @Nullable ServerMessageSyncGunPack legacy, boolean extended, List<GunPackSync.Part> neo262Parts) {
        public void send(ServerPlayer player) {
            if (player.connection.hasChannel(ServerMessageSyncGunPackPartV2.TYPE)) {
                neo262Parts.forEach(part -> NetworkHandler.sendToClientPlayer(new ServerMessageSyncGunPackPartV2(part), player));
                return;
            }
            if (!extended && player.connection.hasChannel(Neo262V1.TYPE)) {
                neo262Parts.forEach(part -> NetworkHandler.sendToClientPlayer(new Neo262V1(new ServerMessageSyncGunPackPart(part)), player));
                return;
            }
            if (extended) {
                if (player.connection.hasChannel(Extended.TYPE)) {
                    messages.forEach(message -> NetworkHandler.sendToClientPlayer(new Extended(message), player));
                } else {
                    player.connection.disconnect(Component.literal("This gun pack uses TaCZ attachment data not supported by your client."));
                }
            } else if (player.connection.hasChannel(TYPE)) {
                messages.forEach(message -> NetworkHandler.sendToClientPlayer(message, player));
            } else if (legacy != null) {
                NetworkHandler.sendToClientPlayer(legacy, player);
            } else {
                player.connection.disconnect(Component.literal("This gun pack needs a TaCZ client with chunked pack sync."));
            }
        }
    }

    private static boolean usesNewBuiltinFormat(String json) {
        if (!json.contains("builtin_attachments")) return false;
        var root = com.google.gson.JsonParser.parseString(json);
        if (!root.isJsonObject()) return false;
        var options = root.getAsJsonObject().get("builtin_attachments");
        return options != null && options.isJsonObject() && options.getAsJsonObject().entrySet().stream()
                .anyMatch(entry -> !entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString());
    }

    public static Snapshot prepare(Map<DataType, Map<Identifier, String>> input) {
        var cache = new EnumMap<DataType, Map<Identifier, String>>(DataType.class);
        input.forEach((type, map) -> {
            if (!type.needsExtendedSchema() || !map.isEmpty()) cache.put(type, map);
        });
        boolean extended = cache.keySet().stream().anyMatch(DataType::needsExtendedSchema)
                || cache.getOrDefault(DataType.GUN_DATA, Map.of()).values().stream().anyMatch(ServerMessageSyncGunPackPart::usesNewBuiltinFormat);
        var buf = new FriendlyByteBuf(Unpooled.buffer(256, GunPackSync.MAX_SYNC_SIZE));
        try {
            ServerMessageSyncGunPack.writeCache(buf, cache, GunPackSync.MAX_SYNC_SIZE);
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            var parts = GunPackSync.compressAndSplit(data);
            GunMod.LOGGER.info("Prepared gun pack sync: {} bytes -> {} compressed bytes, {} part(s)",
                    data.length, parts.getFirst().compressedSize(), parts.size());
            boolean fitsLegacy = !extended && fitsLegacy(cache);
            return new Snapshot(parts.stream().map(ServerMessageSyncGunPackPart::new).toList(),
                    fitsLegacy ? new ServerMessageSyncGunPack(cache) : null, extended,
                    GunPackSync.compressAndSplit(com.tacz.guns.resource.network.GunPackSyncCodec.encode(cache)));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot prepare gun pack snapshot", e);
        } finally {
            buf.release();
        }
    }

    /** Check the actual old NeoForge encoding, whose NBT type keys are larger than chunk ordinals. */
    private static boolean fitsLegacy(Map<DataType, Map<Identifier, String>> cache) {
        if (cache.values().stream().flatMap(map -> map.values().stream())
                .anyMatch(json -> json.length() > Short.MAX_VALUE)) return false;
        int maxLegacyBytes = 1024 * 1024;
        var wire = new FriendlyByteBuf(Unpooled.buffer(256, maxLegacyBytes + 1));
        try {
            ServerMessageSyncGunPack.STREAM_CODEC.encode(wire, new ServerMessageSyncGunPack(cache));
            return wire.readableBytes() <= maxLegacyBytes;
        } catch (IndexOutOfBoundsException | EncoderException tooLarge) {
            return false;
        } finally {
            wire.release();
        }
    }

    public static void handle(ServerMessageSyncGunPackPart message, IPayloadContext context) {
        var connection = context.listener();
        context.enqueueWork(() -> ClientPacketBridge.invoke("onSyncGunPackPart",
                new Class[]{ServerMessageSyncGunPackPart.class, net.neoforged.neoforge.common.extensions.ICommonPacketListener.class}, message, connection));
    }

    public static void handleNeo262V1(Neo262V1 message, IPayloadContext context) {
        var connection = context.listener();
        context.enqueueWork(() -> ClientPacketBridge.invoke("onSyncGunPackPart262V1",
                new Class[]{ServerMessageSyncGunPackPart.class, net.neoforged.neoforge.common.extensions.ICommonPacketListener.class}, message.payload(), connection));
    }

    public static void handleExtended(Extended message, IPayloadContext context) {
        handle(message.payload(), context);
    }
}
