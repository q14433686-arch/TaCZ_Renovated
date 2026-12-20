package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.util.SlotAdapterHelper;
import com.tacz.guns.util.VariantHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Select (or clear) a pack-defined variant or slot adapter for the mounted attachment.
 *
 * <p>This is a separate optional C2S channel: a peer that never advertises it keeps the
 * pre-1.2 refit behaviour and is never sent a payload it cannot decode. The server re-derives
 * the gun, its slot and the currently synced indexes, so the client's IDs are only ever a
 * <b>selection</b>, never trusted state.</p>
 *
 * <p>Validation runs on a detached copy first and the live stack is written only after the
 * copy round-trips through the gun. A pack whose variant/adapter data is missing, or an option
 * that is no longer offered, therefore rejects instead of writing a partial selection.</p>
 */
public record ClientMessageSelectRefitOption(int gunSlot, AttachmentType slot, Kind kind,
                                             @Nullable Identifier selection) implements CustomPacketPayload {
    public enum Kind {VARIANT, ADAPTER}

    public static final Type<ClientMessageSelectRefitOption> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "c2s_select_refit_option"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageSelectRefitOption> STREAM_CODEC =
            StreamCodec.ofMember(ClientMessageSelectRefitOption::write, ClientMessageSelectRefitOption::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(gunSlot);
        buf.writeEnum(slot);
        buf.writeEnum(kind);
        buf.writeBoolean(selection != null);
        if (selection != null) buf.writeIdentifier(selection);
    }

    private static ClientMessageSelectRefitOption read(RegistryFriendlyByteBuf buf) {
        int gunSlot = buf.readVarInt();
        AttachmentType slot = buf.readEnum(AttachmentType.class);
        Kind kind = buf.readEnum(Kind.class);
        Identifier selection = buf.readBoolean() ? buf.readIdentifier() : null;
        return new ClientMessageSelectRefitOption(gunSlot, slot, kind, selection);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClientMessageSelectRefitOption message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
                return;
            }
            var inventory = player.getInventory();
            // Only the selected hotbar slot is ever refitted, and only if it still holds one gun.
            if (message.gunSlot < 0 || message.gunSlot >= 9 || message.gunSlot >= inventory.getContainerSize()
                    || inventory.getSelectedSlot() != message.gunSlot) {
                return;
            }
            ItemStack gun = inventory.getItem(message.gunSlot);
            IGun iGun = IGun.getIGunOrNull(gun);
            if (iGun == null || gun.getCount() != 1) {
                return;
            }
            ItemStack before = gun.copy();
            if (!message.apply(gun)) {
                return;
            }
            AttachmentPropertyManager.postChangeEvent(player, gun);
            GunRefitTrigger.INSTANCE.trigger(player, before, gun);
            player.inventoryMenu.broadcastChanges();
            NetworkHandler.sendToClientPlayer(ServerMessageRefreshRefitScreen.INSTANCE, player);
        });
    }

    /** Rejects structurally impossible requests before touching any resource index. */
    public boolean isWellFormed() {
        return slot != null && slot != AttachmentType.NONE && kind != null;
    }

    /**
     * Validates on a detached copy, then commits the same deterministic change to {@code live}.
     *
     * @return false without modifying {@code live} when the request is not currently valid
     */
    public boolean apply(ItemStack live) {
        if (live == null || !isWellFormed()) {
            return false;
        }
        IGun gun = IGun.getIGunOrNull(live);
        if (gun == null || gun.hasAttachmentLock(live) || !gun.allowAttachmentType(live, slot)) {
            return false;
        }

        ItemStack probe = live.copy();
        ItemStack mounted = gun.getAttachment(probe, slot);
        IAttachment mountedPart = mounted.isEmpty() ? null : IAttachment.getIAttachmentOrNull(mounted);
        if (!mounted.isEmpty() && (mountedPart == null || mountedPart.getType(mounted) != slot)) {
            // The mounted stack disagrees with the slot it was found in: do not guess.
            return false;
        }
        Identifier mountedId = mountedPart == null ? null : mountedPart.getAttachmentId(mounted);

        if (kind == Kind.VARIANT) {
            if (mountedId == null) {
                // A variant describes an attachment item; there is nothing to describe on an empty slot.
                return false;
            }
            if (selection != null) {
                var index = TimelessAPI.getCommonAttachmentVariantIndex(selection).orElse(null);
                if (index == null || !index.appliesTo(mountedId)) {
                    return false;
                }
            }
            ItemStack edited = mounted.copy();
            if (selection == null) {
                VariantHelper.removeVariant(edited);
            } else {
                VariantHelper.setVariant(edited, selection);
            }
            gun.installAttachment(probe, edited);
            ItemStack readback = gun.getAttachment(probe, slot);
            IAttachment readPart = IAttachment.getIAttachmentOrNull(readback);
            if (readPart == null || !mountedId.equals(readPart.getAttachmentId(readback))
                    || !Objects.equals(selection, VariantHelper.getVariant(readback))) {
                // The gun did not keep the part as edited; refuse rather than diverge.
                return false;
            }
            ItemStack livePart = gun.getAttachment(live, slot);
            if (selection == null) {
                VariantHelper.removeVariant(livePart);
            } else {
                VariantHelper.setVariant(livePart, selection);
            }
            gun.installAttachment(live, livePart);
            return true;
        }

        if (kind == Kind.ADAPTER) {
            if (selection == null) {
                // Clearing is only safe while the mounted part is still directly allowed.
                if (mountedId != null && !SlotAdapterHelper.allowsDirectAttachment(probe, mountedId)) {
                    return false;
                }
                SlotAdapterHelper.removeSlotAdapter(live, slot);
                return SlotAdapterHelper.getSlotAdapter(live, slot) == null;
            }
            boolean offered = SlotAdapterHelper.getAvailableSlotAdapters(probe, slot).stream()
                    .anyMatch(entry -> entry.getKey().equals(selection)
                            && (mountedId == null || entry.getValue().allowsAttachment(mountedId)));
            if (!offered) {
                return false;
            }
            SlotAdapterHelper.setSlotAdapter(live, slot, selection);
            if (!selection.equals(SlotAdapterHelper.getSelectedAvailableSlotAdapter(live, slot))) {
                // Re-derive from the committed stack: a selection that is not effective would
                // silently leave the slot in its previous state.
                SlotAdapterHelper.removeSlotAdapter(live, slot);
                return false;
            }
            return true;
        }
        return false;
    }
}
