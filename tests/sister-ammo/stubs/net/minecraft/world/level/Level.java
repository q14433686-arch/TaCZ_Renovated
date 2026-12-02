package net.minecraft.world.level;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
public final class Level {
    public final List<Entity> entities = new ArrayList<>();
    public int destroyed;
    public boolean drops;
    public Entity destroyOwner;
    public List<Entity> getEntities(Entity excluded, AABB box, Predicate<Entity> predicate) { return entities.stream().filter(e -> e != excluded && predicate.test(e)).toList(); }
    public boolean destroyBlock(BlockPos pos, boolean drops, Entity owner) { destroyed++; this.drops=drops; destroyOwner=owner; return true; }
}
