package net.minecraft.world.item; public class ItemStack { public static final ItemStack EMPTY=new ItemStack(null,0); final Object item; final int component;
 public ItemStack(Object item,int component){this.item=item;this.component=component;} public Object getItem(){return item;} public boolean isEmpty(){return item==null;}
 public static boolean isSameItemSameComponents(ItemStack a,ItemStack b){return a.item==b.item && a.component==b.component;} }
