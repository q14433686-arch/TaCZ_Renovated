package net.neoforged.neoforge.common;
public class NeoForge {
    public static final Bus EVENT_BUS = new Bus();
    public static class Bus { public void post(Object event) { } }
}
