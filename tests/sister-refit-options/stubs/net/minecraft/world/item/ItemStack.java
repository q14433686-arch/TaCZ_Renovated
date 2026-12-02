package net.minecraft.world.item;

import net.minecraft.nbt.CompoundTag;

public final class ItemStack {
    public static final ItemStack EMPTY = new ItemStack(null, 0);
    private final Item item;
    private int count;
    private CompoundTag tag = new CompoundTag();

    public ItemStack(Item item, int count) {
        this.item = item;
        this.count = count;
    }

    public static ItemStack of(Item item) {
        return new ItemStack(item, 1);
    }

    public Item getItem() {
        return item == null ? null : item;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public boolean isEmpty() {
        return item == null || count <= 0;
    }

    public CompoundTag customTag() {
        return tag;
    }

    public void setCustomTag(CompoundTag tag) {
        this.tag = tag == null ? new CompoundTag() : tag;
    }

    public ItemStack copy() {
        return new ItemStack(item, count).withTag(tag.copy());
    }

    private ItemStack withTag(CompoundTag copy) {
        this.tag = copy;
        return this;
    }

    /** Component-equality double: same item and same custom data. */
    public boolean matchesComponents(ItemStack other) {
        return other != null && item == other.item && tag.copy().isEmpty() == other.tag.copy().isEmpty()
                && describe().equals(other.describe());
    }

    private String describe() {
        CompoundTag copy = tag.copy();
        return copy.isEmpty() ? "" : copy.toString();
    }
}
