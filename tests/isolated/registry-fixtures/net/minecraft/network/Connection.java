package net.minecraft.network;
import net.minecraft.network.chat.Component;
public class Connection {
    public volatile Component disconnectReason;
    public volatile boolean connected = true;
    public boolean isConnected() { return connected; }
    public void disconnect(Component reason) { disconnectReason = reason; connected = false; }
}
