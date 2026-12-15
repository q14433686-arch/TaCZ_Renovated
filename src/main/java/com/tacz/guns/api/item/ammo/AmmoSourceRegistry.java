package com.tacz.guns.api.item.ammo;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.EmptyItemHandler;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;

/** Selection of optional addon sources, with the normal player inventory as fallback. */
public final class AmmoSourceRegistry {
    private static final CopyOnWriteArrayList<AmmoSourceProvider> PROVIDERS = new CopyOnWriteArrayList<>();
    private static final ThreadLocal<RefundScope> REFUND_SCOPE = new ThreadLocal<>();

    private record RefundScope(LivingEntity shooter, ItemStack gun, Optional<AmmoSource> source, RefundScope previous) { }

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

    /**
     * Register once during common initialization. Providers are process-lifetime callbacks;
     * they must not retain players or worlds. Registration is thread-safe and resolution
     * observes a stable snapshot in registration order.
     */
    public static void register(AmmoSourceProvider provider) {
        PROVIDERS.add(Objects.requireNonNull(provider, "provider"));
    }

    /** First registered provider accepting this entity/gun, without the inventory fallback. */
    public static Optional<AmmoSource> findCustomAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        for (AmmoSourceProvider provider : PROVIDERS) {
            AmmoSource source = provider.findAmmoSource(shooter, gunItem);
            if (source != null) {
                return Optional.of(source);
            }
        }
        return Optional.empty();
    }

    public static AmmoSource getAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        return findCustomAmmoSource(shooter, gunItem).orElse(ENTITY_INVENTORY);
    }

    /**
     * Run a synchronous gun mutation while retaining its original refund destination.
     * An attachment change can itself change which provider accepts the gun; ammunition
     * already loaded must not silently switch to the new destination. Nested scopes and
     * exceptions restore the previous selection. Other source queries remain live.
     */
    public static void withRefundSourceSnapshot(LivingEntity shooter, ItemStack gunItem, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        Optional<AmmoSource> source = findCustomAmmoSource(shooter, gunItem);
        RefundScope previous = REFUND_SCOPE.get();
        REFUND_SCOPE.set(new RefundScope(shooter, gunItem, source, previous));
        try {
            mutation.run();
        } finally {
            if (previous == null) {
                REFUND_SCOPE.remove();
            } else {
                REFUND_SCOPE.set(previous);
            }
        }
    }

    /** Selected custom refund destination, or empty for the ordinary inventory. */
    public static Optional<AmmoSource> findCustomAmmoSourceForRefund(LivingEntity shooter, ItemStack gunItem) {
        for (RefundScope scope = REFUND_SCOPE.get(); scope != null; scope = scope.previous()) {
            if (scope.shooter() == shooter && scope.gun() == gunItem) {
                return scope.source();
            }
        }
        return findCustomAmmoSource(shooter, gunItem);
    }

    /** Clamp a custom source's response; the source itself is responsible for atomic mutation. */
    public static int returnAmmoToSource(AmmoSource source, LivingEntity shooter, ItemStack gunItem, int offered) {
        Objects.requireNonNull(source, "source");
        if (offered <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(offered, source.returnAmmo(shooter, gunItem, offered)));
    }

    /** Empty means normal inventory; a present zero must never fall back to vanilla items. */
    public static OptionalInt returnToCustomSource(LivingEntity shooter, ItemStack gunItem, int offered) {
        Optional<AmmoSource> source = findCustomAmmoSourceForRefund(shooter, gunItem);
        return source.isEmpty() ? OptionalInt.empty()
                : OptionalInt.of(returnAmmoToSource(source.get(), shooter, gunItem, offered));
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

    /**
     * Offer rounds to one already-typed, finite ammo box. Returns only the rounds
     * actually installed. Like extraction, this never mutates a handler-owned stack;
     * unsupported or rejected slots are left unchanged. Callers should settle the
     * corresponding gun immediately after each successful slot replacement.
     *
     * <p>{@code ammoStackSize} and {@code boxStackLimit} are the validated ammo-index
     * stack size and configured box multiplier. Saturation prevents corrupt levels or
     * large configuration values from overflowing the integer component.</p>
     */
    public static int returnAmmoToBox(IItemHandler handler, int slot, Identifier ammoId,
                                      int ammoStackSize, int boxStackLimit, int offered) {
        if (offered <= 0 || ammoId == null || ammoStackSize <= 0 || boxStackLimit <= 0
                || slot < 0 || slot >= handler.getSlots()) {
            return 0;
        }
        ItemStack borrowed = handler.getStackInSlot(slot);
        // Malformed stacks of several boxes cannot safely represent a single component count.
        if (borrowed.isEmpty() || borrowed.getCount() != 1 || !(borrowed.getItem() instanceof IAmmoBox box)) {
            return 0;
        }
        ItemStack expected = borrowed.copy();
        if (box.isCreative(expected) || box.isAllTypeCreative(expected) || !ammoId.equals(box.getAmmoId(expected))) {
            return 0;
        }
        int stored = box.getAmmoCount(expected);
        long multiplier = 1L + box.getAmmoLevel(expected);
        if (stored < 0 || multiplier <= 0 || !canReplaceBox(handler, slot, expected)) {
            return 0;
        }
        long base = Math.min(Integer.MAX_VALUE, (long) ammoStackSize * boxStackLimit);
        long capacity = Math.min(Integer.MAX_VALUE, base * multiplier);
        int accepted = (int) Math.min(offered, Math.max(0L, capacity - stored));
        if (accepted == 0) {
            return 0;
        }
        ItemStack replacement = expected.copy();
        box.setAmmoCount(replacement, stored + accepted);
        // An addon box may clamp or refuse writes; do not credit a change it did not make.
        if (replacement.getCount() != 1 || box.isCreative(replacement) || box.isAllTypeCreative(replacement)
                || !ammoId.equals(box.getAmmoId(replacement)) || box.getAmmoCount(replacement) != stored + accepted) {
            return 0;
        }
        return replaceBox(handler, slot, expected, replacement) ? accepted : 0;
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
