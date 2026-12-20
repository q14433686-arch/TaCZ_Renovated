package net.minecraft.world.entity.player;

import net.minecraft.world.level.Level;
import java.util.concurrent.atomic.AtomicInteger;

/** Only the identity and side behavior needed by the LR state fixture. */
public class Player extends net.minecraft.world.entity.Avatar {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();
    public int entityId = NEXT_ID.incrementAndGet();
    public Level currentLevel = new Level(false);
    public Level level() { return currentLevel; }
    public net.minecraft.world.item.ItemStack mainHand=net.minecraft.world.item.ItemStack.EMPTY;
    public net.minecraft.world.item.ItemStack getMainHandItem(){return mainHand;}
    public boolean spectator;
    public boolean isSpectator(){return spectator;}
    public net.minecraft.world.phys.Vec3 position(){return net.minecraft.world.phys.Vec3.ZERO;}
    public Object getVehicle(){return null;}
    @Override public boolean equals(Object other) { return other instanceof Player player && player.entityId == entityId; }
    @Override public int hashCode() { return entityId; }
}
