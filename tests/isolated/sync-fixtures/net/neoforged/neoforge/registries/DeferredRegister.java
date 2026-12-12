package net.neoforged.neoforge.registries;

import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Simulates simple lookup/alias behavior; it does not run the NeoForge registry or event bus. */
public final class DeferredRegister<T> {
    private final String namespace;
    private final Map<Identifier, DeferredHolder<T, ? extends T>> entries = new HashMap<>();
    private final Map<Identifier, Identifier> aliases = new HashMap<>();
    private DeferredRegister(String namespace) { this.namespace = namespace; }
    public static <T> DeferredRegister<T> create(Object registry, String namespace) {
        return new DeferredRegister<>(namespace);
    }
    public <I extends T> DeferredHolder<T, I> register(String path, Supplier<? extends I> factory) {
        Identifier id = Identifier.fromNamespaceAndPath(namespace, path);
        DeferredHolder<T, I> holder = new DeferredHolder<>(id, factory);
        entries.put(id, holder);
        return holder;
    }
    public void addAlias(Identifier from, Identifier to) { aliases.put(from, to); }
    public T lookup(Identifier id) {
        DeferredHolder<T, ? extends T> entry = entries.get(id);
        if (entry == null) entry = entries.get(aliases.get(id));
        return entry == null ? null : entry.value();
    }
}
