package com.tacz.guns.network.message.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.api.event.common.GunFinishReloadEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.network.NetworkHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Observations, never action requests. FIRE is already predicted on the shooter's client.
 *
 * <p>NeoForge 26.2 适配：Fabric {@code PlayerLookup}/{@code ServerPlayNetworking} 改为
 * {@code PacketDistributor} + {@code hasChannel} 检查；Fabric {@code EVENT.invoker().post}
 * 改为 {@code NeoForge.EVENT_BUS.post}。</p>
 */
public record ServerMessageGunActionPost(Kind kind, int entityId, ItemStack stack) implements CustomPacketPayload {
    public enum Kind { FIRE, FINISH_RELOAD }
    public static final Type<ServerMessageGunActionPost> TYPE = new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "s2c_gun_action_post"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerMessageGunActionPost> CODEC = StreamCodec.ofMember(
            (message, buf) -> {
                buf.writeEnum(message.kind);
                buf.writeVarInt(message.entityId);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, message.stack);
            }, buf -> new ServerMessageGunActionPost(buf.readEnum(Kind.class), buf.readVarInt(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));

    @Override public Type<ServerMessageGunActionPost> type() { return TYPE; }

    public static void notifyClients(Kind kind, LivingEntity shooter, ItemStack gun) {
        var message = new ServerMessageGunActionPost(kind, shooter.getId(), gun.copy());
        // Send to tracking players (within 128 blocks, excluding shooter) who support the channel.
        if (shooter.level().getServer() != null) {
            for (ServerPlayer player : shooter.level().getServer().getPlayerList().getPlayers()) {
                if (player != shooter && player.distanceToSqr(shooter) <= 128 * 128
                        && player.connection.hasChannel(TYPE)) {
                    NetworkHandler.sendToClientPlayer(message, player);
                }
            }
        }
        if (kind == Kind.FINISH_RELOAD && shooter instanceof ServerPlayer player && player.connection.hasChannel(TYPE)) {
            NetworkHandler.sendToClientPlayer(message, player);
        }
    }

    public static void handle(ServerMessageGunActionPost message, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = context.player().level();
            if (!(level.getEntity(message.entityId) instanceof LivingEntity shooter)) return;
            switch (message.kind) {
                case FIRE -> NeoForge.EVENT_BUS.post(new GunFirePostEvent(shooter, message.stack, LogicalSide.CLIENT));
                case FINISH_RELOAD -> NeoForge.EVENT_BUS.post(new GunFinishReloadEvent(shooter, message.stack, LogicalSide.CLIENT));
            }
        });
    }
}
