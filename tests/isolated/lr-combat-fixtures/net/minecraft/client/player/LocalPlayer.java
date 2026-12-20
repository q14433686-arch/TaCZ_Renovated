package net.minecraft.client.player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
public class LocalPlayer extends net.minecraft.world.entity.player.Player {
 public int swings;
 public LocalPlayer(){super(true);}
 public ItemStack getItemInHand(InteractionHand hand){return getMainHandItem();}
 public void swing(InteractionHand hand,Object animation,boolean send){swings++;}
}
