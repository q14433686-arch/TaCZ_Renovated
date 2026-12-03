package com.tacz.guns.client.resource;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Real CPU scheduling behavior only; does not exercise renderer or game resource reload. */
class DisplayBakeContractTest {
    @Test void concurrentRequestAndBlockingAccessExecuteTheLoaderOnlyOnce() throws Exception {
        var bakeWorker = Executors.newSingleThreadExecutor();
        var callers = Executors.newFixedThreadPool(8);
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var entered = new CountDownLatch(8);
        var loads = new AtomicInteger();
        try {
            var bake = new DisplayBake<>(bakeWorker, () -> true, () -> {
                loads.incrementAndGet();
                started.countDown();
                try {
                    if (!release.await(20, TimeUnit.SECONDS)) throw new IllegalStateException("loader timed out");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
                return "ready";
            }, e -> fail("Unexpected loader exception", e));
            bake.request();
            assertTrue(started.await(10, TimeUnit.SECONDS));
            var futures = new ArrayList<java.util.concurrent.Future<String>>();
            for (int i = 0; i < 8; i++) {
                futures.add(callers.submit(() -> {
                    entered.countDown();
                    bake.request();
                    return bake.loadNow();
                }));
            }
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            assertNull(bake.ready()); // A pending task must not block a render collector.
            release.countDown();
            for (var result : futures) assertEquals("ready", result.get(10, TimeUnit.SECONDS));
            assertEquals(1, loads.get());
            assertEquals("ready", bake.ready());
        } finally {
            release.countDown();
            callers.shutdownNow();
            bakeWorker.shutdownNow();
        }
    }
}
