package me.xjqsh.lrtactical.mixin.common;

import me.xjqsh.lrtactical.item.FlashShieldItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Stack;

/**
 * 26.3's vanilla block path requires an actively used BLOCKS_ATTACKS item. The LR shield is
 * passive, so intercept that path only when it applies. Post NeoForge's shield event and
 * update its current DamageContainer before the armor/absorption pipeline. The passive
 * proposal is not presented as an active vanilla shield; listeners may reject or alter it.
 * The interaction with another actively used shield still needs integration testing.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityFlashShieldMixin {
    // Added by NeoForge, not a vanilla mapped field. A stack supports nested damage calls.
    @Shadow(remap = false)
    protected Stack<DamageContainer> damageContainers;

    // 26.2: LivingEntity#blockUsingItem 只有 4 参（无 26.3 新增的 fullyBlocked 布尔，参见 26.2 client.jar 字节码）。
    @Shadow
    protected abstract void blockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source,
                                           float damage);

    @Inject(method = "applyItemBlocking", at = @At("HEAD"), cancellable = true)
    private void lrtactical$flashShieldBlock(ServerLevel level, DamageSource source, float damage,
                                             CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack shield = self.getMainHandItem();
        Float proposed = FlashShieldItem.tryBlock(self, shield, source, damage);
        if (proposed == null) {
            return;
        }
        DamageContainer container = damageContainers.empty()
                ? new DamageContainer(source, damage) : damageContainers.peek();
        // The passive LR item did not pass vanilla's active BLOCKS_ATTACKS check.
        // Set a custom proposal before posting, without claiming vanilla raised it.
        var event = new LivingShieldBlockEvent(self, container, proposed, false);
        event.setBlocked(true);
        NeoForge.EVENT_BUS.post(event);
        if (!event.getBlocked()) {
            cir.setReturnValue(0F);
            return;
        }
        float blocked = event.getBlockedDamage();
        if (!Float.isFinite(blocked)) {
            cir.setReturnValue(0F);
            return;
        }
        // The container may have been increased by a listener after the method
        // received its damage argument. Vanilla subtracts our return value from
        // that argument, so its upper bound is needed in addition to NeoForge's
        // container bound; otherwise the later setNewDamage can reject a negative.
        if (blocked > damage) {
            event.setBlockedDamage(damage);
            blocked = event.getBlockedDamage();
        }
        if (event.shieldDamage() < 0) {
            event.setShieldDamage((int) blocked);
        }
        container.setBlockedDamage(event);
        // Event listeners can replace the held item. Charge the stack that made
        // the proposal, not whichever shield happens to be in the slot afterwards.
        FlashShieldItem.onBlocked(self, shield, source, blocked, damage, event.shieldDamage());
        if (blocked > 0F && !source.is(DamageTypeTags.IS_PROJECTILE)
                && source.getDirectEntity() instanceof LivingEntity attacker) {
            blockUsingItem(level, attacker, source, damage);
        }
        cir.setReturnValue(blocked);
    }
}
