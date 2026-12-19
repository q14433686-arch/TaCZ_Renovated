package me.xjqsh.lrtactical.compat.pal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static me.xjqsh.lrtactical.compat.pal.LrPalMovementExtract.*;
import static org.junit.jupiter.api.Assertions.*;

/** Actual movement-layer method bodies with a synthetic asset store and PAL controller. */
class LrPalMovementContractTest {
    private final Identifier file = new Identifier("example:bat");
    private final AbstractClientPlayer player = new AbstractClientPlayer();
    private final Animation old = new Animation();
    private PlayerAnimationController upper;

    @BeforeEach void setup() {
        LrPalMovementExtract.reset();
        upper = attach(player, Layer.UPPER, old);
        PalAssetManager.INSTANCE.put(file, "idle", old);
    }

    @Test void namedButMissingClipStopsThePriorLayerOnce() {
        request(player, Layer.UPPER, file, "missing_walk", 4);
        request(player, Layer.UPPER, file, "missing_walk", 4);
        assertEquals(1, upper.requests.size());
        assertNull(upper.requests.get(0).next());
        assertEquals(4, upper.requests.get(0).fadeTicks());
    }

    @Test void returningToSameClipReplacesAQueuedStop() {
        request(player, Layer.UPPER, file, null, 4);
        assertEquals(1, upper.requests.size());
        assertNull(upper.requests.get(0).next());
        // PAL may still report the prior clip active until its next render step.
        request(player, Layer.UPPER, file, "idle", 4);
        assertEquals(2, upper.requests.size());
        assertSame(old, upper.requests.get(1).next());
        // The stop mark must have been cleared so a later stop can be requested.
        request(player, Layer.UPPER, file, null, 4);
        assertEquals(3, upper.requests.size());
        assertNull(upper.requests.get(2).next());
    }

    @Test void unchangedActiveClipIsNotRestartedOnEveryTick() {
        request(player, Layer.UPPER, file, "idle", 4);
        request(player, Layer.UPPER, file, "idle", 4);
        assertTrue(upper.requests.isEmpty());
    }

    @Test void inactiveControllerRestartsEvenWhenLastReportedClipMatches() {
        upper.active = false;
        request(player, Layer.UPPER, file, "idle", 4);
        assertEquals(1, upper.requests.size());
        assertSame(old, upper.requests.get(0).next());
    }

    @Test void aNewAssetInstanceIsPlayedAfterReload() {
        var replacement = new Animation();
        PalAssetManager.INSTANCE.put(file, "idle", replacement);
        request(player, Layer.UPPER, file, "idle", 4);
        assertEquals(1, upper.requests.size());
        assertSame(replacement, upper.requests.get(0).next());
    }

    @Test void missingLayerAndNonControllerAreSafe() {
        request(player, Layer.LOWER, file, "missing", 8);
        player.layers.put(Layer.LOWER.id, new Object());
        request(player, Layer.LOWER, file, "idle", 8);
        request(player, Layer.LOWER, file, null, 8);
        assertTrue(upper.requests.isEmpty());
    }

    @Test void stoppingOneLayerOrPlayerDoesNotSuppressAnother() {
        var lower = attach(player, Layer.LOWER, old);
        var other = new AbstractClientPlayer();
        var otherUpper = attach(other, Layer.UPPER, old);
        request(player, Layer.UPPER, file, null, 4);
        request(player, Layer.LOWER, file, null, 8);
        request(other, Layer.UPPER, file, null, 4);
        assertEquals(1, upper.requests.size());
        assertEquals(1, lower.requests.size());
        assertEquals(8, lower.requests.get(0).fadeTicks());
        assertEquals(1, otherUpper.requests.size());
    }
}
