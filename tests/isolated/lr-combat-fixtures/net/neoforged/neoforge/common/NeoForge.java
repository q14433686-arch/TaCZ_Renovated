package net.neoforged.neoforge.common;

/** Compile-time substitute, not the real event bus. */
public final class NeoForge {
    public static final Bus EVENT_BUS = new Bus();
    public static final class Bus { public <T> T post(T event) { return event; } }
}
