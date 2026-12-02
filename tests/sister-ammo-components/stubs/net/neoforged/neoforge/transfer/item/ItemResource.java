package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.item.ItemStack;

/**
 * 一种物品（<b>不含数量</b>）的资源视图。
 *
 * <p>真实 26.2 的 {@code ItemResource} 带数据组件；这里的替身用一个模板 stack 承载
 * 组件（{@code toStack} 克隆它再改数量），判等只按「物品」—— 本仓库这四个夹具的
 * {@code ItemStack} 替身对组件的建模各不相同，而生产代码判等组件的唯一入口是
 * {@code ItemStack#matches}，不依赖 {@code ItemResource#equals}。数量始终由 handler
 * 单独保存，这一点与真实 API 一致。</p>
 */
public final class ItemResource {
    private static final ItemResource EMPTY = new ItemResource(null, ItemStack.EMPTY);

    private final Object item;
    /** 仅用于 toStack 的组件模板；不含「数量」语义。 */
    private final ItemStack prototype;

    private ItemResource(Object item, ItemStack prototype) {
        this.item = item;
        this.prototype = prototype;
    }

    public static ItemResource of(ItemStack stack) {
        return stack == null || stack.isEmpty() ? EMPTY : new ItemResource(stack.getItem(), stack.copy());
    }

    public static ItemResource empty() {
        return EMPTY;
    }

    public boolean isEmpty() {
        return item == null;
    }

    public ItemStack toStack(int amount) {
        if (isEmpty()) {
            return ItemStack.EMPTY;
        }
        // copyWithCount 保留组件、只换数量；不能 new ItemStack(item, n)，那会把手里的
        // 数据组件（弹药盒余量等）丢掉。
        return prototype.copyWithCount(amount);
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
