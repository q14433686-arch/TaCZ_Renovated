package net.minecraft.server.level;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
public class ServerLevel extends Level {
 public final List<ItemEntity> spawned = new ArrayList<>();
 public int acceptedLimit = Integer.MAX_VALUE;
 public Runnable onAdd;
 public boolean addFreshEntity(ItemEntity entity) {
  if (onAdd != null) onAdd.run();
  if (spawned.size() >= acceptedLimit) return false;
  spawned.add(entity);
  return true;
 }
}
