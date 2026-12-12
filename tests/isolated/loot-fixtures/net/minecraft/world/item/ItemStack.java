package net.minecraft.world.item;
public record ItemStack(String item, int count, int maxStackSize, boolean enabled) {
    public ItemStack(String item, int count) { this(item, count, 64, true); }
    public ItemStack copyWithCount(int newCount) { return new ItemStack(item, newCount, maxStackSize, enabled); }
}
