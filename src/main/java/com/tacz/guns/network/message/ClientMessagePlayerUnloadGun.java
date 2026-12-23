package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public class ClientMessagePlayerUnloadGun implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientMessagePlayerUnloadGun> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "client_message_player_unload_gun"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessagePlayerUnloadGun> STREAM_CODEC = StreamCodec.of(
        (buf, message) -> {
            buf.writeVarInt(message.slot);
            Identifier.STREAM_CODEC.encode(buf, message.gunId);
        },
        buf -> new ClientMessagePlayerUnloadGun(buf.readVarInt(), Identifier.STREAM_CODEC.decode(buf)));

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private final int slot;
    private final Identifier gunId;

    public ClientMessagePlayerUnloadGun(int slot, Identifier gunId) {
        this.slot = slot;
        this.gunId = gunId;
    }

    public static void handle(ClientMessagePlayerUnloadGun message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!player.isAlive() || player.isSpectator()
                    || message.slot < 0 || message.slot >= 9 || player.getInventory().getSelectedSlot() != message.slot) {
                showCannotUnload(player);
                return;
            }
            var stack = player.getMainHandItem();
            IGun gun = IGun.getIGunOrNull(stack);
            if (gun == null || !message.gunId.equals(gun.getGunId(stack))) {
                showCannotUnload(player);
                return;
            }
            var index = TimelessAPI.getCommonGunIndex(message.gunId).orElse(null);
            if (index == null) {
                showCannotUnload(player);
                return;
            }
            if (!index.canUnloadAmmo() || gun.useInventoryAmmo(stack)) {
                player.displayClientMessage(Component.translatable("message.tacz.unload.unsupported"), true);
                return;
            }
            Bolt bolt = index.getGunData().getBolt();
            long ammoBefore = getLoadedAmmoCount(gun, stack, bolt);
            if (ammoBefore == 0) {
                player.displayClientMessage(Component.translatable("message.tacz.unload.no_ammo"), true);
                return;
            }
            var gunDisplayId = gun.getGunDisplayId(stack);
            IGunOperator.fromLivingEntity(player).unloadAmmo();
            player.inventoryMenu.broadcastChanges();
            if (getLoadedAmmoCount(gun, stack, bolt) < ammoBefore) {
                NetworkHandler.sendToClientPlayer(new ServerMessageGunUnload(message.gunId, gunDisplayId), player);
            } else {
                showCannotUnload(player);
            }
        });
    }

    private static long getLoadedAmmoCount(IGun gun, ItemStack stack, Bolt bolt) {
        return Math.max(0L, gun.getCurrentAmmoCount(stack))
                + (bolt != Bolt.OPEN_BOLT && gun.hasBulletInBarrel(stack) ? 1L : 0L);
    }

    private static void showCannotUnload(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.tacz.unload.cannot"), true);
    }
}
