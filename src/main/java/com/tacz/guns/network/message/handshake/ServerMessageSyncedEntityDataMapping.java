package com.tacz.guns.network.message.handshake;

import com.tacz.guns.GunMod;
import com.tacz.guns.entity.sync.core.SyncedDataKey;
import com.tacz.guns.entity.sync.core.SyncedEntityData;
import com.tacz.guns.network.IMessage;
import com.tacz.guns.network.LoginIndexHolder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class ServerMessageSyncedEntityDataMapping extends LoginIndexHolder implements IMessage {
    public static final CustomPacketPayload.Type<ServerMessageSyncedEntityDataMapping> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_synced_entity_data_mapping")
    );
    public static final StreamCodec<FriendlyByteBuf, ServerMessageSyncedEntityDataMapping> STREAM_CODEC = StreamCodec.of(
        ServerMessageSyncedEntityDataMapping::encode,
        ServerMessageSyncedEntityDataMapping::decode
    );

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final Marker HANDSHAKE = MarkerManager.getMarker("TACZ_HANDSHAKE");
    public final Map<Identifier, List<Pair<Identifier, Integer>>> keyMap;

    public ServerMessageSyncedEntityDataMapping() {
        this.keyMap = new HashMap<>();
    }

    private ServerMessageSyncedEntityDataMapping(Map<Identifier, List<Pair<Identifier, Integer>>> keyMap) {
        this.keyMap = keyMap;
    }

    public static void encode(FriendlyByteBuf buffer, ServerMessageSyncedEntityDataMapping message) {
        Set<SyncedDataKey<?, ?>> keys = SyncedEntityData.instance().getKeys();
        buffer.writeInt(keys.size());
        keys.forEach(key -> {
            int id = SyncedEntityData.instance().getInternalId(key);
            buffer.writeIdentifier(key.classKey().id());
            buffer.writeIdentifier(key.id());
            buffer.writeVarInt(id);
        });
    }

    public static ServerMessageSyncedEntityDataMapping decode(FriendlyByteBuf buffer) {
        int size = buffer.readInt();
        // Each entry requires at least one byte for each identifier and its VarInt ID.
        // This conservative bound rejects negative or impossible counts before looping.
        if (size < 0 || size > buffer.readableBytes() / 3) {
            throw new IllegalArgumentException("Invalid synced data mapping count: " + size);
        }
        Map<Identifier, List<Pair<Identifier, Integer>>> keyMap = new HashMap<>();
        for (int i = 0; i < size; i++) {
            Identifier classId = buffer.readIdentifier();
            Identifier keyId = buffer.readIdentifier();
            int id = buffer.readVarInt();
            keyMap.computeIfAbsent(classId, c -> new ArrayList<>()).add(Pair.of(keyId, id));
        }
        return new ServerMessageSyncedEntityDataMapping(keyMap);
    }

    @Override
    public void handle(IPayloadContext context) {
        GunMod.LOGGER.debug("Received synced key mappings from server");
        // The configuration handler runs on the network thread. Never wait for the
        // main thread here: disconnect may itself need that network event loop.
        context.enqueueWork(() -> {
            try {
                // Queued custom-payload work can outlive its connection. If it is
                // already closed, do not replace the process-wide client mappings.
                if (!context.connection().isConnected()) {
                    return;
                }
                if (!SyncedEntityData.instance().updateMappings(this.keyMap)) {
                    context.connection().disconnect(Component.literal("Connection closed - [TacZ] Received invalid or unknown synced data keys."));
                    return;
                }
                // The server can finish its configuration task only after mappings exist.
                if (context.connection().isConnected()) {
                    context.reply(Acknowledge.INSTANCE);
                }
            } catch (RuntimeException ex) {
                GunMod.LOGGER.error("Failed to apply or acknowledge synced data mappings", ex);
                context.connection().disconnect(Component.literal("Connection closed - [TacZ] Failed to apply synced data mappings."));
            }
        });
    }

    public Map<Identifier, List<Pair<Identifier, Integer>>> getKeyMap() {
        return this.keyMap;
    }
}
