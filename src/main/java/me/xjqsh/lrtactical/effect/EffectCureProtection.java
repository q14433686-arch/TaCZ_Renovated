package me.xjqsh.lrtactical.effect;

import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayDeque;
import java.util.function.Supplier;

/**
 * The 26.3 consume-effect API has no per-effect cure set. Scope the LR exception
 * to built-in consume-effect removals rather than cancelling commands or expiry.
 * Nested calls and exceptions must not leave protection attached to the thread.
 */
public final class EffectCureProtection {
    private static final ThreadLocal<ArrayDeque<LivingEntity>> ACTIVE = new ThreadLocal<>();

    private EffectCureProtection() {
    }

    public static <T> T duringConsume(LivingEntity entity, Supplier<T> operation) {
        ArrayDeque<LivingEntity> stack = ACTIVE.get();
        if (stack == null) {
            stack = new ArrayDeque<>();
            ACTIVE.set(stack);
        }
        stack.push(entity);
        try {
            return operation.get();
        } finally {
            stack.pop();
            if (stack.isEmpty()) {
                ACTIVE.remove();
            }
        }
    }

    public static boolean isActive(LivingEntity entity) {
        ArrayDeque<LivingEntity> stack = ACTIVE.get();
        if (stack == null) {
            return false;
        }
        // LivingEntity equality can be based on network id; use actual identity.
        for (LivingEntity protectedEntity : stack) {
            if (protectedEntity == entity) {
                return true;
            }
        }
        return false;
    }
}
