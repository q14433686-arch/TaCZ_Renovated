package net.minecraft.client;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import net.minecraft.client.player.LocalPlayer;
public class Minecraft implements Executor {
    private static final Minecraft INSTANCE = new Minecraft();
    public LocalPlayer player;
    public Object level;
    public Object connection;
    public GameMode gameMode = new GameMode();
    public boolean paused;
    public final Queue<Runnable> queued = new ConcurrentLinkedQueue<>();
    public static Minecraft getInstance() { return INSTANCE; }
    public Object getConnection() { return connection; }
    public boolean isPaused() { return paused; }
    @Override public void execute(Runnable runnable) { queued.add(runnable); }
    public static class GameMode { public int ensures; public void ensureHasSentCarriedItem() { ensures++; } }
}
