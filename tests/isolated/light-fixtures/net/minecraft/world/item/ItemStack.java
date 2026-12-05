package net.minecraft.world.item;
public class ItemStack { public Item item; public boolean empty; public ItemStack(Item i){item=i;} public Item getItem(){return item;} public boolean isEmpty(){return empty;} public boolean is(Item i){return item==i;} public ItemStack copyWithCount(int n){return this;} }
