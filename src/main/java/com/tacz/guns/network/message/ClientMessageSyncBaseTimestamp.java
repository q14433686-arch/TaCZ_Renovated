package com.tacz.guns.network.message;

import com.tacz.guns.util.time.GunTime;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import org.jetbrains.annotations.NotNull;

public class ClientMessageSyncBaseTimestamp implements CustomPacketPayload {
    public static final ClientMessageSyncBaseTimestamp INSTANCE = new ClientMessageSyncBaseTimestamp();
    public static final CustomPacketPayload.Type<ClientMessageSyncBaseTimestamp> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "client_sync_base_timestamp")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageSyncBaseTimestamp> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    private ClientMessageSyncBaseTimestamp() { }

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static final Marker MARKER = MarkerFactory.getMarker("SYNC_BASE_TIMESTAMP");

    public static void handle(ClientMessageSyncBaseTimestamp message, IPayloadContext context) {
        // Server elapsed clock, shared with ShooterDataHolder / LivingEntityShoot.
        // Its origin need not equal the client wall clock: only durations cross the wire.
        long timestamp = GunTime.nowMillis();
        context.enqueueWork(() -> {
            ServerPlayer entity = (ServerPlayer) context.player();
            ShooterDataHolder dataHolder = IGunOperator.fromLivingEntity(entity).getDataHolder();
            dataHolder.baseTimestamp = timestamp;
            GunMod.LOGGER.debug(MARKER, "Update server base timestamp: {}", dataHolder.baseTimestamp);
        });
    }
}
