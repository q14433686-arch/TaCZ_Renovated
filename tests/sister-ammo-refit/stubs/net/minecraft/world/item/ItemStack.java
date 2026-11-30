package net.minecraft.world.item;
public class ItemStack {
 public static final ItemStack EMPTY=new ItemStack(null,0);
 private final Object item; private int count;
 public ItemStack(Object item) { this(item,1); }
 public ItemStack(Object item,int count) { this.item=item; this.count=count; }
 public Object getItem() { return item; } public int getCount() { return item==null?0:count; }
 public boolean isEmpty() { return item==null || count<=0; }
 public ItemStack copy() { return new ItemStack(item,count); }
 public static boolean matches(ItemStack a,ItemStack b) { return a.item==b.item && a.count==b.count; }
}
