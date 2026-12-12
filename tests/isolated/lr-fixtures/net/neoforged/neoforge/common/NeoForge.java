package net.neoforged.neoforge.common;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
public final class NeoForge {
    public static final Bus EVENT_BUS = new Bus();
    public static final class Bus {
        public final List<Consumer<Object>> listeners = new ArrayList<>();
        @SuppressWarnings("unchecked") public <T> void addListener(Consumer<T> listener) {
            listeners.add((Consumer<Object>) (Consumer<?>) listener);
        }
        public void fire(int index, Object event) { listeners.get(index).accept(event); }
    }
}
