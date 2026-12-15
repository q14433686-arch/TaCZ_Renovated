package com.tacz.guns.client.resource;
import com.tacz.guns.api.client.animation.statemachine.AnimationStateMachine;
public class GunDisplayInstance {
    public AnimationStateMachine<?> machine = new AnimationStateMachine<>();
    public AnimationStateMachine<?> getAnimationStateMachine() { return machine; }
}
