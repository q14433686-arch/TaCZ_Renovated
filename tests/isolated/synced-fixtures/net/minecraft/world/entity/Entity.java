package net.minecraft.world.entity;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
/** ID equality, but attachments belong to each object. No event bus or NeoForge sync. */
public class Entity implements IAttachmentHolder {
    private final Map<AttachmentType<?>, Object> attachments = new IdentityHashMap<>();
    public int id = 1;
    public Level level = new Level(false);
    public Level level() { return level; }
    public int getId() { return id; }
    @SuppressWarnings("unchecked") public <T> T getData(Supplier<AttachmentType<T>> type) {
        AttachmentType<T> key = type.get();
        return (T) attachments.computeIfAbsent(key, unused -> key.factory().get());
    }
    @SuppressWarnings("unchecked") public <T> Optional<T> getExistingData(Supplier<AttachmentType<T>> type) {
        return Optional.ofNullable((T) attachments.get(type.get()));
    }
    public <T> boolean hasData(Supplier<AttachmentType<T>> type) { return attachments.containsKey(type.get()); }
    @SuppressWarnings("unchecked") public <T> T setData(Supplier<AttachmentType<T>> type, T value) {
        return (T) attachments.put(type.get(), value);
    }
    @SuppressWarnings("unchecked") public <T> T removeData(Supplier<AttachmentType<T>> type) {
        return (T) attachments.remove(type.get());
    }
    @Override public boolean equals(Object other) { return other instanceof Entity e && id == e.id; }
    @Override public int hashCode() { return id; }
}
