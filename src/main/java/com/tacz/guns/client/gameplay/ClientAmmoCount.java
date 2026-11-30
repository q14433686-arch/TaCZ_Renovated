package com.tacz.guns.client.gameplay;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Read-only inventory-ammo prediction; drawing the HUD must not edit the gun stack. */
public final class ClientAmmoCount {
    public static final int MAX_DISPLAY_COUNT = 9999;

    private ClientAmmoCount() {
    }

    public static int getCached(LocalPlayer player, ItemStack stack, IGun gun) {
        // Providers may identify the actual held stack. A first-person renderer can pass
        // an equivalent copy; never let that copy select an unrelated fallback inventory.
        ItemStack sourceStack = isLocalHeld(player, stack) ? player.getMainHandItem() : stack;
        return IClientPlayerGunOperator.fromLocalPlayer(player).getDataHolder().getCachedAmmoCount(sourceStack, gun);
    }

    /**
     * A first-person attachment may receive a copy of the held stack. Compare components,
     * not object identity, but never attribute an unrelated or old stack to this player.
     */
    public static boolean isLocalHeld(LocalPlayer player, ItemStack stack) {
        return player != null && player == Minecraft.getInstance().player && stack != null && !stack.isEmpty()
                && ItemStack.isSameItemSameComponents(stack, player.getMainHandItem());
    }

    /** Magazine value for the local held gun (or a render copy); the chamber is separate. */
    public static int magazine(LocalPlayer player, ItemStack stack, IGun gun) {
        return isLocalHeld(player, stack) && gun.useInventoryAmmo(stack)
                ? getCached(player, stack, gun) : gun.getCurrentAmmoCount(stack);
    }

    /** Uncached display count. Unknown custom counts show availability as zero or one. */
    public static int get(LocalPlayer player, ItemStack gunStack, IGun gun) {
        return count(player, gunStack, gun, 1);
    }

    /**
     * Uncached burst prediction. A custom source reporting only availability cannot be
     * treated as exactly one round: optimistically animate up to the burst size while the
     * server remains authoritative. Providers can opt in to an exact count.
     */
    public static int getForPrediction(LocalPlayer player, ItemStack gunStack, IGun gun, int burstSize) {
        int limit = Math.max(0, burstSize);
        return Math.min(limit, count(player, gunStack, gun, limit));
    }

    private static int count(LocalPlayer player, ItemStack gunStack, IGun gun, int unknownWhenAvailable) {
        if (!IGunOperator.fromLivingEntity(player).needCheckAmmo()) {
            return MAX_DISPLAY_COUNT;
        }
        if (gun.useDummyAmmo(gunStack)) {
            return Math.max(0, Math.min(gun.getDummyAmmoAmount(gunStack), MAX_DISPLAY_COUNT));
        }
        var custom = AmmoSourceRegistry.findCustomAmmoSource(player, gunStack);
        if (custom.isPresent()) {
            var source = custom.get();
            var exact = source.getAvailableAmmoCount(player, gunStack);
            if (exact.isPresent()) {
                return Math.max(0, Math.min(exact.getAsInt(), MAX_DISPLAY_COUNT));
            }
            return source.hasAmmo(player, gunStack) ? Math.min(unknownWhenAvailable, MAX_DISPLAY_COUNT) : 0;
        }
        int count = 0;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunStack, stack)) {
                count += Math.min(Math.max(0, stack.getCount()), MAX_DISPLAY_COUNT - count);
            }
            if (stack.getItem() instanceof IAmmoBox box && box.isAmmoBoxOfGun(gunStack, stack)) {
                if (box.isAllTypeCreative(stack) || box.isCreative(stack)) {
                    return MAX_DISPLAY_COUNT;
                }
                count += Math.min(Math.max(0, box.getAmmoCount(stack)), MAX_DISPLAY_COUNT - count);
            }
            if (count >= MAX_DISPLAY_COUNT) {
                return MAX_DISPLAY_COUNT;
            }
        }
        return count;
    }
}
