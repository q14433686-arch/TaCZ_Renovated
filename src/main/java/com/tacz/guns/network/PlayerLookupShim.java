package com.tacz.guns.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Fabric 的 {@code PlayerLookup} 替代品：只保留本仓实际用到的「谁在跟踪这个实体」。
 */
public final class PlayerLookupShim {
    private PlayerLookupShim() {
    }

    public static Collection<net.minecraft.server.level.ServerPlayer> tracking(Entity entity) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            return serverLevel.players();
        }
        return Collections.emptyList();
    }
}
