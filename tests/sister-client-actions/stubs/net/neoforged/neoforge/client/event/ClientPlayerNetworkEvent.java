package net.neoforged.neoforge.client.event;
import net.minecraft.client.player.LocalPlayer;
public class ClientPlayerNetworkEvent {
    public static class Clone { private final LocalPlayer old; public Clone(LocalPlayer old) { this.old = old; } public LocalPlayer getOldPlayer() { return old; } }
    public static class LoggingOut { private final LocalPlayer player; public LoggingOut(LocalPlayer player) { this.player = player; } public LocalPlayer getPlayer() { return player; } }
}
