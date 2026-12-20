package net.minecraft.world.entity.player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
public class Player extends net.minecraft.world.entity.LivingEntity {
 public ItemStack hand=ItemStack.EMPTY;
 public final Inventory inventory=new Inventory();
 public Level level;
 public boolean spectator,alive=true,grounded=true,sprinting;
 public float attackCharge=1F,lastAttackStrengthPartial=Float.NaN;
 public Vec3 eyes=new Vec3(1,2,3),look=new Vec3(0,0,1),movement=Vec3.ZERO;
 public Player(boolean client){level=new Level(client);}
 public float getAttackStrengthScale(float partial){lastAttackStrengthPartial=partial;return attackCharge;}
 public ItemStack getMainHandItem(){return hand;}
 public Inventory getInventory(){return inventory;}
 public boolean isSpectator(){return spectator;} public boolean isAlive(){return alive;}
 public Level level(){return level;}
 public int getId(){return 19;}
 public void setSprinting(boolean value){sprinting=value;}
 public Vec3 getEyePosition(){return eyes;} public Vec3 getLookAngle(){return look;}
 public boolean onGround(){return grounded;}
 public void addDeltaMovement(Vec3 v){movement=v;}
 public static class Inventory {public int slot; public int getSelectedSlot(){return slot;}}
}
