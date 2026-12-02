package net.minecraft.core.registries;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.EntityType;
public final class BuiltInRegistries {
    public static final Registry<Block> BLOCK = new Registry<>();
    public static final Registry<EntityType> ENTITY_TYPE = new Registry<>();
    public static final class Registry<T> {
        private final Map<T, Identifier> ids = new IdentityHashMap<>();
        public void register(T value, String name) { ids.put(value, Identifier.parse(name)); }
        public Optional<ResourceKey<T>> getResourceKey(T value) { return Optional.ofNullable(ids.get(value)).map(ResourceKey::new); }
        public Identifier getKey(T value) { return ids.getOrDefault(value, Identifier.parse("minecraft:pig")); }
    }
}
