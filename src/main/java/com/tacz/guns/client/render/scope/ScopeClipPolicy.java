package com.tacz.guns.client.render.scope;

/** CPU-side selection of the two ocular-mask consumers; does not render anything. */
public final class ScopeClipPolicy {
    public static final int RETICLE = 1;
    public static final int VIEWMODEL = 2;

    private ScopeClipPolicy() {}

    /**
     * An unsafe shader bridge disables both consumers. A low-power sight with the
     * body fix uses only the reticle mask, unless its separate opt-out is set.
     * All other eligible channels use both consumers.
     */
    public static int select(boolean eligible, boolean sightChannel, boolean sightReticleClip,
                             boolean shaderMaskUnsafe) {
        if (!eligible || shaderMaskUnsafe) {
            return 0;
        }
        if (sightChannel) {
            return sightReticleClip ? RETICLE : 0;
        }
        return RETICLE | VIEWMODEL;
    }
}
