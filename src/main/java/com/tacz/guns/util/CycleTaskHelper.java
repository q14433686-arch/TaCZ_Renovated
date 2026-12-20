package com.tacz.guns.util;

import com.tacz.guns.util.time.GunTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Server-thread scheduler for gun scripts; callbacks may schedule or clear other work. */
public final class CycleTaskHelper {
    private static final List<Cycle> TASKS = new ArrayList<>();
    private static long generation;

    private CycleTaskHelper() {}

    public static void addCycleTask(BooleanSupplier task, long periodMs, int cycles) {
        addCycleTask(task, 0, periodMs, cycles);
    }

    public static void addCycleTask(BooleanSupplier task, long delayMs, long periodMs, int cycles) {
        long now = GunTime.nowMillis();
        Cycle cycle = new Cycle(task, addSaturated(now, Math.max(0, delayMs)), periodMs, cycles, generation);
        if (cycle.tick(now, GunTime.shouldTick())) TASKS.add(cycle);
    }

    public static void tick() {
        if (TASKS.isEmpty()) return;
        // Snapshot before running user callbacks: they can schedule or clear tasks recursively.
        List<Cycle> current = List.copyOf(TASKS);
        TASKS.clear();
        long now = GunTime.nowMillis();
        for (Cycle cycle : current) {
            if (cycle.tick(now, GunTime.shouldTick())) TASKS.add(cycle);
        }
    }

    /** Called on server stop; also invalidates any in-flight snapshot if called reentrantly. */
    public static void clear() {
        generation++;
        TASKS.clear();
    }

    private static long addSaturated(long start, long nonnegative) {
        return start > Long.MAX_VALUE - nonnegative ? Long.MAX_VALUE : start + nonnegative;
    }

    private static final class Cycle {
        private final BooleanSupplier action;
        private final long period, ownerGeneration;
        private long due;
        private int remaining;

        private Cycle(BooleanSupplier action, long due, long period, int cycles, long ownerGeneration) {
            this.action = action;
            this.due = due;
            this.period = Math.max(1, period);
            this.remaining = cycles;
            this.ownerGeneration = ownerGeneration;
        }

        private boolean tick(long now, boolean running) {
            if (ownerGeneration != generation || remaining == 0 || remaining < -1) return false;
            if (!running) return true;
            for (int n = 0; due <= now; n++) {
                boolean keep = action.getAsBoolean();
                if (ownerGeneration != generation || !keep || remaining > 0 && --remaining == 0) return false;
                long next = addSaturated(due, period);
                if (next <= due) return false; // saturated at the end of the clock domain
                due = next;
                // Preserve sub-tick cadence but never replay an unbounded backlog in one tick.
                if (n == 63 && due <= now) {
                    due = addSaturated(now, period);
                    if (due <= now) return false;
                    break;
                }
            }
            return true;
        }
    }
}
