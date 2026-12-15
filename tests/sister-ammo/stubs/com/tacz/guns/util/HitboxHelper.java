package com.tacz.guns.util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
public final class HitboxHelper { public static AABB getFixedBoundingBox(Entity entity, Entity owner) { return entity.getBoundingBox(); } }
