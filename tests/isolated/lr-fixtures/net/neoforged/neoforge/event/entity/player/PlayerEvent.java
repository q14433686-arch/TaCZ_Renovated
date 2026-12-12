package net.neoforged.neoforge.event.entity.player;
import net.minecraft.world.entity.player.Player;
public class PlayerEvent {
    private final Player player;
    public PlayerEvent(Player player) { this.player = player; }
    public Player getEntity() { return player; }
    public static final class Clone extends PlayerEvent {
        private final Player original;
        public Clone(Player player, Player original, boolean wasDeath) { super(player); this.original = original; }
        public Player getOriginal() { return original; }
    }
    public static final class PlayerLoggedOutEvent extends PlayerEvent { public PlayerLoggedOutEvent(Player player) { super(player); } }
}
