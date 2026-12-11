package com.tacz.guns.compat.iris;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * One-shot registration coordinator, called from the client frame thread before
 * Iris prepares the level. A false result or exception is not a completed attempt.
 * The supplied registrations must themselves tolerate a partial retry. Persistent
 * failures back off by elapsed time, independent of frame rate, up to 60 seconds.
 */
public final class IrisHandAssignmentWarmup {
    private final LongSupplier nanoTime;
    private boolean complete;
    private int failures;
    private boolean retryPending;
    private long retryAtNanos;

    public IrisHandAssignmentWarmup() {
        this(System::nanoTime);
    }

    IrisHandAssignmentWarmup(LongSupplier nanoTime) {
        this.nanoTime = Objects.requireNonNull(nanoTime);
    }

    public boolean isComplete() {
        return complete;
    }

    public boolean run(boolean irisLoaded, BooleanSupplier register) {
        if (complete) return true;
        if (!irisLoaded) return false;
        // Subtraction is safe across System.nanoTime() wraparound for these short delays.
        if (retryPending && nanoTime.getAsLong() - retryAtNanos < 0) return false;
        try {
            if (register.getAsBoolean()) {
                complete = true;
                return true;
            }
        } catch (RuntimeException | LinkageError failure) {
            deferRetry();
            throw failure;
        }
        deferRetry();
        return false;
    }

    /** Try every independent group even if one throws, then preserve the first failure. */
    public static boolean runIndependent(BooleanSupplier... registrations) {
        boolean success = true;
        Throwable first = null;
        for (BooleanSupplier registration : registrations) {
            try {
                success &= registration.getAsBoolean();
            } catch (RuntimeException | LinkageError failure) {
                if (first == null) first = failure;
                else if (first != failure) first.addSuppressed(failure);
            }
        }
        if (first instanceof RuntimeException failure) throw failure;
        if (first instanceof LinkageError failure) throw failure;
        return success;
    }

    private void deferRetry() {
        // Retry one transient failure on the next frame; then 1, 2, 4, ... 60s.
        // Iris itself can log while attempting an assignment, so frame-count-only
        // backoff would still spam at high FPS for a foreign/conflicting mapping.
        failures = Math.min(failures + 1, 8);
        if (failures == 1) {
            retryPending = false;
            return;
        }
        long seconds = Math.min(60, 1L << (failures - 2));
        retryAtNanos = nanoTime.getAsLong() + seconds * 1_000_000_000L;
        retryPending = true;
    }
}
