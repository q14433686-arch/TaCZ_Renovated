package net.minecraft.world.entity.player;

import net.minecraft.world.level.Level;
import java.util.concurrent.atomic.AtomicInteger;

/** Only the identity and side behavior needed by the LR state fixture. */
public class Player extends net.minecraft.world.entity.LivingEntity {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();
    public int entityId = NEXT_ID.incrementAndGet();
    public Level currentLevel = new Level(false);
    public Level level() { return currentLevel; }
    @Override public boolean equals(Object other) { return other instanceof Player player && player.entityId == entityId; }
    @Override public int hashCode() { return entityId; }
}
