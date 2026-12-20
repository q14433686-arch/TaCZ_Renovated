package net.minecraft.world.item; import net.minecraft.world.item.component.CustomData;
public class ItemStack { public static final ItemStack EMPTY = new ItemStack(null); private final Object item; public ItemStack(Object i){item=i;} public Object getItem(){return item;} public boolean isEmpty(){return item==null;} public CustomData get(Object key){return null;} }
