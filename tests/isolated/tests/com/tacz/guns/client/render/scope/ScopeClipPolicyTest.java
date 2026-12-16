package com.tacz.guns.client.render.scope;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** CPU policy only; these do not exercise the ocular geometry, render phases or GPU. */
class ScopeClipPolicyTest {
    @Test
    void ineligibleAndUnsafeInputsAlwaysDisableBothConsumers() {
        for (boolean sight : new boolean[]{false, true}) {
            for (boolean reticle : new boolean[]{false, true}) {
                assertEquals(0, ScopeClipPolicy.select(false, sight, reticle, false));
                assertEquals(0, ScopeClipPolicy.select(true, sight, reticle, true));
            }
        }
    }

    @Test
    void sightChannelCanKeepOnlyTheReticleMask() {
        assertEquals(ScopeClipPolicy.RETICLE, ScopeClipPolicy.select(true, true, true, false));
    }

    @Test
    void sightReticleOptOutDisablesTheWholeSightMask() {
        assertEquals(0, ScopeClipPolicy.select(true, true, false, false));
    }

    @Test
    void ordinaryAndMagnifiedChannelsIgnoreTheSightReticleSwitch() {
        int both = ScopeClipPolicy.RETICLE | ScopeClipPolicy.VIEWMODEL;
        assertEquals(both, ScopeClipPolicy.select(true, false, false, false));
        assertEquals(both, ScopeClipPolicy.select(true, false, true, false));
    }
}
