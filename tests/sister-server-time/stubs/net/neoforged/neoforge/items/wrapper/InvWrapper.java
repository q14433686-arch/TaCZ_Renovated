package net.neoforged.neoforge.items.wrapper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
public class InvWrapper implements IItemHandlerModifiable {
    private final Inventory inventory;
    public InvWrapper(Inventory inventory) { this.inventory = inventory; }
    public int getSlots() { return inventory.getContainerSize(); }
    public ItemStack getStackInSlot(int slot) { return inventory.getItem(slot); }
    public ItemStack extractItem(int slot,int amount,boolean simulate) { return ItemStack.EMPTY; }
    public void setStackInSlot(int slot,ItemStack stack) { inventory.setItem(slot, stack); }
    public Inventory getInv() { return inventory; }
}
