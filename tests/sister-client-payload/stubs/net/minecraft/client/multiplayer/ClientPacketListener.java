package net.minecraft.client.multiplayer;

import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;

/** 26.2：{@code searchTrees} 是字段，不是方法。 */
public class ClientPacketListener implements ICommonPacketListener {
    public final Connection connection;
    public final SessionSearchTrees searchTrees = new SessionSearchTrees();
    public ClientPacketListener(Connection connection) { this.connection = connection; }
    public Connection getConnection() { return connection; }
    public void disconnect(Component reason) { connection.disconnect(reason); }
    public Object enabledFeatures() { return new Object(); }
    public SessionSearchTrees searchTrees() { return searchTrees; }
}
