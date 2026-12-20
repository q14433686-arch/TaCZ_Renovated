package net.neoforged.neoforge.common;

/** Compile-time substitute, not the real event bus. */
public final class NeoForge {
    public static final Bus EVENT_BUS = new Bus();
    public static final class Bus {
        public java.util.function.Consumer<Object> listener = event -> {};
        public int posts;
        public <T> T post(T event) { posts++; listener.accept(event); return event; }
        public void reset() { posts = 0; listener = event -> {}; }
    }
}
