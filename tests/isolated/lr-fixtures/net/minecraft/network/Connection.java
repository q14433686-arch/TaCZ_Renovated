package net.minecraft.network;
public final class Connection {
    private final boolean memory;
    private boolean connected = true;
    public Connection(boolean memory) { this.memory = memory; }
    public boolean isMemoryConnection() { return memory; }
    public boolean isConnected() { return connected; }
    public void disconnect() { connected = false; }
}
