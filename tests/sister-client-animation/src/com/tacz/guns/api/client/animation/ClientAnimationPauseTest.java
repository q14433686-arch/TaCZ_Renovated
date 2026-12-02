package com.tacz.guns.api.client.animation;

import com.tacz.guns.api.client.animation.interpolator.Interpolator;
import com.tacz.guns.api.client.animation.statemachine.AnimationState;
import com.tacz.guns.api.client.animation.statemachine.AnimationStateContext;
import com.tacz.guns.api.client.animation.statemachine.AnimationStateMachine;
import com.tacz.guns.util.time.ClientGunTime;

import java.util.ArrayDeque;
import java.util.List;

/** Production runner/controller/state machine against a deterministic clock and small game stubs. */
public final class ClientAnimationPauseTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static final class Linear implements Interpolator {
        @Override public void compile(AnimationChannelContent content) { }
        @Override public float[] interpolate(int from, int to, float alpha) { return new float[]{from + alpha, 0, 0}; }
        @Override public Interpolator clone() { return new Linear(); }
    }
    private static final class Pose implements AnimationListener {
        int writes;
        float last;
        @Override public void update(float[] values, boolean blend) { writes++; last = values[0]; }
        @Override public float[] initialValue() { return new float[]{0, 0, 0}; }
        @Override public ObjectAnimationChannel.ChannelType getType() { return ObjectAnimationChannel.ChannelType.TRANSLATION; }
    }
    private static ObjectAnimation animation(String name, Pose pose) {
        ObjectAnimation animation = new ObjectAnimation(name);
        ObjectAnimationChannel channel = new ObjectAnimationChannel(ObjectAnimationChannel.ChannelType.TRANSLATION);
        channel.node = "root";
        channel.content.keyframeTimeS = new float[]{0f, 1f};
        channel.content.values = new float[][]{{0, 0, 0}, {1, 0, 0}};
        channel.interpolator = new Linear();
        if (pose != null) channel.addListener(pose);
        animation.addChannel(channel);
        animation.setSoundChannel(new ObjectAnimationSoundChannel(new Object()));
        return animation;
    }
    private static void reset() {
        ClientGunTime.now = 1_000_000;
        ClientGunTime.paused = false;
        ClientGunTime.generation = 0;
        ObjectAnimationSoundChannel.calls = 0;
    }
    private static void runner() {
        reset();
        Pose pose = new Pose();
        ObjectAnimationRunner runner = new ObjectAnimationRunner(animation("runner", pose));
        runner.run();
        ClientGunTime.advance(100);
        runner.update(false);
        check(runner.getProgressNs() == 100_000_000 && pose.writes == 1 && ObjectAnimationSoundChannel.calls == 1,
                "active runner advances and writes pose");
        float prior = pose.last;
        ClientGunTime.advance(40); // pause is entered between two rendered frames
        ClientGunTime.setPaused(true);
        runner.update(false);
        runner.update(false);
        check(runner.getProgressNs() == 100_000_000 && pose.writes == 3 && pose.last == prior,
                "pause renders the same frozen pose, even on its first frame");
        check(ObjectAnimationSoundChannel.calls == 1, "pause plays no animation sounds");
        ClientGunTime.setPaused(false);
        ClientGunTime.advance(20);
        runner.update(false);
        check(runner.getProgressNs() == 120_000_000, "runner resumes without paused-time jump");
        ClientGunTime.advance(500);
        ClientGunTime.invalidateEpoch();
        runner.update(false);
        check(runner.getProgressNs() == 120_000_000, "new player/session reanchors old runner");
        ClientGunTime.advance(10);
        runner.update(false);
        check(runner.getProgressNs() == 130_000_000, "runner continues after epoch reanchor");
    }
    private static void queueAndTransition() {
        reset();
        Pose pose = new Pose();
        AnimationController controller = new AnimationController(List.of(animation("a", null), animation("b", null)),
                (node, type) -> pose);
        ArrayDeque<AnimationPlan> queue = new ArrayDeque<>();
        queue.add(new AnimationPlan("a", ObjectAnimation.PlayType.PLAY_ONCE_STOP, 0));
        queue.add(new AnimationPlan("b", ObjectAnimation.PlayType.PLAY_ONCE_STOP, 0));
        controller.queueAnimation(0, queue);
        ObjectAnimationRunner first = controller.getAnimation(0);
        first.stop();
        ClientGunTime.setPaused(true);
        controller.update();
        check(controller.getAnimation(0) == first && !queue.isEmpty(), "paused controller cannot advance animation queue");
        ClientGunTime.setPaused(false);
        controller.update();
        check(controller.getAnimation(0) != first && queue.isEmpty(), "queue resumes after unpause");

        controller.runAnimation(0, "a", ObjectAnimation.PlayType.LOOP, 0);
        ObjectAnimationRunner from = controller.getAnimation(0);
        ClientGunTime.advance(100); controller.update();
        controller.runAnimation(0, "b", ObjectAnimation.PlayType.LOOP, 0.5f);
        ClientGunTime.advance(100); controller.update();
        long transition = from.getTransitionProgressNs();
        ClientGunTime.setPaused(true);
        int sounds = ObjectAnimationSoundChannel.calls;
        controller.update(); controller.update();
        check(controller.getAnimation(0) == from && from.getTransitionProgressNs() == transition
                        && ObjectAnimationSoundChannel.calls == sounds,
                "paused transition stays in place without sound");
        ClientGunTime.setPaused(false);
        ClientGunTime.advance(500); controller.update();
        check(controller.getAnimation(0) != from, "transition completes after active time elapses");
    }
    private static void soundOnlyTransition() {
        reset();
        Pose pose = new Pose();
        AnimationController controller = new AnimationController(List.of(animation("a", null), animation("b", null)),
                (node, type) -> pose);
        controller.runAnimation(0, "a", ObjectAnimation.PlayType.LOOP, 0);
        ObjectAnimationRunner old = controller.getAnimation(0);
        controller.runAnimation(0, "b", ObjectAnimation.PlayType.LOOP, 0.5f);
        ClientGunTime.advance(100);
        controller.updateSoundOnly();
        check(old.isTransitioning() && old.getTransitionProgressNs() == 100_000_000,
                "sound-only update advances transition without a visual render");
        int sounds = ObjectAnimationSoundChannel.calls;
        ClientGunTime.setPaused(true);
        ClientGunTime.advance(20_000);
        controller.updateSoundOnly();
        check(controller.getAnimation(0) == old && old.getTransitionProgressNs() == 100_000_000
                        && ObjectAnimationSoundChannel.calls == sounds,
                "sound-only transition and audio freeze during pause");
        ClientGunTime.setPaused(false);
        ClientGunTime.advance(400);
        controller.updateSoundOnly();
        check(!old.isTransitioning() && controller.getAnimation(0) != old,
                "sound-only updates eventually promote the target runner");
    }
    private static void stateMachine() {
        reset();
        Pose pose = new Pose();
        AnimationController controller = new AnimationController(List.of(animation("a", null)), (node, type) -> pose);
        controller.runAnimation(0, "a", ObjectAnimation.PlayType.LOOP, 0);
        AnimationStateMachine<AnimationStateContext> machine = new AnimationStateMachine<>(controller);
        int[] updates = {0};
        AnimationState<AnimationStateContext> state = new AnimationState<>() {
            @Override public void update(AnimationStateContext ctx) { updates[0]++; }
            @Override public void entryAction(AnimationStateContext ctx) { }
            @Override public void exitAction(AnimationStateContext ctx) { }
            @Override public AnimationState<AnimationStateContext> transition(AnimationStateContext ctx, String condition) { return null; }
        };
        machine.setContext(new AnimationStateContext());
        machine.setStatesSupplier(() -> List.of(state));
        machine.initialize();
        machine.setExitingTime(500);
        long exit = machine.getExitingTime();
        ClientGunTime.setPaused(true);
        ClientGunTime.advance(5000);
        machine.update(); machine.visualUpdate();
        check(updates[0] == 0 && pose.writes == 1 && machine.getExitingTime() == exit,
                "paused state updates stop while first-person pose is still written");
        ClientGunTime.setPaused(false);
        ClientGunTime.advance(10);
        machine.update(); machine.visualUpdate();
        check(updates[0] == 2, "state updates resume");
    }
    private static void edgeCases() {
        reset();
        Pose pose = new Pose();
        ObjectAnimationRunner from = new ObjectAnimationRunner(animation("from", pose));
        ObjectAnimationRunner to = new ObjectAnimationRunner(animation("to", null));
        ObjectAnimationRunner next = new ObjectAnimationRunner(animation("next", null));
        from.run(); to.run(); next.run();
        ClientGunTime.advance(500); // last render predates the transition
        from.transition(to, 0);
        from.transition(next, 250_000_000); // interrupt before a zero-duration transition updates
        from.update(false);
        check(Float.isFinite(pose.last) && from.getTransitionProgressNs() == 0,
                "interrupting a zero-duration transition is finite and reanchors its start");
        ClientGunTime.advance(50); from.update(false);
        check(from.getTransitionProgressNs() == 50_000_000 && Float.isFinite(pose.last),
                "transition advances only after its own start");

        ObjectAnimation tiny = new ObjectAnimation("tiny");
        ObjectAnimationChannel channel = new ObjectAnimationChannel(ObjectAnimationChannel.ChannelType.TRANSLATION);
        channel.node = "root";
        channel.content.keyframeTimeS = new float[]{0, 1e-12f};
        channel.interpolator = new Linear();
        channel.addListener(pose);
        tiny.addChannel(channel);
        tiny.playType = ObjectAnimation.PlayType.LOOP;
        ObjectAnimationRunner runner = new ObjectAnimationRunner(tiny);
        runner.run(); ClientGunTime.advance(1); runner.update(false);
        check(runner.getProgressNs() == 0 && Float.isFinite(pose.last), "sub-nanosecond loop does not divide by zero");
    }
    public static void main(String[] args) {
        runner(); queueAndTransition(); soundOnlyTransition(); stateMachine(); edgeCases();
        System.out.println("Production animation pause, transition, queue and epoch tests passed against stubs");
    }
}
