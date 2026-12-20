package com.tacz.guns.client.resource.pojo.display;

import net.minecraft.resources.Identifier;

public final class SoundData {
    private final Identifier sound;
    private SoundData(Identifier sound) { this.sound = sound; }
    public static SoundData of(Identifier sound) { return new SoundData(sound); }
    public Identifier getSound() { return sound; }
    public float resolveVolume(Object random, float base) { return base; }
    public float resolvePitch(Object random, float base) { return base; }
}
