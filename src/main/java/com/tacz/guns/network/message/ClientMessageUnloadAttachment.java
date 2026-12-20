package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.util.VirtualOemAttachment;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public class ClientMessageUnloadAttachment implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientMessageUnloadAttachment> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "client_unload_attachment")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageUnloadAttachment> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, message -> message.gunSlotIndex,
        ByteBufCodecs.fromCodec(AttachmentType.CODEC), message -> message.attachmentType,
        ClientMessageUnloadAttachment::new
    );

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public final int gunSlotIndex;
    private final AttachmentType attachmentType;

    public ClientMessageUnloadAttachment(int gunSlotIndex, AttachmentType attachmentType) {
        this.gunSlotIndex = gunSlotIndex;
        this.attachmentType = attachmentType;
    }

    public static void handle(ClientMessageUnloadAttachment message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Inventory inventory = player.getInventory();
            if (message.gunSlotIndex < 0 || message.gunSlotIndex >= inventory.getContainerSize()) {
                return;
            }

            ItemStack gunItem = inventory.getItem(message.gunSlotIndex);
            IGun gun = IGun.getIGunOrNull(gunItem);
            if (gun == null || gunItem.getCount() != 1 || gun.hasAttachmentLock(gunItem)
                    || message.attachmentType == null || message.attachmentType == AttachmentType.NONE) {
                return;
            }

            // Detach a snapshot before calling a possibly addon-provided removal method.
            ItemStack attachmentItem = gun.getAttachment(gunItem, message.attachmentType).copy();
            if (attachmentItem.isEmpty()) {
                return;
            }
            boolean returnOld = !VirtualOemAttachment.isMarked(attachmentItem);
            // This matches the existing UI's free-slot requirement and avoids an unconfirmed
            // world drop or partial inventory insertion losing a physical attachment.
            int returnSlot = returnOld ? inventory.getFreeSlot() : -1;
            if (returnOld && returnSlot < 0) {
                return;
            }
            Runnable unload = () -> {
                ItemStack before = gunItem.copy();
                try {
                    gun.unloadAttachment(gunItem, message.attachmentType);
                    if (inventory.getItem(message.gunSlotIndex) != gunItem
                            || (returnOld && !inventory.getItem(returnSlot).isEmpty())
                            || !gun.getAttachment(gunItem, message.attachmentType).isEmpty()) {
                        RefitTransaction.restoreGun(inventory, message.gunSlotIndex, gunItem, before);
                        return;
                    }
                } catch (RuntimeException e) {
                    RefitTransaction.restoreGun(inventory, message.gunSlotIndex, gunItem, before);
                    GunMod.LOGGER.warn("Attachment removal failed for gun slot {}", message.gunSlotIndex, e);
                    return;
                }
                if (returnOld) inventory.setItem(returnSlot, attachmentItem);
                if (message.attachmentType == AttachmentType.EXTENDED_MAG) {
                    gun.dropAllAmmo(player, gunItem);
                }
                AttachmentPropertyManager.postChangeEvent(player, gunItem);
                GunRefitTrigger.INSTANCE.trigger(player, before, gunItem);
                player.inventoryMenu.broadcastChanges();
                NetworkHandler.sendToClientPlayer(ServerMessageRefreshRefitScreen.INSTANCE, player);
                GunMod.LOGGER.debug("WP③ C2S unload attachment gunSlot={} type={}",
                        message.gunSlotIndex, message.attachmentType);
            };
            if (message.attachmentType == AttachmentType.EXTENDED_MAG) {
                AmmoSourceRegistry.withRefundSourceSnapshot(player, gunItem, unload);
            } else {
                unload.run();
            }
        });
    }
}