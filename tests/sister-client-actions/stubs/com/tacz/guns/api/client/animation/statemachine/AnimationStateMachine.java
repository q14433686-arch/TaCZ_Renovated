package com.tacz.guns.api.client.animation.statemachine;
public class AnimationStateMachine<T> {
    public int triggers;
    public void trigger(String input) { triggers++; }
}
