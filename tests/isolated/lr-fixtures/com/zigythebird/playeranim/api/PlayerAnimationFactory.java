package com.zigythebird.playeranim.api;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import java.util.HashMap;
import java.util.Map;

/** PAL-like registration: a null factory result is omitted. */
@FunctionalInterface
public interface PlayerAnimationFactory {
    FactoryHolder ANIMATION_DATA_FACTORY = new FactoryHolder();
    Object invoke(Avatar avatar);

    final class FactoryHolder {
        public final Map<Identifier, PlayerAnimationFactory> factories = new HashMap<>();
        public void registerFactory(Identifier id, int priority, PlayerAnimationFactory factory) {
            factories.put(id, factory);
        }
        public Object create(Identifier id, Avatar avatar) { return factories.get(id).invoke(avatar); }
        public void clear() { factories.clear(); }
    }
}
