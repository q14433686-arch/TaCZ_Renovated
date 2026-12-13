package com.tacz.guns.network.message.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.ClientPacketBridge;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Observations, never action requests. FIRE is already predicted on the shooter's client. */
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
        if (shooter.level() instanceof ServerLevel level) {
            // 姊妹线 PlayerLookup.tracking(shooter)（不含自己）+ canSend；本线用 ChunkMap#getPlayersWatching
            // 与 ServerGamePacketListenerImpl#hasChannel。
            for (var player : level.getChunkSource().chunkMap.getPlayersWatching(shooter)) {
                if (player != shooter && player.connection.hasChannel(TYPE)) PacketDistributor.sendToPlayer(player, message);
            }
        }
        if (kind == Kind.FINISH_RELOAD && shooter instanceof ServerPlayer player && player.connection.hasChannel(TYPE)) {
            PacketDistributor.sendToPlayer(player, message);
        }
    }

    public static void handle(ServerMessageGunActionPost message, IPayloadContext context) {
        context.enqueueWork(() -> ClientPacketBridge.invoke("onGunActionPost",
                new Class[]{ServerMessageGunActionPost.class}, message));
    }
}
