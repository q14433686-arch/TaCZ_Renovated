package com.tacz.guns.client.gameplay;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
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
        return IClientPlayerGunOperator.fromLocalPlayer(player).getDataHolder().getCachedAmmoCount(stack, gun);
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

    /** Uncached count for action prediction, so HUD rendering can never decide whether a shot fires. */
    public static int get(LocalPlayer player, ItemStack gunStack, IGun gun) {
        if (!IGunOperator.fromLivingEntity(player).needCheckAmmo()) {
            return MAX_DISPLAY_COUNT;
        }
        if (gun.useDummyAmmo(gunStack)) {
            return Math.max(0, Math.min(gun.getDummyAmmoAmount(gunStack), MAX_DISPLAY_COUNT));
        }
        // The NeoForge AmmoSourceRegistry in this branch currently delegates to this
        // inventory. If it gains external sources, their count contract must be added here.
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
