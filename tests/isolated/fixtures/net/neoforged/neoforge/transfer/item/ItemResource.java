package net.neoforged.neoforge.transfer.item;
import java.util.Objects; import net.minecraft.world.item.ItemStack;
public class ItemResource {final ItemStack stack; private ItemResource(ItemStack s){stack=s.copyWithCount(s.isEmpty()?0:1);}
 public static ItemResource of(ItemStack s){return new ItemResource(s);} public boolean isEmpty(){return stack.isEmpty();}
 public ItemStack toStack(int n){return stack.copyWithCount(n);}
 @Override public boolean equals(Object o){if(!(o instanceof ItemResource r))return false;return stack.item==r.stack.item&&stack.getComponentsPatch().equals(r.stack.getComponentsPatch())&&Objects.equals(stack.ammoId,r.stack.ammoId)&&stack.boxAmmo==r.stack.boxAmmo&&stack.boxLevel==r.stack.boxLevel&&stack.creative==r.stack.creative&&stack.all==r.stack.all;}
 @Override public int hashCode(){return Objects.hash(stack.item,stack.getComponentsPatch(),stack.ammoId,stack.boxAmmo,stack.boxLevel,stack.creative,stack.all);} }
