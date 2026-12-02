package net.minecraft.world.entity.player; import net.minecraft.world.item.ItemStack;
public class Inventory implements net.minecraft.world.Container { // 26.2 原版玩家背包 = 41 槽（36 主背包 + 4 护甲 + 1 副手），与生产常量 PLAYER_INVENTORY_SLOTS 一致。
 public final ItemStack[] slots=new ItemStack[41];
 public Inventory(){java.util.Arrays.fill(slots,ItemStack.EMPTY);} public int changes;
 public int getContainerSize(){return slots.length;} public ItemStack getItem(int slot){return slots[slot];}
 public void setItem(int slot,ItemStack stack){slots[slot]=stack;} public void setChanged(){changes++;} }
