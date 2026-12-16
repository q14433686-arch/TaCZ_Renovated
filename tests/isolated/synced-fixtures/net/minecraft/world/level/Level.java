package net.minecraft.world.level;
public class Level {
    private final boolean client;
    public Level(boolean client) { this.client = client; }
    public boolean isClientSide() { return client; }
}
