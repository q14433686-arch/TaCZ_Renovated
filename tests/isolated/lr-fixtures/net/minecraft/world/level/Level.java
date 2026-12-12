package net.minecraft.world.level;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;

public class Level {
    private final boolean client;
    private final Map<Integer, Entity> entities = new HashMap<>();
    public Level(boolean client) { this.client = client; }
    public boolean isClientSide() { return client; }
    public Entity getEntity(int id) { return entities.get(id); }
    public void addEntity(int id, Entity entity) { entities.put(id, entity); }
}
