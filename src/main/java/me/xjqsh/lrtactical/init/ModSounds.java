package me.xjqsh.lrtactical.init;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 上游 {@code ModSounds} 的 NeoForge 移植：两个固定音效事件（其余音效都由 display 的 {@code sounds} 段按 id 引用）。
 *
 * <p>注册名与事件 id 与上游一致：{@code grenade_bounce} → {@code lrtactical:entity.grenade.bounce}，
 * {@code player_ring} → {@code lrtactical:player.ring}。
 *
 * <p>1.21.11 实机启动发现：mod 构造期原版注册表已冻结，Fabric 式静态
 * {@code Registry.register} 会抛 {@code Registry is already frozen}；故改为与
 * {@link ModEffects}/{@link ModItems} 相同的 DeferredRegister，由
 * {@code EquipmentMod#register} 挂到 mod 总线。
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, EquipmentMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> GRENADE_BOUNCE =
            SOUND_EVENTS.register("grenade_bounce", () -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "entity.grenade.bounce")));
    public static final DeferredHolder<SoundEvent, SoundEvent> DEAFENED_RING =
            SOUND_EVENTS.register("player_ring", () -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "player.ring")));

    private ModSounds() {
    }
}