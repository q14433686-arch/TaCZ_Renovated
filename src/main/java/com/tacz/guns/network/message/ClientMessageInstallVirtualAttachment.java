package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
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

/** Optional request for a pack-defined choice. No client-supplied item becomes server property. */
public record ClientMessageInstallVirtualAttachment(int slot, Identifier gunId, AttachmentType attachmentType,
                                                     Identifier attachmentId) implements CustomPacketPayload {
    public static final Type<ClientMessageInstallVirtualAttachment> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "c2s_refit_oem_option"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageInstallVirtualAttachment> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClientMessageInstallVirtualAttachment::slot,
            Identifier.STREAM_CODEC, ClientMessageInstallVirtualAttachment::gunId,
            ByteBufCodecs.fromCodec(AttachmentType.CODEC), ClientMessageInstallVirtualAttachment::attachmentType,
            Identifier.STREAM_CODEC, ClientMessageInstallVirtualAttachment::attachmentId,
            ClientMessageInstallVirtualAttachment::new);

    @Override public Type<ClientMessageInstallVirtualAttachment> type() { return TYPE; }

    public static void handle(ClientMessageInstallVirtualAttachment message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
            Inventory inventory = player.getInventory();
            if (message.slot < 0 || message.slot >= 9 || message.slot >= inventory.getContainerSize()
                    || inventory.getSelectedSlot() != message.slot || message.gunId == null
                    || message.attachmentType == null || message.attachmentType == AttachmentType.NONE || message.attachmentId == null) return;

            ItemStack gunItem = inventory.getItem(message.slot);
            IGun gun = IGun.getIGunOrNull(gunItem);
            if (gun == null || gunItem.getCount() != 1) return;
            ItemStack before = gunItem.copy();
            ItemStack probe = before.copy();
            ItemStack part;
            ItemStack old;
            try {
                // Addon predicates and getters get a detached stack: refusal, mutation or a
                // thrown exception must not change the live inventory during validation.
                if (!message.gunId.equals(gun.getGunId(probe)) || gun.hasAttachmentLock(probe)
                        || !gun.allowAttachmentType(probe, message.attachmentType)
                        || !VirtualOemAttachment.shouldShowIcon(message.gunId, message.attachmentId, message.attachmentType)) return;
                part = AttachmentItemBuilder.create().setId(message.attachmentId).build();
                IAttachment attachment = IAttachment.getIAttachmentOrNull(part);
                if (part.getCount() != 1 || attachment == null || attachment.getType(part) != message.attachmentType
                        || !message.attachmentId.equals(attachment.getAttachmentId(part))) return;
                VirtualOemAttachment.mark(part);
                if (!VirtualOemAttachment.isMarked(part) || !gun.allowAttachment(probe, part.copy())) return;
                ItemStack mounted = gun.getAttachment(probe, message.attachmentType);
                if (mounted == null) return;
                old = mounted.copy();
                if (!ItemStack.matches(before, probe) || inventory.getItem(message.slot) != gunItem
                        || inventory.getSelectedSlot() != message.slot || !ItemStack.matches(before, gunItem)) return;
            } catch (RuntimeException e) {
                GunMod.LOGGER.warn("Virtual attachment validation failed for gun slot {}", message.slot, e);
                return;
            }

            if (ItemStack.matches(old, part)) return;
            boolean returnOld = !old.isEmpty() && !VirtualOemAttachment.isMarked(old);
            int returnSlot = returnOld ? inventory.getFreeSlot() : -1;
            if (returnOld && returnSlot < 0) return;

            Runnable install = () -> {
                // A refund-source provider is an addon callback as well; recheck its side effects
                // before mutating either the gun or the reserved return slot.
                if (inventory.getItem(message.slot) != gunItem || inventory.getSelectedSlot() != message.slot
                        || !ItemStack.matches(before, gunItem)
                        || (returnOld && !inventory.getItem(returnSlot).isEmpty())) return;
                try {
                    gun.installAttachment(gunItem, part.copy());
                    ItemStack readback = gunItem.copy();
                    Identifier readGunId = gun.getGunId(readback);
                    ItemStack mounted = gun.getAttachment(readback, message.attachmentType);
                    if (inventory.getItem(message.slot) != gunItem || inventory.getSelectedSlot() != message.slot
                            || gunItem.getItem() != before.getItem() || gunItem.getCount() != 1
                            || !message.gunId.equals(readGunId) || !ItemStack.matches(gunItem, readback)
                            || (returnOld && !inventory.getItem(returnSlot).isEmpty())
                            || mounted == null || !VirtualOemAttachment.isMarked(mounted)
                            || !ItemStack.matches(part, mounted)) {
                        RefitTransaction.restoreGun(inventory, message.slot, gunItem, before);
                        return;
                    }
                } catch (RuntimeException e) {
                    RefitTransaction.restoreGun(inventory, message.slot, gunItem, before);
                    GunMod.LOGGER.warn("Virtual attachment install failed for gun slot {}", message.slot, e);
                    return;
                }
                // Ownership is settled before addon events can throw; virtual parts never become
                // inventory items and physical old parts are placed only in the reserved slot.
                if (returnOld) inventory.setItem(returnSlot, old);
                if (message.attachmentType == AttachmentType.EXTENDED_MAG) gun.dropAllAmmo(player, gunItem);
                AttachmentPropertyManager.postChangeEvent(player, gunItem);
                GunRefitTrigger.INSTANCE.trigger(player, before, gunItem);
                player.inventoryMenu.broadcastChanges();
                NetworkHandler.sendToClientPlayer(ServerMessageRefreshRefitScreen.INSTANCE, player);
            };
            if (message.attachmentType == AttachmentType.EXTENDED_MAG) {
                AmmoSourceRegistry.withRefundSourceSnapshot(player, gunItem, install);
            } else {
                install.run();
            }
        });
    }
}
