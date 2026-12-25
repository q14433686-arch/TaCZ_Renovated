package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.util.GunAttachmentChange;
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

public class ClientMessageUnloadAttachment implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientMessageUnloadAttachment> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "client_unload_attachment")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageUnloadAttachment> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, message -> message.gunSlotIndex,
        ByteBufCodecs.STRING_UTF8.map(s -> AttachmentType.valueOf(s.toUpperCase(java.util.Locale.ROOT)),
                t -> t.name().toLowerCase(java.util.Locale.ROOT)), message -> message.attachmentType,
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
            // 1.2.0：枪槽必须是当前手持槽，且不允许卸 NONE。
            if (message.gunSlotIndex != inventory.getSelectedSlot() || message.attachmentType == AttachmentType.NONE) {
                return;
            }
            ItemStack gunItem = inventory.getItem(message.gunSlotIndex);
            IGun gun = IGun.getIGunOrNull(gunItem);
            if (gun == null || gun.hasAttachmentLock(gunItem)) {
                return;
            }
            ItemStack attachmentItem = gun.getAttachment(gunItem, message.attachmentType).copy();
            if (attachmentItem.isEmpty()) return;
            var before = gunItem.copy();
            var candidate = GunAttachmentChange.stageUnload(gun, gunItem, message.attachmentType);
            if (candidate == null || !GunAttachmentChange.applyAndReturn(player, gunItem, before, candidate, attachmentItem)) return;
            AttachmentPropertyManager.postChangeEvent(player, gunItem);
            if (message.attachmentType == AttachmentType.EXTENDED_MAG) {
                gun.dropAllAmmo(player, gunItem);
            }
            GunRefitTrigger.INSTANCE.trigger(player, before, gunItem);
            player.inventoryMenu.broadcastChanges();
            NetworkHandler.sendToClientPlayer(ServerMessageRefreshRefitScreen.INSTANCE, player);
            GunMod.LOGGER.debug("WP③ C2S unload attachment gunSlot={} type={}",
                    message.gunSlotIndex, message.attachmentType);
        });
    }
}
