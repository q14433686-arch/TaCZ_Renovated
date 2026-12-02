package net.minecraft.world.entity;
import com.tacz.guns.api.entity.IGunOperator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
public class LivingEntity {
 public IGunOperator operator; private boolean sprinting;
 public boolean alive=true, spectator; public final Level world=new Level(); public ItemStack mainHand=ItemStack.EMPTY;
 public Level level(){return world;} public int getId(){return 1;}
 public boolean isSprinting(){return sprinting;} public void setSprinting(boolean value){sprinting=value;}
 public boolean isCrouching(){return false;} public boolean isAlive(){return alive;} public boolean isSpectator(){return spectator;}
 public ItemStack getMainHandItem(){return mainHand;}
}
