package com.tacz.guns.entity.shooter;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import java.util.function.Supplier;

public final class GunScriptGuard {
    private GunScriptGuard() {}
    public static void run(ShooterDataHolder data, LivingEntity shooter, Identifier gunId, String operation, Runnable action) {
        action.run();
    }
    public static <T> T run(ShooterDataHolder data, LivingEntity shooter, Identifier gunId, String operation, Supplier<T> action, T fallback) {
        T value = action.get();
        return value == null ? fallback : value;
    }
}
