package net.minecraft.network;
import net.minecraft.network.chat.Component;
public class Connection {
 public boolean connected = true;
 public boolean isConnected() { return connected; }
 public void disconnect(Component reason) { connected = false; }
}
