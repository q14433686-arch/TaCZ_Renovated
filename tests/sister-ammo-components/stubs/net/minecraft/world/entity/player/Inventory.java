package net.minecraft.world.entity.player; import net.minecraft.world.item.ItemStack;
public class Inventory { public final ItemStack[] slots={ItemStack.EMPTY,ItemStack.EMPTY}; public int changes;
 public int getContainerSize(){return slots.length;} public ItemStack getItem(int slot){return slots[slot];}
 public void setItem(int slot,ItemStack stack){slots[slot]=stack;} public void setChanged(){changes++;} }
