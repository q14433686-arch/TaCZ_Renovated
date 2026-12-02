package net.neoforged.neoforge.items.wrapper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
public class EmptyItemHandler implements IItemHandler {
    public static final EmptyItemHandler INSTANCE = new EmptyItemHandler();
    public int getSlots() { return 0; }
    public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
    public ItemStack extractItem(int slot,int amount,boolean simulate) { return ItemStack.EMPTY; }
}
