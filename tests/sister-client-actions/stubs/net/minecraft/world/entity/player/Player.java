package net.minecraft.world.entity.player;
import net.minecraft.world.entity.LivingEntity;
public class Player extends LivingEntity {
    public final Inventory inventory = new Inventory();
    public final net.minecraft.world.level.Level world = new net.minecraft.world.level.Level();
    public int tickCount; public boolean alive=true, spectator, sprinting;
    public Inventory getInventory() { return inventory; }
    public net.minecraft.world.level.Level level() { return world; }
    public boolean isAlive() { return alive; } public boolean isSpectator() { return spectator; }
    public boolean isSprinting() { return sprinting; }
}
