package me.xjqsh.lrtactical.item;

import me.xjqsh.lrtactical.network.ServerMessageShieldFeedback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Extracted production onBlocked body with synthetic stacks, world, packets and durability. */
class LrShieldEffectsContractTest {
    private final ServerPlayer player = new ServerPlayer();
    private final ServerLevel level = new ServerLevel();
    private final ItemStack shield = new ItemStack(new FlashShieldItem(), "original");
    private final LivingEntity attacker = new LivingEntity();
    private final DamageSource source = new DamageSource(false);

    @BeforeEach void reset() {
        player.level = level;
        player.hand = shield;
        attacker.disablesBlocking = true;
        source.direct = attacker;
        LrShieldEffectsExtract.reset();
        EventHooks.reset();
        PacketDistributor.sent.clear();
    }

    @Test void normalFullBlockAppliesDurabilitySoundFeedbackAndDisable() {
        LrShieldEffectsExtract.onBlocked(player, shield, source, 5F, 5F, 3);
        assertEquals(3, shield.appliedDurability);
        assertEquals(1, level.sounds);
        assertEquals(1, PacketDistributor.sent.size());
        assertEquals(ServerMessageShieldFeedback.Kind.BLOCKED,
                ((ServerMessageShieldFeedback) PacketDistributor.sent.getFirst()).kind());
        assertEquals(1, LrShieldEffectsExtract.disables);
        assertSame(shield, LrShieldEffectsExtract.disabledStack);
    }

    @Test void replacementHandIsNeitherDamagedNorDisabled() {
        var replacement = new ItemStack(new FlashShieldItem(), "replacement");
        player.hand = replacement;
        LrShieldEffectsExtract.onBlocked(player, shield, source, 5F, 5F, 3);
        assertEquals(3, shield.appliedDurability);
        assertEquals(0, replacement.appliedDurability);
        assertEquals(0, LrShieldEffectsExtract.disables);
        assertSame(replacement, player.hand);
    }

    @Test void breakingShieldNotifiesEquipmentAndPlayerDestruction() {
        shield.breakAt = 2;
        LrShieldEffectsExtract.onBlocked(player, shield, source, 5F, 5F, 3);
        assertTrue(shield.broken);
        assertEquals(1, player.equipmentBreaks);
        assertEquals(1, EventHooks.destroyed);
        assertEquals("original", EventHooks.lastStack.id);
        assertEquals(0, EventHooks.lastStack.appliedDurability, "destroy event receives the pre-damage copy");
        assertEquals(InteractionHand.MAIN_HAND, EventHooks.lastHand);
        assertEquals(0, LrShieldEffectsExtract.disables);
    }

    @Test void partialBlockDoesNotPlayFullBlockSound() {
        LrShieldEffectsExtract.onBlocked(player, shield, source, 2F, 5F, 0);
        assertEquals(0, shield.appliedDurability);
        assertEquals(0, level.sounds);
        assertEquals(1, PacketDistributor.sent.size());
        assertEquals(1, LrShieldEffectsExtract.disables);
    }

    @Test void zeroBlockCanStillUseAnExplicitDurabilityValueWithoutFeedback() {
        LrShieldEffectsExtract.onBlocked(player, shield, source, 0F, 5F, 4);
        assertEquals(4, shield.appliedDurability);
        assertEquals(0, level.sounds);
        assertTrue(PacketDistributor.sent.isEmpty());
        assertEquals(0, LrShieldEffectsExtract.disables);
    }

    @Test void projectileDoesNotDisableAndSubOneBlockDoesNotSendFeedback() {
        source.projectile = true;
        LrShieldEffectsExtract.onBlocked(player, shield, source, 0.75F, 5F, -1);
        assertEquals(0, shield.appliedDurability);
        assertTrue(PacketDistributor.sent.isEmpty());
        assertEquals(0, LrShieldEffectsExtract.disables);
    }

    @Test void nonShieldStackHasNoSideEffects() {
        var other = new ItemStack(new Object(), "other");
        LrShieldEffectsExtract.onBlocked(player, other, source, 5F, 5F, 5);
        assertEquals(0, other.appliedDurability);
        assertEquals(0, level.sounds);
        assertTrue(PacketDistributor.sent.isEmpty());
        assertEquals(0, LrShieldEffectsExtract.disables);
    }
}
