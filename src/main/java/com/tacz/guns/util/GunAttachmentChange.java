package com.tacz.guns.util;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/** Stages attachment writes on a copy and settles any physical item before reporting success. */
public final class GunAttachmentChange {
    private GunAttachmentChange() {}

    public static @Nullable ItemStack stageInstall(IGun gun, ItemStack original, ItemStack part, AttachmentType type) {
        if (original.isEmpty() || part.isEmpty()) return null;
        ItemStack candidate = original.copy();
        // Custom IGun implementations must not mutate the inventory's input stack while staging.
        gun.installAttachment(candidate, part.copy());
        ItemStack installed = gun.getAttachment(candidate, type);
        if (!sameGunCount(original, candidate) || !ItemStack.matches(part, installed)) return null;
        return candidate;
    }

    public static @Nullable ItemStack stageUnload(IGun gun, ItemStack original, AttachmentType type) {
        if (original.isEmpty()) return null;
        ItemStack candidate = original.copy();
        gun.unloadAttachment(candidate, type);
        ItemStack installed = gun.getAttachment(candidate, type);
        if (!sameGunCount(original, candidate) || !installed.isEmpty()) return null;
        return candidate;
    }

    private static boolean sameGunCount(ItemStack original, ItemStack candidate) {
        return !candidate.isEmpty() && candidate.getItem() == original.getItem()
                && candidate.getCount() == original.getCount();
    }

    /** Replace the complete component patch, retaining the live stack object used by in-flight gun actions. */
    public static void apply(ItemStack live, ItemStack candidate) {
        if (!sameGunCount(live, candidate)) throw new IllegalArgumentException("gun identity/count changed");
        ((PatchedDataComponentMap) live.getComponents()).restorePatch(candidate.getComponentsPatch());
    }

    /** Return the complete attachment or leave the original gun unchanged. */
    public static boolean applyAndReturn(ServerPlayer player, ItemStack live, ItemStack before,
                                         ItemStack candidate, ItemStack attachment) {
        ResourceHandler<ItemResource> inventory = PlayerInventoryWrapper.of(player);
        return applyAndReturn(live, before, candidate, attachment, inventory,
                player.getInventory().getSelectedSlot(), stack -> toss(player, stack));
    }

    // Package-visible for isolated tests: a full inventory either accepts the entire attachment
    // or receives no change; an overflow attempt owns the whole stack, not a partial remainder.
    static boolean applyAndReturn(ItemStack live, ItemStack before, ItemStack candidate, ItemStack attachment,
                                  ResourceHandler<ItemResource> inventory, int gunSlot, Predicate<ItemStack> overflow) {
        if (!ItemStack.matches(live, before) || !sameGunCount(live, candidate)) return false;
        if (attachment.isEmpty() || VirtualOemAttachment.isMarked(attachment)) {
            apply(live, candidate);
            return true;
        }

        ItemResource resource = ItemResource.of(attachment);
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = 0;
            // Stack into main inventory or the occupied offhand, then use empty main slots.
            // Never enlist the live gun or armor slots in the transaction.
            for (int pass = 0; pass < 2 && inserted < attachment.getCount(); pass++) {
                for (int i = 0; i < inventory.size() && inserted < attachment.getCount(); i++) {
                    if (i == gunSlot || (i >= Inventory.INVENTORY_SIZE && (i != Inventory.SLOT_OFFHAND || pass == 1))
                            || inventory.getResource(i).isEmpty() != (pass == 1)) continue;
                    inserted += inventory.insert(i, resource, attachment.getCount() - inserted, transaction);
                }
            }
            if (inserted == attachment.getCount() && ItemStack.matches(live, before)) {
                apply(live, candidate);
                transaction.commit();
                return true;
            }
        }

        // One legal stack can be transferred to the world atomically. For malformed stacks
        // requiring multiple entities, refuse the change rather than lose or duplicate items.
        if (attachment.getCount() > attachment.getMaxStackSize() || !ItemStack.matches(live, before)) return false;
        apply(live, candidate);
        boolean transferred = false;
        try {
            transferred = overflow.test(attachment.copy());
            return transferred;
        } finally {
            if (!transferred) {
                // An event listener may have changed the stack count while deciding whether to cancel.
                live.setCount(before.getCount());
                apply(live, before);
            }
        }
    }

    private static boolean toss(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.level();
        // 26.2's three-argument drop performs vanilla launch/ownership setup and
        // spawning. Capture that spawn, then settle the cancellable toss exactly once.
        net.minecraft.world.entity.item.ItemEntity entity;
        var previous = player.captureDrops(new java.util.ArrayList<>());
        try {
            entity = player.drop(stack, false, false);
        } finally {
            player.captureDrops(previous);
        }
        if (entity == null) return false;
        var event = new ItemTossEvent(entity, player);
        return !NeoForge.EVENT_BUS.post(event).isCanceled() && level.addFreshEntity(event.getEntity());
    }
}
