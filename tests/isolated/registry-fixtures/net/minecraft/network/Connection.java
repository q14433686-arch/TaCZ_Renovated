package net.minecraft.network;
import net.minecraft.network.chat.Component;
public class Connection {
    public volatile Component disconnectReason;
    public void disconnect(Component reason) { disconnectReason = reason; }
}
