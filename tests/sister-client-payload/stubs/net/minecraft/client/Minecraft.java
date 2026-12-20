package net.minecraft.client;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;

/** 26.2 客户端主类：level 是 ClientLevel，界面走 gui.screen()，另有 options。 */
public class Minecraft {
    private static final Minecraft INSTANCE = new Minecraft();
    public ClientLevel level;
    public LocalPlayer player;
    public final Gui gui = new Gui();
    public final Options options = new Options();
    public boolean ending;
    public static Minecraft getInstance() { return INSTANCE; }
    public final ParticleEngine particleEngine = new ParticleEngine();
    public static class ParticleEngine {
        public void createParticle(Object option, double x, double y, double z, double vx, double vy, double vz) {}
    }
    public ClientPacketListener getConnection() { return player == null ? null : player.connection; }
}
