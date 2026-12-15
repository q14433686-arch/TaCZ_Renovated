package net.neoforged.neoforge.items.wrapper;
import net.neoforged.neoforge.items.IItemHandlerModifiable; import net.minecraft.world.entity.player.Inventory; import net.minecraft.world.item.ItemStack;
public class InvWrapper implements IItemHandlerModifiable { private final Inventory inv; public InvWrapper(Inventory inv){this.inv=inv;}
 public int getSlots(){return inv.getContainerSize();} public ItemStack getStackInSlot(int slot){return inv.getItem(slot);}
 public ItemStack extractItem(int slot,int amount,boolean simulate){return ItemStack.EMPTY;}
 public void setStackInSlot(int slot,ItemStack stack){inv.setItem(slot,stack);} public Inventory getInv(){return inv;} }
