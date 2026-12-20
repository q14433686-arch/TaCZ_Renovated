package me.xjqsh.lrtactical.event;

import com.tacz.guns.GunMod;
import me.xjqsh.lrtactical.api.item.ICustomItem;
import me.xjqsh.lrtactical.enchantment.Backstab;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

/**
 * NeoForge event adaptations of the sister's combat hooks. Event ordering and
 * absorption timing are not identical to the Fabric mixins; see the LR follow-up record.
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public final class LrCombatEvents {
    private LrCombatEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCriticalHit(CriticalHitEvent event) {
        Backstab.onCriticalHit(event);
    }

    @SubscribeEvent
    public static void onLivingDamage(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        event.setNewDamage(me.xjqsh.lrtactical.effect.BurnedEffect.modifyFireDamage(
                event.getEntity(), event.getSource(), event.getNewDamage()));
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        var left = event.getLeft();
        var right = event.getRight();
        if (left.getItem() instanceof ICustomItem first && right.getItem() instanceof ICustomItem
                && !first.isSame(left, right)) {
            event.setCanceled(true);
        }
    }
}
