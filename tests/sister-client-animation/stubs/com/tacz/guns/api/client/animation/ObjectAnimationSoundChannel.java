package com.tacz.guns.api.client.animation;
public class ObjectAnimationSoundChannel {
    public final Object content;
    public static int calls;
    public ObjectAnimationSoundChannel(Object content) { this.content = content; }
    public double getEndTimeS() { return 1; }
    public void playSound(double from, double to, Object player, int distance, float volume, float pitch) { calls++; }
}
