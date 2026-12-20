package com.tacz.guns.util;

import com.google.common.collect.Lists;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * 延迟执行的工具类
 */
@OnlyIn(Dist.CLIENT)
public final class DelayedTask {
    public static LinkedList<BooleanSupplier> SUPPLIERS = Lists.newLinkedList();
    private static boolean ticking;
    private static long generation;

    private DelayedTask() {
    }

    /**
     * Runs at most one step per queued task on the client thread. A callback may add
     * more tasks, clear the world, or cause a nested client tick; none of those may
     * advance an old task twice or continue a cleared session's snapshot.
     */
    public static void tick() {
        if (ticking) {
            return;
        }
        ticking = true;
        long expectedGeneration = generation;
        try {
            for (BooleanSupplier task : new ArrayList<>(SUPPLIERS)) {
                if (generation != expectedGeneration) {
                    break;
                }
                if (!SUPPLIERS.contains(task)) {
                    continue;
                }
                boolean complete = task.getAsBoolean();
                if (generation != expectedGeneration) {
                    break;
                }
                if (complete) {
                    SUPPLIERS.remove(task);
                }
            }
        } finally {
            ticking = false;
        }
    }

    /** Discard pending tasks and invalidate a snapshot currently being processed. */
    public static void clear() {
        generation++;
        SUPPLIERS.clear();
    }

    public static void add(final Runnable runnable, final int delayedTick) {
        final int[] tickArray = {delayedTick};
        SUPPLIERS.add(() -> {
            if (--tickArray[0] < 0) {
                runnable.run();
                return true;
            }
            return false;
        });
    }

    public static void add(final Consumer<Integer> consumer, final int delayedTick, final int times) {
        final int[] tickArray = {delayedTick};
        SUPPLIERS.add(() -> {
            if (--tickArray[0] < 0) {
                consumer.accept(times);
                return true;
            }
            return false;
        });
    }
}
