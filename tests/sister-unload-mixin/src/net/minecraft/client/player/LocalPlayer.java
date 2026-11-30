package net.minecraft.client.player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
/** Descriptors needed by the production LocalPlayerMixin, not a Minecraft implementation. */
public class LocalPlayer extends LivingEntity {
    public int clientUnloads, clientReloads, draws, clientTicks;
    private boolean sprinting;
    public Level level() { return new Level(); }
    public boolean isSprinting() { return sprinting; }
    public void setSprinting(boolean value) { sprinting = value; }
    public void tick() { }
    public void aiStep() { setSprinting(true); }
    public void respawn() { }
}
