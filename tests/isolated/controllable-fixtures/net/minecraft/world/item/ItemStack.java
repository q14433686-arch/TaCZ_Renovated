package net.minecraft.world.item;
public final class ItemStack {
    private final Object item;
    public ItemStack(Object item) { this.item = item; }
    public Object getItem() { return item; }
}
