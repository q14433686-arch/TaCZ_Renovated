package net.neoforged.neoforge.registries;

import net.minecraft.resources.Identifier;
import java.util.function.Supplier;

public final class DeferredHolder<R, T extends R> {
    private final Identifier id;
    private final Supplier<? extends T> factory;
    private T value;
    DeferredHolder(Identifier id, Supplier<? extends T> factory) { this.id = id; this.factory = factory; }
    public Identifier getId() { return id; }
    public T value() { if (value == null) value = factory.get(); return value; }
}
