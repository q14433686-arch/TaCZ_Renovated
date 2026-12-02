package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.item.ItemStack;

/**
 * 一种物品（<b>不含数量</b>）的资源视图。
 *
 * <p>真实 26.2 的 {@code ItemResource} 带数据组件；这里的替身只按「物品」判等：
 * 本仓库这四个夹具的 {@code ItemStack} 替身对「组件」的建模各不相同
 * （{@code data} / {@code components} / {@code ammoCount…}），而且生产代码判等
 * 组件的唯一入口是 {@code ItemStack#matches}，不依赖 {@code ItemResource#equals}。
 * 数量始终由 handler 单独保存，这一点与真实 API 一致。</p>
 */
public final class ItemResource {
    private static final ItemResource EMPTY = new ItemResource(null);

    private final Object item;

    private ItemResource(Object item) {
        this.item = item;
    }

    public static ItemResource of(ItemStack stack) {
        return stack == null || stack.isEmpty() ? EMPTY : new ItemResource(stack.getItem());
    }

    public static ItemResource empty() {
        return EMPTY;
    }

    public boolean isEmpty() {
        return item == null;
    }

    public ItemStack toStack(int amount) {
        return isEmpty() ? ItemStack.EMPTY : new ItemStack(item, amount);
    }

    public ItemStack toStack() {
        return toStack(1);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ItemResource resource && resource.item == item;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(item);
    }

    @Override
    public String toString() {
        return isEmpty() ? "ItemResource[EMPTY]" : "ItemResource[" + item + "]";
    }
}
