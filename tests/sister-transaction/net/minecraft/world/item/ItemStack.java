package net.minecraft.world.item;
public class ItemStack {
    public static final ItemStack EMPTY = new ItemStack(null);
    public final Object item;
    public int count = 1;
    public int components;
    /** ItemUtil#getStack 返回的分离副本标记：改写它会当场失败。 */
    public boolean borrowed;
    public ItemStack(Object item) { this.item = item; }
    public ItemStack(Object item, int count) { this.item = item; this.count = count; }
    public Object getItem() { return item; }
    public int getCount() { return count; }
    public boolean isEmpty() { return item == null || count <= 0; }
    public static boolean isSameItemSameComponents(ItemStack a, ItemStack b) {
        return a.item == b.item && a.components == b.components;
    }
    public ItemStack copy() { ItemStack copy = new ItemStack(item, count); copy.components = components; return copy; }
    public ItemStack copyWithCount(int newCount) {
        if (isEmpty()) return EMPTY;
        ItemStack copy = copy(); copy.count = newCount; return copy;
    }
    public static boolean matches(ItemStack a, ItemStack b) {
        return a.item == b.item && a.count == b.count && a.components == b.components;
    }
}
