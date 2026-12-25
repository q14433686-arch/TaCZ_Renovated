package me.xjqsh.lrtactical.init;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 上游 {@code ModSounds} 的移植：两个固定音效事件（其余音效都由 display 的 {@code sounds} 段按 id 引用）。
 *
 * <p>NeoForge 侧采用 {@link DeferredRegister}，由 {@link EquipmentMod#register} 挂 mod 总线。
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, EquipmentMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> GRENADE_BOUNCE = register("grenade_bounce", "entity.grenade.bounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEAFENED_RING = register("player_ring", "player.ring");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name, String event) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, event)));
    }
}