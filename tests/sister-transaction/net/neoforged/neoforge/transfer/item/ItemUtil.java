package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;

/**
 * {@code ItemUtil#getStack(ResourceHandler<ItemResource>, int)}：返回**新** stack，
 * 不暴露 handler 内部可变对象（本仓库的替身 ItemStack 用 {@code borrowed} 标记这一契约）。
 */
public final class ItemUtil {
    private ItemUtil() { }

    public static ItemStack getStack(ResourceHandler<ItemResource> handler, int slot) {
        int amount = handler.getAmountAsInt(slot);
        ItemResource resource = handler.getResource(slot);
        if (amount <= 0 || resource.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = resource.toStack(amount);
        stack.borrowed = true;
        return stack;
    }
}
