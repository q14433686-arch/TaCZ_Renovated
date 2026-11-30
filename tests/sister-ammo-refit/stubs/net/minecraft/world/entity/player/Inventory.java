package net.minecraft.world.entity.player;
import net.minecraft.world.item.ItemStack; import java.util.Arrays;
public class Inventory {
 public final ItemStack[] slots=new ItemStack[8]; public int changes; public boolean rejectAdd;
 public Inventory(){Arrays.fill(slots,ItemStack.EMPTY);}
 public int getContainerSize(){return slots.length;} public ItemStack getItem(int slot){return slots[slot];}
 public void setItem(int slot,ItemStack stack){slots[slot]=stack;} public void setChanged(){changes++;}
 public boolean add(ItemStack stack){ if(rejectAdd)return false; for(int i=0;i<slots.length;i++)if(slots[i].isEmpty()){slots[i]=stack;return true;}return false; }
}
