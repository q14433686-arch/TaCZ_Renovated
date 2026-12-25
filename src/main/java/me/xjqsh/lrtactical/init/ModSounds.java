package me.xjqsh.lrtactical.init;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Fixed LR sound events; sound files remain governed by the LR asset notice. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, EquipmentMod.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> GRENADE_BOUNCE =
            SOUNDS.register("grenade_bounce", () -> sound("entity.grenade.bounce"));
    public static final DeferredHolder<SoundEvent, SoundEvent> DEAFENED_RING =
            SOUNDS.register("player_ring", () -> sound("player.ring"));

    private ModSounds() {
    }

    private static SoundEvent sound(String path) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, path));
    }
}
