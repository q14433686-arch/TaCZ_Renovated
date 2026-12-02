package net.minecraft.client;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
public class Minecraft {
 private static final Minecraft INSTANCE = new Minecraft();
 public Level level;
 public LocalPlayer player;
 public Object screen;
 public boolean ending;
 public static Minecraft getInstance() { return INSTANCE; }
 public ClientPacketListener getConnection() { return player == null ? null : player.connection; }
}
