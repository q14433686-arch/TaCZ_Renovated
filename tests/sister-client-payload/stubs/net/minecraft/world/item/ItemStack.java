package net.minecraft.world.item;

/** 夹具替身：搜索树索引只读列表，不需要真实物品语义。 */
public class ItemStack {
    public static final ItemStack EMPTY = new ItemStack(null);
    private final Object item;
    public ItemStack() { this(null); }
    public ItemStack(Object item) { this.item = item; }
    public Object getItem() { return item; }
    public boolean isEmpty() { return item == null; }
    public ItemStack copy() { return new ItemStack(item); }
}
