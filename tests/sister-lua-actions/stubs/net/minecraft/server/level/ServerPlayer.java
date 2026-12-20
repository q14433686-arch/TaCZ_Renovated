package net.minecraft.server.level;
import net.minecraft.world.entity.player.Player;
public class ServerPlayer extends Player {
    public static class Connection { public void send(Object packet) { } }
    public final Connection connection = new Connection();
    public boolean creative;
    public boolean isCreative() { return creative; }
}
