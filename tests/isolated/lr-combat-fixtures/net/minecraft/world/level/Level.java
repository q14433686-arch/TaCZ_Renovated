package net.minecraft.world.level;

/** Sound/world substitute, not a running Minecraft level. */
public class Level {
    private final boolean client;
    public int sounds;
    public Level(boolean client) { this.client = client; }
    public boolean isClientSide() { return client; }
    public void playSound(Object except, double x, double y, double z, Object sound,
                          Object source, float volume, float pitch) { sounds++; }
}
