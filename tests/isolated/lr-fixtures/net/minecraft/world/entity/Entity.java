package net.minecraft.world.entity;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** A per-object attachment substitute; the loader's registry and sync are not modeled. */
public class Entity {
    public float moveDist;
    public boolean grounded, crouching;
    private final Map<Supplier<?>, Object> attachments = new IdentityHashMap<>();
    public boolean onGround() { return grounded; }
    public boolean isCrouching() { return crouching; }
    @SuppressWarnings("unchecked")
    public <T> T getData(Supplier<T> type) { return (T) attachments.computeIfAbsent(type, ignored -> type.get()); }
    @SuppressWarnings("unchecked")
    public <T> Optional<T> getExistingData(Supplier<T> type) { return Optional.ofNullable((T) attachments.get(type)); }
    @SuppressWarnings("unchecked")
    public <T> T removeData(Supplier<T> type) { return (T) attachments.remove(type); }
}
