package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** Optional C2S action; the selected slot, gun, capability and action state are server-authoritative. */
public final class ClientMessagePlayerUnloadGun implements CustomPacketPayload {
    public static final Type<ClientMessagePlayerUnloadGun> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "client_player_unload_gun"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessagePlayerUnloadGun> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, message -> message.slot,
            Identifier.STREAM_CODEC, message -> message.gunId,
            ClientMessagePlayerUnloadGun::new);

    public final int slot;
    public final Identifier gunId;

    public ClientMessagePlayerUnloadGun(int slot, Identifier gunId) {
        this.slot = slot;
        this.gunId = gunId;
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClientMessagePlayerUnloadGun message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!player.isAlive() || player.isSpectator() || message.slot < 0 || message.slot >= 9
                    || player.getInventory().getSelectedSlot() != message.slot || message.gunId == null) {
                cannot(player);
                return;
            }
            ItemStack stack = player.getMainHandItem();
            IGun gun = IGun.getIGunOrNull(stack);
            if (gun == null || !message.gunId.equals(gun.getGunId(stack))) {
                cannot(player);
                return;
            }
            var index = TimelessAPI.getCommonGunIndex(message.gunId).orElse(null);
            if (index == null) {
                cannot(player);
                return;
            }
            if (!index.canUnloadAmmo() || gun.useInventoryAmmo(stack)) {
                player.displayClientMessage(Component.translatable("message.tacz.unload.unsupported"), true);
                return;
            }
            Bolt bolt = index.getGunData().getBolt();
            long before = loaded(gun, stack, bolt);
            if (before == 0) {
                player.displayClientMessage(Component.translatable("message.tacz.unload.no_ammo"), true);
                return;
            }
            Identifier displayId = gun.getGunDisplayId(stack);
            IGunOperator.fromLivingEntity(player).unloadAmmo();
            player.inventoryMenu.broadcastChanges();
            if (loaded(gun, stack, bolt) < before) {
                if (player.connection.hasChannel(ServerMessageGunUnload.TYPE)) {
                    NetworkHandler.sendToClientPlayer(new ServerMessageGunUnload(message.gunId, displayId), player);
                }
            } else {
                cannot(player);
            }
        });
    }

    private static long loaded(IGun gun, ItemStack stack, Bolt bolt) {
        return Math.max(0L, gun.getCurrentAmmoCount(stack))
                + (bolt != Bolt.OPEN_BOLT && gun.hasBulletInBarrel(stack) ? 1L : 0L);
    }

    private static void cannot(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.tacz.unload.cannot"), true);
    }
}
