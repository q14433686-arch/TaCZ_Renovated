package net.neoforged.neoforge.event;
import net.minecraft.world.item.ItemStack;
/** Minimal cancellable fixture; the real menu and event bus are not involved. */
public class AnvilUpdateEvent {
 private final ItemStack left,right;
 private boolean canceled;
 public AnvilUpdateEvent(ItemStack left,ItemStack right){this.left=left;this.right=right;}
 public ItemStack getLeft(){return left.copy();}
 public ItemStack getRight(){return right.copy();}
 public void setCanceled(boolean value){canceled=value;}
 public boolean isCanceled(){return canceled;}
}
