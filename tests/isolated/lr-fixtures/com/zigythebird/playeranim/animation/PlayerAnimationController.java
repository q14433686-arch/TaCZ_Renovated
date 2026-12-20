package com.zigythebird.playeranim.animation;

import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.world.entity.Avatar;

public class PlayerAnimationController {
    @FunctionalInterface public interface Callback { PlayState apply(Object controller, Object data, Object setter); }
    public static int constructions;
    public final Avatar avatar;
    public FirstPersonMode firstPerson;
    public Object modifier;
    public PlayerAnimationController(Avatar avatar, Callback callback) { this.avatar = avatar; constructions++; }
    public void setFirstPersonMode(FirstPersonMode value) { firstPerson = value; }
    public void addModifierLast(Object value) { modifier = value; }
}
