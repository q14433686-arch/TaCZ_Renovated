package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.util.GunAttachmentChange;
import com.tacz.guns.util.VirtualOemAttachment;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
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
        ByteBufCodecs.STRING_UTF8.map(s -> AttachmentType.valueOf(s.toUpperCase(java.util.Locale.ROOT)),
                t -> t.name().toLowerCase(java.util.Locale.ROOT)), message -> message.attachmentType,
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
            // 1.2.0：枪槽必须是当前手持槽；配件槽必须在背包范围内。
            if (message.gunSlotIndex != inventory.getSelectedSlot()
                    || message.attachmentSlotIndex == message.gunSlotIndex
                    || message.attachmentSlotIndex < 0 || message.attachmentSlotIndex >= inventory.getContainerSize()) {
                return;
            }
            ItemStack attachmentItem = inventory.getItem(message.attachmentSlotIndex);
            ItemStack gunItem = inventory.getItem(message.gunSlotIndex);
            IGun iGun = IGun.getIGunOrNull(gunItem);
            if (iGun == null || iGun.hasAttachmentLock(gunItem) || !iGun.allowAttachment(gunItem, attachmentItem)) {
                return;
            }
            // 使用配件物品自身的真实类型，而非客户端传入的 attachmentType
            IAttachment iAttachment = IAttachment.getIAttachmentOrNull(attachmentItem);
            if (iAttachment == null) {
                return;
            }
            AttachmentType realType = iAttachment.getType(attachmentItem);
            if (realType != message.attachmentType || !iGun.allowAttachmentType(gunItem, realType)) {
                return;
            }
            ItemStack oldAttachmentItem = iGun.getAttachment(gunItem, realType).copy();
            var before = gunItem.copy();
            var partBefore = attachmentItem.copy();
            if (partBefore.getCount() > partBefore.getMaxStackSize()
                    || (!oldAttachmentItem.isEmpty() && oldAttachmentItem.getCount() > oldAttachmentItem.getMaxStackSize())) return;
            // Stage on a copy: a rejecting or partially-writing custom IGun cannot mutate the live gun.
            var candidate = GunAttachmentChange.stageInstall(iGun, gunItem, partBefore, realType);
            if (candidate == null || !ItemStack.matches(gunItem, before)
                    || !ItemStack.matches(partBefore, inventory.getItem(message.attachmentSlotIndex))) return;
            // The source slot becomes the return slot, so both complete stacks transfer together.
            GunAttachmentChange.apply(gunItem, candidate);
            inventory.setItem(message.attachmentSlotIndex, VirtualOemAttachment.isMarked(oldAttachmentItem) ? ItemStack.EMPTY : oldAttachmentItem);
            // 如果卸载的是扩容弹匣，吐出所有子弹
            if (realType == AttachmentType.EXTENDED_MAG) {
                iGun.dropAllAmmo(player, gunItem);
            }
            AttachmentPropertyManager.postChangeEvent(player, gunItem);
            GunRefitTrigger.INSTANCE.trigger(player, before, gunItem);
            player.inventoryMenu.broadcastChanges();
            NetworkHandler.sendToClientPlayer(ServerMessageRefreshRefitScreen.INSTANCE, player);
            GunMod.LOGGER.debug("WP③ C2S refit gunSlot={} attachmentSlot={} type={}",
                    message.gunSlotIndex, message.attachmentSlotIndex, realType);
        });
    }
}
