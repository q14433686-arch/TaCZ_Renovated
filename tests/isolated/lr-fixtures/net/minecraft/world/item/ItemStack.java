package net.minecraft.world.item; public class ItemStack {
 public static final ItemStack EMPTY=new ItemStack(null,0); private final Object item; private final int count;
 public ItemStack(Object item,int count) { this.item=item; this.count=count; }
 public Object getItem() { return item; } public int getCount() { return count; }
}
