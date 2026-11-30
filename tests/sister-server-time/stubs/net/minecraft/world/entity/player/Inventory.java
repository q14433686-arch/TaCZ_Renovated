package net.minecraft.world.entity.player;
import net.minecraft.world.item.ItemStack;
public class Inventory {
    public int selected;
    public int version;
    public final ItemStack[] slots = new ItemStack[9];
    public Inventory() { java.util.Arrays.fill(slots, ItemStack.EMPTY); }
    public int getSelectedSlot() { return selected; }
    public int getContainerSize() { return slots.length; }
    public int getTimesChanged() { return version; }
    public void setChanged() { version++; }
    public ItemStack getItem(int slot) { return slots[slot]; }
    // Like Minecraft 1.21.11, setItem itself does not mark the inventory changed.
    public void setItem(int slot, ItemStack stack) { slots[slot] = stack; }
}
