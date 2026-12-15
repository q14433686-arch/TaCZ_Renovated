package com.tacz.guns.api.item.ammo;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Production provider selection against minimal game/inventory doubles. */
public final class AmmoProviderTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Source implements AmmoSource {
        int amount;
        int refundLimit;
        int hasCalls;
        int consumeCalls;
        int returnCalls;
        int reportedRefund, reportedConsumption;
        boolean misreport, misreportConsumption;

        Source(int amount) { this.amount = amount; }
        @Override public boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
            hasCalls++;
            return amount > 0;
        }
        @Override public int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requested) {
            consumeCalls++;
            if (misreportConsumption) return reportedConsumption;
            int count = Math.min(amount, requested);
            amount -= count;
            return count;
        }
        @Override public int returnAmmo(LivingEntity shooter, ItemStack gunItem, int offered) {
            returnCalls++;
            if (misreport) return reportedRefund;
            int accepted = Math.min(refundLimit, offered);
            amount += accepted;
            return accepted;
        }
    }

    public static void main(String[] args) {
        Player player = new Player();
        ItemStack gun = new ItemStack(new Object());
        List<String> calls = new ArrayList<>();
        Source selected = new Source(5);
        Source shadowed = new Source(100);
        AtomicInteger inactiveHas = new AtomicInteger();
        boolean[] active = {false};

        AmmoSourceRegistry.register((shooter, stack) -> { calls.add("skip"); return null; });
        AmmoSourceRegistry.register((shooter, stack) -> {
            calls.add("first");
            return active[0] && shooter == player && stack == gun ? selected : null;
        });
        AmmoSourceRegistry.register((shooter, stack) -> {
            calls.add("later");
            if (!active[0]) inactiveHas.incrementAndGet();
            return active[0] && shooter == player && stack == gun ? shadowed : null;
        });

        check(AmmoSourceRegistry.findCustomAmmoSource(player, gun).isEmpty()
                        && calls.equals(List.of("skip", "first", "later")),
                "all null providers are called in registration order");
        check(!AmmoSourceRegistry.hasAmmo(player, gun)
                        && AmmoSourceRegistry.consumeAmmo(player, gun, 5) == 0
                        && AmmoSourceRegistry.returnToCustomSource(player, gun, 3).isEmpty(),
                "no owner falls back to inventory, and refund remains unclaimed");
        check(inactiveHas.get() >= 4, "unclaimed source queries did not become global singletons");
        calls.clear(); active[0] = true;
        check(AmmoSourceRegistry.findCustomAmmoSource(player, gun).orElseThrow() == selected
                        && calls.equals(List.of("skip", "first")),
                "first non-null provider wins without querying later callbacks");
        check(AmmoSourceRegistry.hasAmmo(player, gun) && selected.hasCalls == 1 && shadowed.hasCalls == 0,
                "availability uses selected source");
        check(AmmoSourceRegistry.consumeAmmo(player, gun, 3) == 3 && selected.amount == 2
                        && selected.consumeCalls == 1 && shadowed.amount == 100,
                "consumption goes to selected source only");
        selected.amount = 0;
        check(!AmmoSourceRegistry.hasAmmo(player, gun) && AmmoSourceRegistry.consumeAmmo(player, gun, 5) == 0
                        && shadowed.amount == 100,
                "an empty owning source never falls through to another source or inventory");
        int consumeBefore = selected.consumeCalls;
        check(AmmoSourceRegistry.consumeAmmo(player, gun, 0) == 0
                        && AmmoSourceRegistry.consumeAmmo(player, gun, -1) == 0
                        && selected.consumeCalls == consumeBefore,
                "non-positive extraction does not invoke the source");
        selected.misreportConsumption = true; selected.reportedConsumption = 100;
        check(AmmoSourceRegistry.consumeAmmo(player, gun, 4) == 4, "over-reported consumption is clamped");
        selected.reportedConsumption = -8;
        check(AmmoSourceRegistry.consumeAmmo(player, gun, 4) == 0, "negative consumption is clamped");
        selected.misreportConsumption = false;
        int callsBefore = selected.returnCalls;
        check(AmmoSourceRegistry.returnToCustomSource(player, gun, 0).orElseThrow() == 0
                        && AmmoSourceRegistry.returnToCustomSource(player, gun, -1).orElseThrow() == 0
                        && selected.returnCalls == callsBefore,
                "non-positive refund is not passed to addon");
        selected.refundLimit = 2;
        check(AmmoSourceRegistry.returnToCustomSource(player, gun, 5).orElseThrow() == 2
                        && selected.amount == 2 && shadowed.returnCalls == 0,
                "partial refund remains with owning source");
        selected.misreport = true; selected.reportedRefund = 50;
        check(AmmoSourceRegistry.returnToCustomSource(player, gun, 3).orElseThrow() == 3,
                "over-reported refund is clamped");
        selected.reportedRefund = -50;
        check(AmmoSourceRegistry.returnToCustomSource(player, gun, 3).orElseThrow() == 0,
                "negative refund is clamped");

        // Refit can make an accepting provider stop matching, or make a previously
        // non-matching provider start matching. The original destination must win.
        selected.misreport = false; selected.refundLimit = 10;
        try {
            AmmoSourceRegistry.withRefundSourceSnapshot(player, gun, () -> {
                active[0] = false;
                check(AmmoSourceRegistry.findCustomAmmoSource(player, gun).isEmpty(),
                        "ordinary selection remains live inside a refund scope");
                check(AmmoSourceRegistry.returnToCustomSource(player, gun, 2).orElseThrow() == 2,
                        "refund still goes to the source selected before refit");
                AmmoSourceRegistry.withRefundSourceSnapshot(player, gun, () -> {
                    check(AmmoSourceRegistry.returnToCustomSource(player, gun, 2).isEmpty(),
                            "a nested snapshot shadows its outer scope");
                });
                check(AmmoSourceRegistry.findCustomAmmoSourceForRefund(player, gun).orElseThrow() == selected,
                        "nested scope restores its outer selection");
                throw new IllegalStateException("fixture");
            });
            throw new AssertionError("fixture exception should propagate");
        } catch (IllegalStateException expected) {
            check(expected.getMessage().equals("fixture"), "original exception propagated");
        }
        check(AmmoSourceRegistry.findCustomAmmoSourceForRefund(player, gun).isEmpty(),
                "an exception cannot leak a refund scope into a later action");
        AmmoSourceRegistry.withRefundSourceSnapshot(player, gun, () -> {
            active[0] = true;
            check(AmmoSourceRegistry.findCustomAmmoSource(player, gun).orElseThrow() == selected,
                    "new provider becomes visible after refit");
            check(AmmoSourceRegistry.returnToCustomSource(player, gun, 2).isEmpty(),
                    "ordinary inventory ammunition is not redirected into a newly attached provider");
            check(AmmoSourceRegistry.findCustomAmmoSourceForRefund(new Player(), gun).isEmpty(),
                    "refund snapshots are scoped to entity and stack identity");
        });
        check(AmmoSourceRegistry.findCustomAmmoSourceForRefund(player, gun).orElseThrow() == selected,
                "live selection is restored after ordinary completion");

        AmmoSource legacy = new AmmoSource() {
            @Override public boolean hasAmmo(LivingEntity entity, ItemStack stack) { return true; }
            @Override public int consumeAmmo(LivingEntity entity, ItemStack stack, int amount) { return amount; }
        };
        check(legacy.getAvailableAmmoCount(player, gun).isEmpty()
                        && legacy.returnAmmo(player, gun, 9) == 0,
                "old two-method implementations inherit unknown count and reject refunds");
        try {
            AmmoSourceRegistry.register(null);
            throw new AssertionError("null provider must be rejected");
        } catch (NullPointerException expected) { }
        LivingEntity mob = new LivingEntity();
        check(AmmoSourceRegistry.findCustomAmmoSource(mob, gun).isEmpty()
                        && !AmmoSourceRegistry.hasAmmo(mob, gun),
                "an unclaimed non-player has no default player inventory");
        Source mobSource = new Source(7);
        AmmoSourceRegistry.register((shooter, stack) -> shooter == mob ? mobSource : null);
        check(AmmoSourceRegistry.hasAmmo(mob, gun) && AmmoSourceRegistry.consumeAmmo(mob, gun, 2) == 2
                        && mobSource.amount == 5,
                "a provider can supply ammo to a non-player entity");
        System.out.println("Production custom ammo provider selection and refund tests passed against stubs");
    }
}
