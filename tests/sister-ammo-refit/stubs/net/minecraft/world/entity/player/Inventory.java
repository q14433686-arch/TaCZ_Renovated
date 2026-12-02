package net.minecraft.world.entity.player;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import net.minecraft.world.item.ItemStack;
import java.util.Arrays;
public class Inventory implements net.minecraft.world.Container {
 public final ItemStack[] slots=new ItemStack[41]; public int changes; public boolean rejectAdd;
 // 26.2 的退弹走原版 Inventory#add；本计数器记录「真的交给玩家」的弹药总量。
 public static int handedToPlayer;
 public int ammoCapacity=Integer.MAX_VALUE, ammoInserted, selected;
 public Inventory(){Arrays.fill(slots,ItemStack.EMPTY);}
 public int getSelectedSlot(){return selected;}
 public int getFreeSlot(){for(int i=0;i<slots.length;i++)if(slots[i].isEmpty())return i;return -1;}
 public int getContainerSize(){return slots.length;} public ItemStack getItem(int slot){return slots[slot];}
 public void setItem(int slot,ItemStack stack){slots[slot]=stack;} public void setChanged(){changes++;}
 public boolean add(ItemStack stack){
  if (stack.getItem()==AmmoItemBuilder.AMMO) {
   int accepted=rejectAdd?0:Math.min(ammoCapacity,stack.getCount());
   ammoCapacity-=accepted; ammoInserted+=accepted; handedToPlayer+=accepted;
   stack.setCount(stack.getCount()-accepted); return accepted>0;
  }
  if(rejectAdd)return false;
  for(int i=0;i<slots.length;i++)if(slots[i].isEmpty()){slots[i]=stack;return true;}
  return false;
 }
}
