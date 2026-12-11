package com.tacz.guns.compat.iris;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/** Ordering simulation only: neither the Iris mixin nor a render backend is loaded here. */
class IrisHandAssignmentWarmupTest {
    enum Key { HAND_CUTOUT, HAND_TRANSLUCENT, ENTITIES_EYES_TRANS }

    @Test void registersBeforeTheFirstSimulatedIrisPreparationAndKeepsBothPhases() {
        var warmup = new IrisHandAssignmentWarmup();
        Map<String, Key> assignments = new LinkedHashMap<>();
        assertTrue(warmup.run(true, () -> {
            assignments.put("scope", Key.HAND_CUTOUT);
            assignments.put("illuminated-hand", Key.HAND_CUTOUT);
            assignments.put("snowstorm-hand", Key.HAND_CUTOUT);
            assignments.put("emissive", Key.ENTITIES_EYES_TRANS);
            return true;
        }));
        List<String> prepared = new ArrayList<>();
        var visit = IrisWorldPhase.<String>withAlternates(
                (pipeline, key) -> prepared.add(pipeline + ":" + key),
                pipeline -> !pipeline.equals("emissive"));
        assignments.forEach(visit::accept);
        assertEquals(List.of("scope:HAND_CUTOUT", "scope:HAND_TRANSLUCENT",
                "illuminated-hand:HAND_CUTOUT", "illuminated-hand:HAND_TRANSLUCENT",
                "snowstorm-hand:HAND_CUTOUT", "snowstorm-hand:HAND_TRANSLUCENT",
                "emissive:ENTITIES_EYES_TRANS"), prepared);
        assertTrue(warmup.isComplete());
        assertTrue(warmup.run(true, () -> fail("successful warmup must not repeat each frame")));
    }

    @Test void absentIrisDoesNotConsumeTheOpportunityToRegister() {
        var warmup = new IrisHandAssignmentWarmup();
        assertFalse(warmup.run(false, () -> fail("must not load Iris-specific materials")));
        assertFalse(warmup.isComplete());
        var calls = new ArrayList<String>();
        assertTrue(warmup.run(true, () -> { calls.add("registered"); return true; }));
        assertEquals(List.of("registered"), calls);
        assertTrue(warmup.isComplete());
    }

    @Test void thrownInitializationIsNotMarkedCompleteAndCanRetryIdempotently() {
        var warmup = new IrisHandAssignmentWarmup();
        var registered = new java.util.LinkedHashSet<String>();
        assertThrows(IllegalStateException.class, () -> warmup.run(true, () -> {
            registered.add("scope");
            throw new IllegalStateException("synthetic material failure");
        }));
        assertFalse(warmup.isComplete());
        assertTrue(warmup.run(true, () -> {
            registered.add("scope");
            registered.add("hand particles");
            return true;
        }));
        assertEquals(java.util.Set.of("scope", "hand particles"), registered);
        assertTrue(warmup.isComplete());
    }

    @Test void unsuccessfulBooleanIsNotMistakenForCompletion() {
        var warmup = new IrisHandAssignmentWarmup();
        assertFalse(warmup.run(true, () -> false));
        assertFalse(warmup.isComplete());
        assertTrue(warmup.run(true, () -> true));
        assertTrue(warmup.isComplete());
    }

    @Test void persistentFailuresBackOffByElapsedTimeButEventuallyRetry() {
        var now = new AtomicLong();
        var warmup = new IrisHandAssignmentWarmup(now::get);
        var calls = new AtomicInteger();
        java.util.function.BooleanSupplier fail = () -> { calls.incrementAndGet(); return false; };
        assertFalse(warmup.run(true, fail));
        assertFalse(warmup.run(true, fail)); // a single transient failure can retry immediately
        for (int frame = 0; frame < 10_000; frame++) assertFalse(warmup.run(true, fail));
        assertEquals(2, calls.get(), "a high frame rate must not trigger reflection or Iris warnings");
        now.addAndGet(999_999_999L);
        assertFalse(warmup.run(true, fail));
        assertEquals(2, calls.get());
        now.incrementAndGet();
        assertFalse(warmup.run(true, fail));
        assertEquals(3, calls.get());
        for (int seconds = 0; seconds < 300; seconds++) {
            now.addAndGet(1_000_000_000L);
            assertFalse(warmup.run(true, fail));
        }
        assertTrue(calls.get() > 3 && calls.get() < 20, "persistent failures must have a bounded rate");
        now.addAndGet(60_000_000_000L);
        assertTrue(warmup.run(true, () -> true), "the retry delay must have a finite upper bound");
    }

    @Test void nanoTimeWraparoundDoesNotDisableTheRetry() {
        var now = new AtomicLong(Long.MAX_VALUE - 500_000_000L);
        var warmup = new IrisHandAssignmentWarmup(now::get);
        assertFalse(warmup.run(true, () -> false));
        assertFalse(warmup.run(true, () -> false));
        now.addAndGet(999_999_999L);
        assertFalse(warmup.run(true, () -> fail("deadline has not arrived")));
        now.incrementAndGet();
        assertTrue(warmup.run(true, () -> true));
    }

    @Test void throwingOneRegistrationDoesNotPreventOtherGroupsFromRunning() {
        var warmup = new IrisHandAssignmentWarmup();
        var visited = new ArrayList<String>();
        var first = new LinkageError("first material unavailable");
        var second = new IllegalStateException("third material unavailable");
        var thrown = assertThrows(LinkageError.class, () -> warmup.run(true,
                () -> IrisHandAssignmentWarmup.runIndependent(
                        () -> { visited.add("first"); throw first; },
                        () -> { visited.add("second"); return true; },
                        () -> { visited.add("third"); throw second; },
                        () -> { visited.add("fourth"); return false; })));
        assertSame(first, thrown);
        assertArrayEquals(new Throwable[]{second}, thrown.getSuppressed());
        assertEquals(List.of("first", "second", "third", "fourth"), visited);
        assertFalse(warmup.isComplete());
        assertTrue(warmup.run(true, () -> IrisHandAssignmentWarmup.runIndependent(() -> true, () -> true)));
    }
}
