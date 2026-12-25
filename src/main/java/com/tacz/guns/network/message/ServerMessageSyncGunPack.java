package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.ClientPacketBridge;
import com.tacz.guns.resource.network.DataType;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class ServerMessageSyncGunPack implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ServerMessageSyncGunPack> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_sync_gun_pack")
    );
    /**
     * Preserve the pre-1.2 NeoForge wire format on the existing channel: DataType keys use
     * the NBT-backed codec, not the ordinal encoding used inside the new compressed chunks.
     */
    public static final StreamCodec<FriendlyByteBuf, ServerMessageSyncGunPack> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.fromCodec(DataType.CODEC, NbtAccounter::unlimitedHeap),
                    ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.STRING_UTF8)),
            ServerMessageSyncGunPack::getCache,
            ServerMessageSyncGunPack::new
    );

    public final Map<DataType, Map<Identifier, String>> cache;

    public ServerMessageSyncGunPack(Map<DataType, Map<Identifier, String>> cache) {
        this.cache = cache;
    }

    /** Decoder for the 1.2 compressed chunk body (not the NeoForge legacy channel). */
    public static Map<DataType, Map<Identifier, String>> readCache(FriendlyByteBuf buf, int maxChars) {
        int types = buf.readVarInt();
        if (types < 0 || types > DataType.values().length) throw new DecoderException("Invalid data type count: " + types);
        Map<DataType, Map<Identifier, String>> cache = new EnumMap<>(DataType.class);
        for (int i = 0; i < types; i++) {
            DataType type = buf.readEnum(DataType.class);
            int count = buf.readVarInt();
            if (count < 0 || count > buf.readableBytes() / 2) throw new DecoderException("Invalid entry count: " + count);
            var entries = new HashMap<Identifier, String>();
            for (int j = 0; j < count; j++) {
                Identifier id = buf.readIdentifier();
                if (entries.put(id, buf.readUtf(maxChars)) != null) throw new DecoderException("Duplicate resource: " + id);
            }
            if (cache.put(type, entries) != null) throw new DecoderException("Duplicate data type: " + type);
        }
        if (buf.isReadable()) throw new DecoderException("Trailing gun pack data");
        return cache;
    }

    static void writeCache(FriendlyByteBuf buf, Map<DataType, Map<Identifier, String>> cache, int maxChars) {
        buf.writeVarInt(cache.size());
        for (Map.Entry<DataType, Map<Identifier, String>> typeEntry : cache.entrySet()) {
            buf.writeEnum(typeEntry.getKey());
            Map<Identifier, String> entries = typeEntry.getValue();
            buf.writeVarInt(entries.size());
            for (Map.Entry<Identifier, String> entry : entries.entrySet()) {
                buf.writeIdentifier(entry.getKey());
                buf.writeUtf(entry.getValue(), maxChars);
            }
        }
    }

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerMessageSyncGunPack message, IPayloadContext context) {
        Connection connection = context.connection();
        context.enqueueWork(() -> ClientPacketBridge.invoke("onSyncGunPack",
                new Class[]{ServerMessageSyncGunPack.class, Connection.class}, message, connection));
    }

    public Map<DataType, Map<Identifier, String>> getCache() {
        return cache;
    }
}
