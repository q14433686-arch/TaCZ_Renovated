package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.api.item.IAttachment;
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

public class ClientMessageRefitGun implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientMessageRefitGun> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "client_refit_gun")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageRefitGun> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, message -> message.attachmentSlotIndex,
        ByteBufCodecs.INT, message -> message.gunSlotIndex,
        ByteBufCodecs.fromCodec(AttachmentType.CODEC), message -> message.attachmentType,
        ClientMessageRefitGun::new
    );

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public final int attachmentSlotIndex;
    public final int gunSlotIndex;
    private final AttachmentType attachmentType;

    public ClientMessageRefitGun(int attachmentSlotIndex, int gunSlotIndex, AttachmentType attachmentType) {
        this.attachmentSlotIndex = attachmentSlotIndex;
        this.gunSlotIndex = gunSlotIndex;
        this.attachmentType = attachmentType;
    }

    public static void handle(ClientMessageRefitGun message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Inventory inventory = player.getInventory();
            if (!validSlot(inventory, message.attachmentSlotIndex)
                    || !validSlot(inventory, message.gunSlotIndex)
                    || message.attachmentSlotIndex == message.gunSlotIndex) {
                return;
            }

            ItemStack attachmentItem = inventory.getItem(message.attachmentSlotIndex);
            ItemStack gunItem = inventory.getItem(message.gunSlotIndex);
            IGun gun = IGun.getIGunOrNull(gunItem);
            IAttachment attachment = IAttachment.getIAttachmentOrNull(attachmentItem);
            // Mutating a stacked gun would change every gun in the stack for the price of one part.
            if (gun == null || attachment == null || gunItem.getCount() != 1 || attachmentItem.isEmpty()
                    || attachmentItem == gunItem || gun.hasAttachmentLock(gunItem)
                    || !gun.allowAttachment(gunItem, attachmentItem)) {
                return;
            }

            // The server derives the slot type from the actual item; never trust the client
            // supplied enum when deciding which attachment slot to replace.
            AttachmentType realType = attachment.getType(attachmentItem);
            // A hidden/disallowed slot cannot be verified through getAttachment. Never write it.
            if (realType == null || realType == AttachmentType.NONE || !gun.allowAttachmentType(gunItem, realType)) {
                return;
            }
            Runnable refit = () -> {
                // Work with detached stacks: an addon may otherwise mutate the inventory input or
                // a live reference returned by getAttachment. Install exactly one physical part.
                ItemStack input = attachmentItem.copy();
                ItemStack part = input.copyWithCount(1);
                ItemStack old = gun.getAttachment(gunItem, realType).copy();
                if (ItemStack.matches(old, part)) {
                    return;
                }
                boolean returnOld = !old.isEmpty() && !VirtualOemAttachment.isMarked(old);
                // If the input has a remainder, reserve a separate slot before changing the gun.
                // Refuse rather than discard either stack when the inventory is full.
                int returnSlot = input.getCount() == 1 ? message.attachmentSlotIndex
                        : returnOld ? inventory.getFreeSlot() : -1;
                if (returnOld && returnSlot < 0) {
                    return;
                }
                ItemStack before = gunItem.copy();
                try {
                    gun.installAttachment(gunItem, part.copy());
                    if (inventory.getItem(message.gunSlotIndex) != gunItem
                            || !ItemStack.matches(input, inventory.getItem(message.attachmentSlotIndex))
                            || (returnOld && returnSlot != message.attachmentSlotIndex
                                    && !inventory.getItem(returnSlot).isEmpty())
                            || !ItemStack.matches(part, gun.getAttachment(gunItem, realType))) {
                        RefitTransaction.restoreGun(inventory, message.gunSlotIndex, gunItem, before);
                        return;
                    }
                } catch (RuntimeException e) {
                    RefitTransaction.restoreGun(inventory, message.gunSlotIndex, gunItem, before);
                    GunMod.LOGGER.warn("Attachment install failed for gun slot {}", message.gunSlotIndex, e);
                    return;
                }

                if (input.getCount() == 1) {
                    inventory.setItem(message.attachmentSlotIndex, returnOld ? old : ItemStack.EMPTY);
                } else {
                    inventory.setItem(message.attachmentSlotIndex, input.copyWithCount(input.getCount() - 1));
                    if (returnOld) inventory.setItem(returnSlot, old);
                }
                // Settle ownership before firing addon events; callbacks must not be able to
                // duplicate a newly installed part by aborting before the input is consumed.
                if (realType == AttachmentType.EXTENDED_MAG) {
                    gun.dropAllAmmo(player, gunItem);
                }
                AttachmentPropertyManager.postChangeEvent(player, gunItem);
                GunRefitTrigger.INSTANCE.trigger(player, before, gunItem);
                player.inventoryMenu.broadcastChanges();
                NetworkHandler.sendToClientPlayer(ServerMessageRefreshRefitScreen.INSTANCE, player);
                GunMod.LOGGER.debug("WP③ C2S refit gunSlot={} attachmentSlot={} type={}",
                        message.gunSlotIndex, message.attachmentSlotIndex, realType);
            };
            if (realType == AttachmentType.EXTENDED_MAG) {
                AmmoSourceRegistry.withRefundSourceSnapshot(player, gunItem, refit);
            } else {
                refit.run();
            }
        });
    }

    private static boolean validSlot(Inventory inventory, int slot) {
        return slot >= 0 && slot < inventory.getContainerSize();
    }

}