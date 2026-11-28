package com.tacz.guns.api.item.ammo;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.EmptyItemHandler;

public final class AmmoSourceRegistry {
    private static final AmmoSource ENTITY_INVENTORY = new AmmoSource() {
        @Override
        public boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
            return AmmoSourceRegistry.hasAmmo(handler(shooter), gunItem);
        }

        @Override
        public int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount) {
            return AmmoSourceRegistry.consumeAmmo(handler(shooter), gunItem, requestedAmount);
        }
    };

    private AmmoSourceRegistry() {
    }

    /**
     * Explicit opt-in for handlers which can atomically replace an ammo-box stack.
     * Merely implementing NeoForge's IItemHandlerModifiable is not enough: its setter
     * is not a general-purpose API and may reject an unexpected call.
     *
     * <p>The snapshots passed to these methods are detached copies. The query must not
     * mutate anything. The replacement method must atomically compare the current slot
     * (including count and components) with {@code expected}, install {@code replacement}
     * only if allowed, and return true exactly when installed. On false it must leave the
     * slot unchanged. Both methods run on the inventory's owning game thread.</p>
     */
    public interface AmmoBoxSlotHandler extends IItemHandler {
        boolean canReplaceAmmoBox(int slot, ItemStack expected);
        boolean replaceAmmoBox(int slot, ItemStack expected, ItemStack replacement);
    }

    private static IItemHandler handler(LivingEntity shooter) {
        if (shooter instanceof Player player) {
            return new InvWrapper(player.getInventory());
        }
        return EmptyItemHandler.INSTANCE;
    }

    public static AmmoSource getAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        return ENTITY_INVENTORY;
    }

    public static boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
        return getAmmoSource(shooter, gunItem).hasAmmo(shooter, gunItem);
    }

    public static int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }
        int consumed = getAmmoSource(shooter, gunItem).consumeAmmo(shooter, gunItem, requestedAmount);
        return Math.max(0, Math.min(consumed, requestedAmount));
    }

    /**
     * Checks usable sources without mutating them. Finite ammo boxes need the standard
     * player-inventory wrapper or an {@link AmmoBoxSlotHandler}; other handlers can still
     * supply extractable loose ammo or creative boxes.
     */
    public static boolean hasAmmo(IItemHandler itemHandler, ItemStack gunItem) {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack ammoStack = itemHandler.getStackInSlot(i);
            if (ammoStack.isEmpty()) {
                continue;
            }
            if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                ItemStack extractable = itemHandler.extractItem(i, 1, true);
                if (!extractable.isEmpty() && extractable.getItem() instanceof IAmmo extractedAmmo
                        && extractedAmmo.isAmmoOfGun(gunItem, extractable)) {
                    return true;
                }
            }
            if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)
                    && (ammoBox.isCreative(ammoStack) || ammoBox.isAllTypeCreative(ammoStack)
                    || ammoBox.getAmmoCount(ammoStack) > 0 && canReplaceBox(itemHandler, i, ammoStack))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Consumes loose items via extraction and finite boxes via an explicitly supported,
     * copied stack replacement. Unrecognized handlers are skipped for finite boxes rather
     * than mutating a stack returned by {@link IItemHandler#getStackInSlot(int)}.
     */
    public static int consumeAmmo(IItemHandler itemHandler, ItemStack gunItem, int requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }
        int remaining = requestedAmount;
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack ammoStack = itemHandler.getStackInSlot(i);
            if (ammoStack.isEmpty()) {
                continue;
            }
            if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                ItemStack extracted = itemHandler.extractItem(i, remaining, false);
                remaining -= Math.min(remaining, Math.max(0, extracted.getCount()));
                if (remaining <= 0) {
                    break;
                }
            }
            if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)) {
                // Both kinds of creative boxes are infinite. Never mutate their components
                // (not even on AllTypeCreative, whose accessor also returns MAX_VALUE).
                if (ammoBox.isCreative(ammoStack) || ammoBox.isAllTypeCreative(ammoStack)) {
                    return requestedAmount;
                }
                // IItemHandler#getStackInSlot explicitly forbids mutating its result.
                // A finite box needs a supported atomic slot replacement; a generic
                // extract/mutate/reinsert operation could lose the box on rejection.
                ItemStack expected = ammoStack.copy();
                if (!canReplaceBox(itemHandler, i, expected)) {
                    continue;
                }
                int boxAmmoCount = Math.max(0, ammoBox.getAmmoCount(expected));
                int extractCount = Math.min(boxAmmoCount, remaining);
                if (extractCount == 0) {
                    continue;
                }
                int remainCount = boxAmmoCount - extractCount;
                ItemStack replacement = expected.copy();
                ammoBox.setAmmoCount(replacement, remainCount);
                if (remainCount == 0) {
                    ammoBox.setAmmoId(replacement, DefaultAssets.EMPTY_AMMO_ID);
                }
                if (replaceBox(itemHandler, i, expected, replacement)) {
                    remaining -= extractCount;
                    if (remaining <= 0) {
                        break;
                    }
                }
            }
        }
        return requestedAmount - remaining;
    }

    private static boolean canReplaceBox(IItemHandler handler, int slot, ItemStack expected) {
        if (handler instanceof AmmoBoxSlotHandler boxes) {
            return boxes.canReplaceAmmoBox(slot, expected.copy());
        }
        Inventory inventory = vanillaPlayerInventory(handler);
        return inventory != null && ItemStack.matches(inventory.getItem(slot), expected);
    }

    private static boolean replaceBox(IItemHandler handler, int slot, ItemStack expected, ItemStack replacement) {
        if (handler instanceof AmmoBoxSlotHandler boxes) {
            return boxes.replaceAmmoBox(slot, expected.copy(), replacement);
        }
        Inventory inventory = vanillaPlayerInventory(handler);
        if (inventory == null || !ItemStack.matches(inventory.getItem(slot), expected)) {
            return false;
        }
        inventory.setItem(slot, replacement);
        // InvWrapper#setStackInSlot does not call setChanged; explicit notification is
        // needed both for inventory synchronization and the client count cache's version.
        inventory.setChanged();
        return true;
    }

    /** Only the known vanilla player-inventory wrapper has a safe implicit replacement. */
    private static Inventory vanillaPlayerInventory(IItemHandler handler) {
        if (handler.getClass() == InvWrapper.class) {
            var inventory = ((InvWrapper) handler).getInv();
            if (inventory.getClass() == Inventory.class) {
                return (Inventory) inventory;
            }
        }
        return null;
    }
}
