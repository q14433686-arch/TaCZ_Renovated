package me.xjqsh.lrtactical.api.animation;

/** Consumable state plus the shared LR Lua context (input, movement and item queries). */
@SuppressWarnings("unused")
public class ConsumableAnimationStateContext extends BaseAnimationStateContext {
    private boolean using = false;
    private int usingTick = 0;

    public boolean isUsing() {
        return using;
    }

    public void setUsing(boolean using) {
        this.using = using;
    }

    public int getUsingTick() {
        return usingTick;
    }

    public void setUsingTick(int usingTick) {
        this.usingTick = usingTick;
    }
}
