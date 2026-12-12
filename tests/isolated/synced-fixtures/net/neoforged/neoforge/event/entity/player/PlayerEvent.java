package net.neoforged.neoforge.event.entity.player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
public class PlayerEvent {
    public record StartTracking(Player entity, Entity target) {
        public Player getEntity() { return entity; }
        public Entity getTarget() { return target; }
    }
    public record Clone(Player entity, Player original, boolean wasDeath) {
        public Player getEntity() { return entity; }
        public Player getOriginal() { return original; }
        public boolean isWasDeath() { return wasDeath; }
    }
}
