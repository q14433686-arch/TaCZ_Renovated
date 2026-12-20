package net.minecraft.world.level;
import net.minecraft.world.entity.Entity;
public class Level {
 public final java.util.Map<Integer, Entity> entities = new java.util.HashMap<>();
 public Entity getEntity(int id) { return entities.get(id); }
 public net.minecraft.core.HolderLookup.Provider registryAccess() { return new net.minecraft.core.HolderLookup.Provider(); }
}
