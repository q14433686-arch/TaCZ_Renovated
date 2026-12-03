package net.minecraft.world;
import net.minecraft.world.item.ItemStack;import java.util.Arrays;
public class SimpleContainer {public ItemStack[] slots;public SimpleContainer(int n){slots=new ItemStack[n];Arrays.fill(slots,ItemStack.EMPTY);}
public void setItem(int i,ItemStack s){slots[i]=s;}public ItemStack getItem(int i){return slots[i];} }
