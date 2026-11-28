package net.minecraft.world.entity;
import com.tacz.guns.api.entity.IGunOperator; import net.minecraft.world.level.Level;
public class LivingEntity {
 public IGunOperator operator; private boolean sprinting;
 public Level level(){return new Level();} public int getId(){return 1;}
 public boolean isSprinting(){return sprinting;} public void setSprinting(boolean value){sprinting=value;}
 public boolean isCrouching(){return false;}
}
