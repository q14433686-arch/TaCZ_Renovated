package net.minecraft.world.item.component;
import java.util.function.Consumer; import net.minecraft.core.component.DataComponentType; import net.minecraft.nbt.CompoundTag; import net.minecraft.world.item.ItemStack;
/** Models Minecraft 1.21.11's immutable CustomData and copy-on-update behavior. */
public final class CustomData {
 private final CompoundTag tag; private CustomData(CompoundTag value){tag=value;}
 public boolean isEmpty(){return tag.isEmpty();} public CompoundTag copyTag(){return tag.copy();}
 @Override public boolean equals(Object other){return other instanceof CustomData c && tag.equals(c.tag);}
 @Override public int hashCode(){return tag.hashCode();}
 public static void update(DataComponentType<CustomData> key,ItemStack stack,Consumer<CompoundTag> action){
  CustomData current=stack.get(key); CompoundTag next=current==null?new CompoundTag():current.copyTag(); action.accept(next);
  if(next.isEmpty())stack.remove(key);else stack.set(key,new CustomData(next));
 }
}
