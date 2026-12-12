package net.minecraft.world.entity.player;
import net.minecraft.world.entity.LivingEntity;
public class Player extends LivingEntity {
    public boolean spectator,shift;
    public boolean isAlive(){return true;} public boolean mayBuild(){return true;}
    public boolean isSpectator(){return spectator;} public boolean isShiftKeyDown(){return shift;}
}
