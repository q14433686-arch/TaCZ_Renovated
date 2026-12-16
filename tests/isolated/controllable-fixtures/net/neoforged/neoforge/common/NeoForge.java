package net.neoforged.neoforge.common;
import java.util.*;
import java.util.function.Consumer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
public final class NeoForge {
    public static final Bus EVENT_BUS = new Bus();
    public static final class Bus {
        public final List<Consumer<ClientTickEvent.Pre>> ticks = new ArrayList<>();
        public void addListener(Consumer<ClientTickEvent.Pre> listener) { ticks.add(listener); }
        public void tick() { ticks.forEach(listener -> listener.accept(new ClientTickEvent.Pre())); }
    }
}
