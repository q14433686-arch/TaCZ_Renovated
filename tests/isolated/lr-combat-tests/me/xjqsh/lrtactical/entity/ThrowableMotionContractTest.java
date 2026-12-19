package me.xjqsh.lrtactical.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Actual movement/lifetime method bodies; collision/world/entity behavior is synthetic. */
class ThrowableMotionContractTest {
    private static ThrowableMotionExtract.BlockHitResult block(double x) {
        return new ThrowableMotionExtract.BlockHitResult(new ThrowableMotionExtract.Vec3(x,0,0));
    }
    @Test void collisionRemovalStopsMoreTracesAndSameTickFuse() {
        var grenade = new ThrowableMotionExtract();
        grenade.life=1; grenade.dieOnImpact=true;
        grenade.hits.add(block(0.5)); grenade.hits.add(block(0.6));
        grenade.tick();
        assertEquals(1,grenade.traces);
        assertEquals(1,grenade.impactCalls);
        assertEquals(1,grenade.deaths);
        assertEquals(1,grenade.sounds);
        assertEquals(0,grenade.insideCalls);
        assertEquals(0,grenade.setPositions);
    }
    @Test void externalRemovalDuringImpactAlsoStopsMotion() {
        var grenade = new ThrowableMotionExtract();
        grenade.life=1; grenade.removeOnImpact=true;
        grenade.hits.add(block(0.5)); grenade.hits.add(block(0.6));
        grenade.tick();
        assertEquals(1,grenade.traces); assertEquals(1,grenade.impactCalls);
        assertEquals(0,grenade.deaths); assertEquals(0,grenade.insideCalls);
    }
    @Test void survivingBouncesRemainCappedAtThree() {
        var grenade = new ThrowableMotionExtract();
        grenade.hits.add(block(0.5)); grenade.hits.add(block(0.6)); grenade.hits.add(block(0.7));
        grenade.tick();
        assertEquals(3,grenade.traces); assertEquals(3,grenade.impactCalls);
        assertEquals(0,grenade.deaths); assertEquals(1,grenade.insideCalls);
        assertEquals(1,grenade.setPositions);
    }
    @Test void normalFuseExpiresOnceButNegativeRemoteFuseDoesNot() {
        var timed = new ThrowableMotionExtract(); timed.life=0; timed.tick();
        assertEquals(1,timed.deaths); assertEquals(1,timed.sounds);
        var remote = new ThrowableMotionExtract(); remote.life=-1; remote.tick(); remote.tick();
        assertEquals(0,remote.deaths); assertEquals(2,remote.insideCalls);
    }
    @Test void clientDoesNotExpireServerFuseAndStopsAfterImpactRemoval() {
        var client = new ThrowableMotionExtract(); client.world.client=true; client.life=0; client.tick();
        assertEquals(0,client.deaths); assertEquals(1,client.tails); assertEquals(0,client.sounds);
        var collision = new ThrowableMotionExtract(); collision.world.client=true; collision.dieOnImpact=true;
        collision.hits.add(block(0.5)); collision.hits.add(block(0.6)); collision.tick();
        assertEquals(1,collision.deaths); assertEquals(1,collision.traces);
        assertEquals(0,collision.tails); assertEquals(0,collision.sounds);
    }
    @Test void baseDeathIsIdempotentAfterDiscard() {
        var grenade = new ThrowableMotionExtract();
        grenade.onDeath(null); grenade.onDeath(null);
        assertEquals(1,grenade.deaths); assertEquals(1,grenade.sounds);
    }
    @Test void terminalEffectsCannotReenterOrStartAfterRemoval() {
        var grenade = new ThrowableMotionExtract();
        assertTrue(grenade.beginTerminalEffect());
        assertFalse(grenade.beginTerminalEffect()); // e.g. a callback during the explosion
        assertFalse(grenade.isRemoved()); // subclass may finish before calling super.onDeath
        grenade.onDeath(null);
        assertFalse(grenade.beginTerminalEffect());
        var removed = new ThrowableMotionExtract(); removed.removed=true;
        assertFalse(removed.beginTerminalEffect());
    }
    @Test void removalBySuperTickPreventsCollisionAndLifetimeWork() {
        var grenade = new ThrowableMotionExtract(); grenade.removedDuringSuperTick=true; grenade.life=0;
        grenade.hits.add(block(0.5)); grenade.tick();
        assertEquals(0,grenade.traces); assertEquals(0,grenade.deaths); assertEquals(0,grenade.insideCalls);
    }
}
