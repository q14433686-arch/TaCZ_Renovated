package me.xjqsh.lrtactical.event;

import com.tacz.guns.GunMod;
import me.xjqsh.lrtactical.effect.EffectCureProtection;
import me.xjqsh.lrtactical.init.ModEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Only consumable cure calls protect flammable; explicit removal and expiry remain available. */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public final class LrEffectCureEvents {
    private LrEffectCureEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRemove(MobEffectEvent.Remove event) {
        if (EffectCureProtection.isActive(event.getEntity())
                && event.getEffect().value() == ModEffects.FLAMMABLE.value()) {
            event.setCanceled(true);
        }
    }
}
