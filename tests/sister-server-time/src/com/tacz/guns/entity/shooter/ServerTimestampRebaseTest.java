package com.tacz.guns.entity.shooter;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.ClientMessageSyncBaseTimestamp;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;

/** Actual server shot, holder and base-sync handler against minimal game/loader doubles. */
public final class ServerTimestampRebaseTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static final class Gun implements IGun {
        FireMode mode = FireMode.SEMI;
        public Identifier getGunId(ItemStack stack) { return new Identifier("fixture:gun"); }
        public FireMode getFireMode(ItemStack stack) { return mode; }
        public boolean hasBulletInBarrel(ItemStack stack) { return false; }
        public boolean useInventoryAmmo(ItemStack stack) { return false; }
        public boolean hasInventoryAmmo(LivingEntity shooter, ItemStack stack, boolean check) { return true; }
        public int getCurrentAmmoCount(ItemStack stack) { return 10; }
        public boolean isOverheatLocked(ItemStack stack) { return false; }
        public void reduceCurrentAmmoCount(ItemStack stack) { }
        public void setBulletInBarrel(ItemStack stack, boolean value) { }
    }

    private static final class Operator implements IGunOperator {
        final ShooterDataHolder holder;
        Operator(ShooterDataHolder holder) { this.holder = holder; }
        public ShooterDataHolder getDataHolder() { return holder; }
        public boolean needCheckAmmo() { return false; }
    }

    private static final class Shooter extends LivingEntityShoot {
        Shooter(LivingEntity entity, ShooterDataHolder holder) { super(entity, holder, new LivingEntityDrawGun()); }
        long chargeElapsed() { return getChargeElapsedMillis(); }
    }

    private static final class Context implements IPayloadContext {
        final ServerPlayer player;
        final Queue<Runnable> queue = new ArrayDeque<>();
        Context(ServerPlayer player) { this.player = player; }
        public Player player() { return player; }
        public CompletableFuture<Void> enqueueWork(Runnable action) { queue.add(action); return new CompletableFuture<>(); }
        void drain() { while (!queue.isEmpty()) queue.remove().run(); }
    }

    public static void main(String[] args) {
        ShooterDataHolder holder = new ShooterDataHolder();
        ServerPlayer player = new ServerPlayer();
        player.operator = new Operator(holder);
        Gun gun = new Gun();
        ItemStack stack = new ItemStack(gun);
        player.mainHand = stack;
        holder.setCurrentGunItem(() -> stack);
        Shooter shooter = new Shooter(player, holder);
        Context context = new Context(player);

        long oldBase = System.currentTimeMillis() - 5_000;
        holder.baseTimestamp = oldBase;
        check(shooter.shoot(() -> 0f, () -> 0f, 4_800) == ShootResult.SUCCESS, "first real shot accepted");
        // Weapon scripts may change this offset after the shot; it remains in its old clock domain.
        holder.shootTimestamp += 12;
        long shotWall = oldBase + 4_812;
        check(holder.getShootTimestampMillis() == shotWall, "recordShot retains the original base and script adjustment");
        long chargeStart = System.currentTimeMillis();
        long beforeCharge = shooter.chargeElapsed();
        long chargeEnd = System.currentTimeMillis();
        check(beforeCharge >= chargeStart - shotWall && beforeCharge <= chargeEnd - shotWall,
                "charge elapsed uses the shot's wall-clock base");

        long beforeSync = System.currentTimeMillis();
        ClientMessageSyncBaseTimestamp.handle(ClientMessageSyncBaseTimestamp.INSTANCE, context);
        check(holder.baseTimestamp == oldBase && context.queue.size() == 1, "sync handler queues the mutation");
        context.drain();
        long newBase = holder.baseTimestamp;
        check(newBase >= beforeSync && newBase <= System.currentTimeMillis(), "sync handler installs its captured server time");
        check(holder.getShootTimestampMillis() == shotWall && holder.baseTimestamp + holder.shootTimestamp == shotWall,
                "resync preserves both wall time and the public fields' shared clock domain");
        // Choose an exact reference instant rather than depending on how quickly CI schedules us.
        long referenceWall = shotWall + 100;
        long oldClockCooldown = 995 - (referenceWall - shotWall);
        long newClockCooldown = shooter.getShootCoolDown(referenceWall - newBase);
        check(newClockCooldown == oldClockCooldown && newClockCooldown == 895,
                "resync preserves an active cooldown in either clock domain");
        check(shooter.getShootCoolDown(30) == Math.max(0, 995 - (newBase + 30 - shotWall)),
                "a non-negative new-client timestamp computes the same real interval");
        chargeStart = System.currentTimeMillis();
        long afterCharge = shooter.chargeElapsed();
        chargeEnd = System.currentTimeMillis();
        check(afterCharge >= chargeStart - shotWall && afterCharge <= chargeEnd - shotWall,
                "charge validation remains anchored to the previous shot after sync");
        gun.mode = FireMode.BURST;
        check(shooter.getShootCoolDown(referenceWall - newBase) == newClockCooldown,
                "burst minimum interval uses the same preserved shot base");
        gun.mode = FireMode.SEMI;

        // A second sync is common after latency drift or dimension travel; it must not
        // repeatedly accumulate an offset or leave a multi-minute phantom cooldown.
        ClientMessageSyncBaseTimestamp.handle(ClientMessageSyncBaseTimestamp.INSTANCE, context);
        context.drain();
        long secondBase = holder.baseTimestamp;
        long futureWall = secondBase + 30;
        check(shooter.getShootCoolDown(futureWall - secondBase)
                        == Math.max(0, 995 - (futureWall - shotWall)),
                "repeated syncs retain the same real cooldown");
        check(holder.getShootTimestampMillis() == shotWall, "repeated syncs retain the shot timestamp");

        check(shooter.shoot(() -> 0f, () -> 0f, 2_000) == ShootResult.SUCCESS,
                "a later shot is accepted after resync, not blocked by the old session age");
        check(holder.getLastShootTimestampMillis() == shotWall,
                "Lua previous-shot wall time survives a cross-base transition");
        check(holder.getShootTimestampMillis() == secondBase + 2_000,
                "new shot belongs to the new base");
        holder.initialData();
        check(holder.shootTimestamp == -1 && holder.elapsedSinceShot(2_000) == 2_001,
                "draw reset retains the pre-existing no-shot sentinel behavior");

        ShooterDataHolder adjusted = new ShooterDataHolder();
        adjusted.currentGunItem = () -> stack;
        adjusted.baseTimestamp = 100_000;
        adjusted.recordShot(12);
        adjusted.shootTimestamp -= 13; // A legal script adjustment reaches the old -1 sentinel.
        adjusted.rebaseTimestamp(100_010);
        Shooter adjustedShooter = new Shooter(player, adjusted);
        check(adjusted.hasRecordedShot() && adjusted.getShootTimestampMillis() == 99_999
                        && adjustedShooter.getShootCoolDown(0) == 984,
                "negative adjusted offsets retain the shot base and active cooldown");
        adjusted.recordShot(2_000);
        check(adjusted.getLastShootTimestampMillis() == 99_999,
                "a negative previous offset is not mistaken for the no-shot sentinel");
        adjusted.rebaseTimestamp(100_250);
        check(adjusted.getLastShootTimestampMillis() == 99_999
                        && adjusted.baseTimestamp + adjusted.lastShootTimestamp == 99_999
                        && adjusted.getShootTimestampMillis() == 102_010,
                "repeated rebase preserves both public shot offsets, including a negative previous one");
        adjusted.initialData();
        adjusted.rebaseTimestamp(100_500);
        check(!adjusted.hasRecordedShot() && adjusted.shootTimestamp == -1,
                "draw reset clears the recorded-shot flag and rebase preserves its sentinel");

        // Public fields predate these helpers; integrations that set a nonnegative offset
        // directly should still be interpreted relative to the currently assigned base.
        ShooterDataHolder direct = new ShooterDataHolder();
        direct.baseTimestamp = 80_000;
        direct.shootTimestamp = 100;
        direct.lastShootTimestamp = 50;
        direct.rebaseTimestamp(80_200);
        check(direct.hasRecordedShot() && direct.shootTimestamp == -100 && direct.lastShootTimestamp == -150
                        && direct.getShootTimestampMillis() == 80_100 && direct.getLastShootTimestampMillis() == 80_050,
                "directly assigned nonnegative public offsets are rebased from their current base");
        direct.recordShot(10);
        check(direct.getLastShootTimestampMillis() == 80_100,
                "rebased negative direct offset remains a real previous shot");

        ShooterDataHolder empty = new ShooterDataHolder();
        empty.rebaseTimestamp(empty.baseTimestamp + 10_000);
        check(empty.shootTimestamp == -1 && empty.lastShootTimestamp == -1 && !empty.hasRecordedShot(),
                "clock rebase leaves both uninitialized sentinels intact");

        ShooterDataHolder live = new ShooterDataHolder();
        live.setCurrentGunItem(() -> stack);
        player.operator = new Operator(live);
        live.baseTimestamp = System.currentTimeMillis() - 10_000;
        live.recordShot(8_000); // A genuine old-clock shot whose cooldown has already elapsed.
        ClientMessageSyncBaseTimestamp.handle(ClientMessageSyncBaseTimestamp.INSTANCE, context);
        context.drain();
        Shooter liveShooter = new Shooter(player, live);
        SyncConfig.SERVER_SHOOT_NETWORK_V.value = true;
        long currentRelative = System.currentTimeMillis() - live.baseTimestamp;
        check(liveShooter.shoot(() -> 0f, () -> 0f, currentRelative) == ShootResult.SUCCESS,
                "post-resync shot passes both real cooldown and wire-time validation");
        long accepted = live.shootTimestamp;
        int resyncs = NetworkHandler.resyncs;
        long forgedFuture = System.currentTimeMillis() - live.baseTimestamp + 10_000;
        check(liveShooter.shoot(() -> 0f, () -> 0f, forgedFuture) == ShootResult.NETWORK_FAIL
                        && NetworkHandler.resyncs == resyncs + 1 && live.shootTimestamp == accepted,
                "out-of-window wire time remains rejected and requests a resync");
        System.out.println("Production server shooting and timestamp-resync tests passed against stubs");
    }
}
