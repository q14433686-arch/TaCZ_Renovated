package com.tacz.guns.util.time;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ClientGunTimeTest {
    @Test void pauseAndEpochDoNotChangeTheAuthoritativeClock() {
        var raw = new AtomicLong();
        var client = new ClientGunTime.Clock(raw::get, 1000);
        var server = new GunTime.Clock(raw::get);
        raw.addAndGet(10_000_000);
        client.setPaused(true);
        long visual = client.nowMillis(), authoritative = server.now();
        raw.addAndGet(500_000_000);
        assertEquals(visual, client.nowMillis());
        assertEquals(500_000_000, server.now() - authoritative);
        client.invalidateEpoch();
        assertEquals(1, client.epoch());
        assertTrue(client.isPaused());
        client.resetEpoch();
        assertFalse(client.isPaused());
        assertEquals(2, client.epoch());
        assertEquals(visual, client.nowMillis());
    }
}
