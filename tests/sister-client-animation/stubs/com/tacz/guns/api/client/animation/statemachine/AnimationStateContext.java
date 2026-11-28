package com.tacz.guns.api.client.animation.statemachine;
public class AnimationStateContext {
    private AnimationStateMachine<?> machine;
    public AnimationStateMachine<?> getStateMachine() { return machine; }
    public void setStateMachine(AnimationStateMachine<?> machine) { this.machine = machine; }
}
