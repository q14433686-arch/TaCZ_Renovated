package com.tacz.guns.api.client.animation.statemachine;
public class AnimationStateMachine<T> {
    public int triggers; public String lastInput;
    public void trigger(String input) { triggers++; lastInput=input; }
}
