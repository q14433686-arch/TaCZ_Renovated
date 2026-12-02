package com.tacz.guns.network.message;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Best-effort rollback of item components if an attachment setter refuses or fails. */
final class RefitTransaction {
    private RefitTransaction() { }

    static void restoreGun(Inventory inventory, int slot, ItemStack live, ItemStack before) {
        // Do not overwrite an inventory slot that an addon replaced independently.
        if (inventory.getItem(slot) == live && !ItemStack.matches(live, before)) {
            inventory.setItem(slot, before);
        }
    }
}
