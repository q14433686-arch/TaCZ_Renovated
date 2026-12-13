package com.tacz.guns.network.message.event;

import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.event.common.GunFinishReloadEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import net.minecraft.client.player.LocalPlayer;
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

    /** 26.2：payload 注册集中在此，NetworkHandler 只调用一次。 */
    public static void register(net.neoforged.neoforge.network.registration.PayloadRegistrar registrar) {
        registrar.optional().playToClient(TYPE, CODEC,
                (msg, ctx) -> ctx.enqueueWork(() -> com.tacz.guns.network.ClientPacketBridge.invoke(
                        "onGunActionPost", new Class[]{ServerMessageGunActionPost.class}, msg)));
    }

    public static void notifyClients(Kind kind, LivingEntity shooter, ItemStack gun) {
        var message = new ServerMessageGunActionPost(kind, shooter.getId(), gun.copy());
        for (var player : com.tacz.guns.network.PlayerLookupShim.tracking(shooter)) {
            if (player != shooter ) com.tacz.guns.network.NetworkHandler.sendToClientPlayer(message, player);
        }
        if (kind == Kind.FINISH_RELOAD && shooter instanceof ServerPlayer player ) {
            com.tacz.guns.network.NetworkHandler.sendToClientPlayer(message, player);
        }
    }

    public void handle(net.minecraft.client.player.LocalPlayer player) {
        if (!(player.level().getEntity(entityId) instanceof LivingEntity shooter)) return;
        switch (kind) {
            case FIRE -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .post(new GunFirePostEvent(shooter, stack, LogicalSide.CLIENT));
            case FINISH_RELOAD -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .post(new GunFinishReloadEvent(stack, LogicalSide.CLIENT));
        }
    }
}
