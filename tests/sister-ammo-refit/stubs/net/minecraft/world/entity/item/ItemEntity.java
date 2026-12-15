package net.minecraft.world.entity.item;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
public class ItemEntity {
 public final ItemStack stack;
 public boolean delayed;
 public ItemEntity(ServerLevel level,double x,double y,double z,ItemStack stack) { this.stack=stack; }
 public void setDefaultPickUpDelay() { delayed=true; }
}
