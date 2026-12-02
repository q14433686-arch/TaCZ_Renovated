package net.neoforged.neoforge.client.event;
public class ClientPauseChangeEvent {
    public static class Post { private final boolean paused; public Post(boolean paused) { this.paused = paused; } public boolean isPaused() { return paused; } }
}
