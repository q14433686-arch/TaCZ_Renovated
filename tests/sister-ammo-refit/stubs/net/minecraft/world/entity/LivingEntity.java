package net.minecraft.world.entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
public class LivingEntity {
 public final ServerLevel world = new ServerLevel();
 public boolean needsAmmo = true, alive=true, spectator;
 public Runnable unloadHook = () -> { };
 public boolean isAlive() { return alive; } public boolean isSpectator() { return spectator; }
 public Level level() { return world; }
 public double getX() { return 1; } public double getY() { return 2; } public double getZ() { return 3; }
}
