package net.minecraft.world.level;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;

public class Level {
    private final boolean client;
    private final Map<Integer, Entity> entities = new HashMap<>();
    public Level(boolean client) { this.client = client; }
    public boolean isClientSide() { return client; }
    public final java.util.List<net.minecraft.sounds.SoundEvent> sounds = new java.util.ArrayList<>();
    public void playLocalSound(double x,double y,double z,net.minecraft.sounds.SoundEvent sound,
                               net.minecraft.sounds.SoundSource source,float volume,float pitch,boolean delayed) { sounds.add(sound); }
    public Entity getEntity(int id) { return entities.get(id); }
    public void addEntity(int id, Entity entity) { entities.put(id, entity); }
}
