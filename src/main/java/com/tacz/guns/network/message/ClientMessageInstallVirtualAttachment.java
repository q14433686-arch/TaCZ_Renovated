package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.util.VirtualOemAttachment;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/**
 * 1.2.0 builtin·OEM：改装界面里选中一个枪包 builtin_attachments 声明的虚拟 OEM 选项。
 * 对齐姊妹线 ClientMessageInstallVirtualAttachment（"A request to select a pack-defined option, never a
 * client-supplied stack."）；适配：Fabric {@code ServerPlayNetworking} → NeoForge payload handler，
 * {@code ServerMessageRefreshRefitScreen} 用 target 的 INSTANCE 单例；target 1.1.8 尚无 GunRefitTrigger
 * 进度触发器，未搬该触发（差异登记）。
 */
public class ClientMessageInstallVirtualAttachment implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientMessageInstallVirtualAttachment> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "c2s_refit_oem"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageInstallVirtualAttachment> STREAM_CODEC = StreamCodec.of(
            (buf, message) -> {
                buf.writeVarInt(message.slot);
                buf.writeEnum(message.attachmentType);
                buf.writeIdentifier(message.id);
            },
            buf -> new ClientMessageInstallVirtualAttachment(buf.readVarInt(), buf.readEnum(AttachmentType.class), buf.readIdentifier()));

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public final int slot;
    public final AttachmentType attachmentType;
    public final Identifier id;

    public ClientMessageInstallVirtualAttachment(int slot, AttachmentType attachmentType, Identifier id) {
        this.slot = slot;
        this.attachmentType = attachmentType;
        this.id = id;
    }

    public static void handle(ClientMessageInstallVirtualAttachment message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            int slot = message.slot;
            AttachmentType attachmentType = message.attachmentType;
            Identifier id = message.id;
            Inventory inventory = player.getInventory();
            if (slot != inventory.getSelectedSlot() || attachmentType == AttachmentType.NONE) {
                return;
            }
            ItemStack gun = player.getMainHandItem();
            IGun iGun = IGun.getIGunOrNull(gun);
            if (iGun == null || iGun.hasAttachmentLock(gun) || !iGun.allowAttachmentType(gun, attachmentType)
                    || !VirtualOemAttachment.shouldShowIcon(iGun.getGunId(gun), id, attachmentType)) {
                return;
            }
            ItemStack part = AttachmentItemBuilder.create().setId(id).build();
            if (!(part.getItem() instanceof IAttachment attachment) || attachment.getType(part) != attachmentType
                    || !iGun.allowAttachment(gun, part) || id.equals(iGun.getAttachmentId(gun, attachmentType))) {
                return;
            }
            ItemStack old = iGun.getAttachment(gun, attachmentType);
            boolean returnOld = !old.isEmpty() && !VirtualOemAttachment.isMarked(old);
            if (returnOld && inventory.getFreeSlot() < 0) {
                return;
            }

            VirtualOemAttachment.mark(part);
            ItemStack refitBefore = gun.copy();
            iGun.installAttachment(gun, part);
            if (!ItemStack.isSameItemSameComponents(part, iGun.getAttachment(gun, attachmentType))) {
                return;
            }
            if (returnOld && !inventory.add(old)) {
                player.drop(old, false, false);
            }
            if (attachmentType == AttachmentType.EXTENDED_MAG) {
                iGun.dropAllAmmo(player, gun);
            }
            AttachmentPropertyManager.postChangeEvent(player, gun);
            com.tacz.guns.advancement.GunRefitTrigger.INSTANCE.trigger(player, refitBefore, gun);
            player.inventoryMenu.broadcastChanges();
            NetworkHandler.sendToClientPlayer(ServerMessageRefreshRefitScreen.INSTANCE, player);
        });
    }
}