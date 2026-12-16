package com.tacz.guns.client.particle;
/** Counts clear calls; no particle dispatch is exercised here. */
public class AnimationParticleDispatcher {
    public static int clears;
    public static void clear() { clears++; }
}
