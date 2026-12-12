package net.minecraft.client.multiplayer;
import net.minecraft.network.Connection;
public class ClientPacketListener {
 private final Connection connection; public ClientPacketListener(Connection connection) { this.connection=connection; }
 public Connection getConnection() { return connection; }
 public Object enabledFeatures() { return "features"; }
}
