package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** {@code VanillaContainerWrapper#of(Container)}：与容器 0..size-1 槽一一对应的视图。 */
public final class VanillaContainerWrapper implements ResourceHandler<ItemResource> {
    /** 本仓的替身物品都没有「最大堆叠」字段，统一按原版 64 处理。 */
    private static final int MAX_STACK = 64;

    private final Container container;

    private VanillaContainerWrapper(Container container) {
        this.container = container;
    }

    public static ResourceHandler<ItemResource> of(Container container) {
        return new VanillaContainerWrapper(container);
    }

    @Override
    public int size() {
        return container.getContainerSize();
    }

    @Override
    public ItemResource getResource(int slot) {
        return ItemResource.of(container.getItem(slot));
    }

    @Override
    public int getAmountAsInt(int slot) {
        ItemStack stack = container.getItem(slot);
        return stack.isEmpty() ? 0 : stack.getCount();
    }

    @Override
    public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
        ItemStack current = container.getItem(slot);
        if (amount <= 0 || current.isEmpty() || !ItemResource.of(current).equals(resource)) {
            return 0;
        }
        int extracted = Math.min(amount, current.getCount());
        ItemStack remainder = extracted >= current.getCount()
                ? ItemStack.EMPTY : current.copyWithCount(current.getCount() - extracted);
        transaction.stage(() -> {
            container.setItem(slot, remainder);
            container.setChanged();
        });
        return extracted;
    }

    @Override
    public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) {
        ItemStack current = container.getItem(slot);
        if (amount <= 0 || resource.isEmpty()) {
            return 0;
        }
        if (!current.isEmpty() && !ItemResource.of(current).equals(resource)) {
            return 0;
        }
        int have = current.isEmpty() ? 0 : current.getCount();
        int inserted = Math.min(amount, MAX_STACK - have);
        if (inserted <= 0) {
            return 0;
        }
        ItemStack replacement = resource.toStack(have + inserted);
        transaction.stage(() -> {
            container.setItem(slot, replacement);
            container.setChanged();
        });
        return inserted;
    }

    /** 仅测试替身：拿回被包装的容器，便于断言直写结果。 */
    public static Container containerOf(ResourceHandler<ItemResource> handler) {
        return handler instanceof VanillaContainerWrapper wrapper ? wrapper.container : null;
    }
}
