package com.tacz.guns.entity.sync.core;
import net.minecraft.world.entity.Entity;
public class SyncedEntityData {
 public static SyncedEntityData instance() { return new SyncedEntityData(); }
 public void set(Entity entity, Object key, Object value) { }
}
