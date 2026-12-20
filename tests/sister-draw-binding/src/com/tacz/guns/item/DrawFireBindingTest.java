package com.tacz.guns.item;

import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.GunProperty;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.entity.shooter.GunScriptGuard;
import com.tacz.guns.entity.shooter.LivingEntityDrawGun;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.network.message.event.ServerMessageGunActionPost;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.resource.pojo.data.gun.GunHeatData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.InaccuracyType;
import com.tacz.guns.util.CycleTaskHelper;
import com.tacz.guns.util.time.GunTime;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.ZeroArgFunction;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Production holder/draw/script/scheduler with explicit game, network, and clock doubles. */
public final class DrawFireBindingTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static final class Cache extends AttachmentCacheProperty {
        @Override @SuppressWarnings("unchecked") public <T> T getCache(GunProperty<T> p) {
            if (p == GunProperties.INACCURACY) return (T) Map.of(InaccuracyType.NONE, 0f);
            if (p == GunProperties.AMMO_SPEED) return (T) Float.valueOf(20f);
            return null;
        }
        @Override @SuppressWarnings("unchecked") public <T> T getCache(String id) {
            if (SilenceModifier.ID.equals(id)) return (T) new Pair<Integer, Boolean>() {
                public Integer left() { return 0; }
                public Boolean right() { return false; }
            };
            return null;
        }
    }

    private static final class Probe extends ModernKineticGunScriptAPI {
        int spawned;
        boolean throwLua, throwJava, realProjectiles;
        Runnable heatHook;
        boolean fireProjectiles(Fixture f, int amount) {
            return runShootCycle(false, f.index.getGunData(), f.index.getBulletData(),
                    IGunOperator.fromLivingEntity(f.shooter), 1f, 0f, 0, false, 1f, amount);
        }
        @Override protected void handleShootHeatWithScript() {
            if (heatHook != null) heatHook.run(); else super.handleShootHeatWithScript();
        }
        @Override protected void spawnProjectiles(GunData gun, BulletData bullet, IGunOperator operator,
                float damage, float inaccuracy, float speed, int amount, float pitch, float yaw) {
            if (throwLua) throw new LuaError("fixture failed");
            if (throwJava) throw new IllegalStateException("fixture java error");
            if (realProjectiles) super.spawnProjectiles(gun, bullet, operator, damage, inaccuracy, speed, amount, pitch, yaw);
            else spawned += amount;
        }
    }

    private static final class Fixture {
        final LivingEntity shooter = new LivingEntity();
        final ShooterDataHolder holder = new ShooterDataHolder();
        final AbstractGunItem gun = new AbstractGunItem();
        final ItemStack stack = new ItemStack(gun);
        final CommonGunIndex index = new CommonGunIndex();
        final LivingEntityDrawGun draw = new LivingEntityDrawGun(shooter, holder);
        Fixture() {
            CycleTaskHelper.clear();
            GunTime.resetForTest();
            NeoForge.EVENT_BUS.reset();
            ServerMessageGunActionPost.reset();
            NetworkHandler.fires = NetworkHandler.draws = 0;
            AmmoSourceRegistry.available = AmmoSourceRegistry.debited = AmmoSourceRegistry.calls = 0;
            AmmoSourceRegistry.limit = Integer.MAX_VALUE;
            AmmoSourceRegistry.consumeHook = null;
            TimelessAPI.index = index;
            shooter.hand = stack;
            shooter.cacheProperty = new Cache();
            gun.magazine = 10;
        }
        void draw() { draw.draw(() -> shooter.getMainHandItem()); }
        Probe probe() {
            Probe p = new Probe();
            p.setItemStack(stack);
            p.setShooter(shooter);
            p.setDataHolder(holder);
            return p;
        }
    }

    private static void initialAndDrawBindingsFire() throws Exception {
        Fixture f = new Fixture();
        f.holder.initialData();
        f.holder.setCurrentGunItem(() -> f.shooter.getMainHandItem());
        check(f.gun.getGunId(f.stack).equals(f.holder.currentGunId), "initial binding stores held gun id");
        Probe initialized = f.probe();
        initialized.shootOnce(true);
        check(initialized.spawned == 1 && f.gun.magazine == 9,
                "initial binding permits one real script cycle and one ammo debit");
        f.draw();
        check(f.gun.getGunId(f.stack).equals(f.holder.currentGunId),
                "production draw must bind the gun id as well as the supplier");
        Probe drawn = f.probe();
        drawn.shootOnce(true);
        check(drawn.spawned == 1 && f.gun.magazine == 8,
                "production draw permits one real script cycle and one ammo debit");
        check(NeoForge.EVENT_BUS.afterCount == 2 && ServerMessageGunActionPost.fireNotifications == 2
                        && NetworkHandler.fires == 2,
                "successful cycles emit fire and post notifications exactly once each");

        String mixin = Files.readString(Path.of("src/main/java/com/tacz/guns/mixin/common/LivingEntityMixin.java"));
        String needle = "this.tacz$data.setCurrentGunItem(() -> tacz$shooter.getMainHandItem());";
        check(mixin.contains(needle), "production mixin initialData must bind gun ID (static wiring check)");
        check(mixin.contains("this.tacz$data.currentGunItem == null || this.tacz$data.currentGunId == null"),
                "server fallback also binds after respawning with an initially empty hand (static wiring check)");
        check(mixin.contains("tacz$runGunAction(\"tick_reload\"") && mixin.contains("tacz$runGunAction(\"shoot\""),
                "production mixin routes reload ticks and shots through the guard (static wiring check)");
    }

    private static void staleAndReentrantDrawsAreDropped() {
        Fixture f = new Fixture();
        f.draw();
        Probe old = f.probe();
        f.draw(); // same stack and same gun ID, different draw generation
        old.shootOnce(true);
        check(old.spawned == 0 && f.gun.magazine == 10, "previous draw must not fire");
        Probe current = f.probe();
        NeoForge.EVENT_BUS.beforeFire = f::draw;
        current.shootOnce(true);
        check(current.spawned == 0 && f.gun.magazine == 10,
                "redraw inside pre-fire listener must not consume ammo or spawn");
        check(NeoForge.EVENT_BUS.afterCount == 0 && !f.holder.gunScriptFailed,
                "redraw is not a script failure or successful shot");
        NeoForge.EVENT_BUS.beforeFire = null;
        Probe next = f.probe();
        f.shooter.hand = new ItemStack(f.gun); // same ID, different stack
        next.shootOnce(true);
        check(next.spawned == 0 && f.gun.magazine == 10,
                "replacement stack of same ID must not inherit delayed fire");
    }

    private static void reentrantDrawRetainsReplacement() {
        Fixture f = new Fixture();
        f.draw();
        AbstractGunItem replacementGun = new AbstractGunItem();
        ItemStack replacement = new ItemStack(replacementGun);
        NetworkHandler.draws = 0;
        NeoForge.EVENT_BUS.beforeDraw = () -> {
            NeoForge.EVENT_BUS.beforeDraw = null;
            f.shooter.hand = replacement;
            f.draw.draw(() -> replacement);
        };
        f.draw.draw(() -> f.stack);
        check(f.holder.currentGunItem.get() == replacement && f.holder.currentGunId.equals(replacementGun.getGunId(replacement))
                        && NetworkHandler.draws == 1,
                "a reentrant draw listener cannot overwrite or announce the superseded outer draw");
    }

    private static void drawEventPreservesPreviouslyBoundStack() {
        Fixture f = new Fixture();
        f.draw();
        ItemStack replacement = new ItemStack(f.gun);
        f.shooter.hand = replacement;
        f.draw();
        check(NeoForge.EVENT_BUS.lastDraw.before == f.stack && NeoForge.EVENT_BUS.lastDraw.after == replacement,
                "draw event must report the previously bound stack, not the dynamic supplier's new value");
    }

    private static void sourceAndHeatReentryStopOldShot() {
        Fixture available = new Fixture();
        available.draw();
        Probe first = available.probe();
        available.gun.availabilityHook = available::draw;
        first.shootOnce(true);
        check(first.spawned == 0 && available.gun.magazine == 10 && NetworkHandler.fires == 0,
                "redraw in ammo availability cannot consume or fire an old shot");

        Fixture paid = new Fixture();
        paid.draw();
        paid.gun.inventory = true;
        paid.index.data.bolt = Bolt.OPEN_BOLT;
        AmmoSourceRegistry.available = 1;
        AmmoSourceRegistry.consumeHook = paid::draw;
        Probe second = paid.probe();
        second.shootOnce(true);
        check(AmmoSourceRegistry.debited == 1 && second.spawned == 0 && NetworkHandler.fires == 0
                        && NeoForge.EVENT_BUS.afterCount == 0,
                "redraw during debit must not spawn or announce a stale shot");
        // The provider API does not promise a refund of an already committed debit.
        AmmoSourceRegistry.consumeHook = null;

        Fixture heat = new Fixture();
        heat.draw();
        heat.index.data.heat = new GunHeatData();
        Probe third = heat.probe();
        third.heatHook = heat::draw;
        third.shootOnce(true);
        check(third.spawned == 0 && NetworkHandler.fires == 0 && NeoForge.EVENT_BUS.afterCount == 0,
                "redraw inside heat Lua hook must stop the old shot before network and spawn");
    }

    private static void redrawDuringProjectileCreationStopsTheOldShot() {
        Fixture normal = new Fixture();
        normal.draw();
        Probe allowed = normal.probe(); allowed.realProjectiles = true;
        check(allowed.fireProjectiles(normal, 3) && normal.shooter.world.spawned == 3
                        && NetworkHandler.fires == 1 && NeoForge.EVENT_BUS.afterCount == 1,
                "without a redraw all pellets spawn and the completed shot is announced");

        Fixture duringSpread = new Fixture();
        duringSpread.draw();
        Probe spread = duringSpread.probe(); spread.realProjectiles = true;
        duringSpread.gun.spreadHook = duringSpread::draw;
        check(!spread.fireProjectiles(duringSpread, 3) && duringSpread.shooter.world.spawned == 0
                        && NetworkHandler.fires == 0 && NeoForge.EVENT_BUS.afterCount == 0,
                "redraw during spread must not insert or announce a stale projectile");

        Fixture duringSpawn = new Fixture();
        duringSpawn.draw();
        Probe spawning = duringSpawn.probe(); spawning.realProjectiles = true;
        duringSpawn.shooter.world.onAdd = duringSpawn::draw;
        check(!spawning.fireProjectiles(duringSpawn, 3) && duringSpawn.shooter.world.spawned == 1
                        && duringSpawn.gun.spreadCalls == 1
                        && NetworkHandler.fires == 0 && NeoForge.EVENT_BUS.afterCount == 0
                        && ServerMessageGunActionPost.fireNotifications == 0,
                "redraw while adding the first pellet must stop later pellets and stale notifications");
        // A pellet already inserted by the world before the callback cannot be rolled back.
    }

    private static void redrawDuringMagazineDebitKeepsPaidRound() {
        Fixture f = new Fixture();
        ModernKineticGunItem gun = new ModernKineticGunItem(new AbstractGunItem.Properties());
        ItemStack stack = new ItemStack(gun);
        f.shooter.hand = stack;
        f.draw();
        f.index.data.reload.type = FeedType.MAGAZINE;
        f.index.data.bolt = Bolt.CLOSED_BOLT;
        f.index.data.max = 4;
        ModernKineticGunScriptAPI api = new ModernKineticGunScriptAPI();
        api.setItemStack(stack); api.setShooter(f.shooter); api.setDataHolder(f.holder);
        AmmoSourceRegistry.available = 1;
        AmmoSourceRegistry.consumeHook = f::draw;
        gun.defaultReloadFinishing(api, false);
        check(AmmoSourceRegistry.debited == 1 && gun.magazine == 1 && !gun.chamber && !f.holder.gunScriptFailed,
                "same-stack redraw retains a paid round without chambering it in the new action");
        AmmoSourceRegistry.consumeHook = null;
    }

    private static void guardChecksAfterCallbacks() {
        Fixture f = new Fixture();
        f.draw();
        f.holder.reloadTimestamp = 10;
        f.holder.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        String result = GunScriptGuard.run(f.holder, f.shooter, f.holder.currentGunId, "swap",
                () -> { f.shooter.hand = new ItemStack(f.gun); return "stale"; }, "fallback");
        check(result.equals("fallback") && f.holder.currentGunId == null && f.holder.reloadTimestamp == -1,
                "guard must recheck held identity after a callback, even for the same gun ID");

        f.shooter.hand = f.stack; f.draw();
        GunScriptGuard.run(f.holder, f.shooter, f.holder.currentGunId, "swap_then_error", () -> {
            f.shooter.hand = new ItemStack(f.gun);
            throw new LuaError("error after swap");
        });
        check(f.holder.currentGunId == null && !f.holder.gunScriptFailed,
                "a failed old callback must not poison an unbound replacement gun");
    }

    private static void unannouncedSameIdSwapCannotInheritDraw() {
        Fixture f = new Fixture();
        f.draw();
        f.holder.reloadTimestamp = 10;
        f.holder.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        f.shooter.hand = new ItemStack(f.gun); // same item and gun ID, no draw packet yet
        AtomicInteger calls = new AtomicInteger();
        String result = GunScriptGuard.run(f.holder, f.shooter, f.holder.currentGunId, "swap_before_action",
                () -> { calls.incrementAndGet(); return "stale"; }, "fallback");
        check(result.equals("fallback") && calls.get() == 0 && f.holder.currentGunId == null
                        && f.holder.reloadTimestamp == -1,
                "same-ID replacement between callbacks must not inherit the old draw or reload");

        f.shooter.hand = f.stack;
        f.draw();
        f.holder.gunScriptFailed = true;
        f.shooter.hand = new ItemStack(f.gun);
        GunScriptGuard.run(f.holder, f.shooter, f.holder.currentGunId, "failed_old_draw", calls::incrementAndGet);
        check(f.holder.currentGunId == null,
                "even a failed old draw is invalidated on an unannounced replacement");
    }

    private static void exceptionsAreContainedPerDraw() {
        Fixture f = new Fixture();
        f.draw();
        Probe bad = f.probe();
        bad.throwLua = true;
        f.holder.reloadTimestamp = 10;
        f.holder.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        bad.shootOnce(false);
        check(f.holder.gunScriptFailed && f.holder.reloadTimestamp == -1 && !f.holder.reloadStateType.isReloading(),
                "LuaError from an immediate scheduled cycle is isolated and cancels its draw");
        check(NeoForge.EVENT_BUS.afterCount == 0, "failed projectile hook does not announce successful fire");
        f.draw();
        check(!f.holder.gunScriptFailed, "new draw clears prior Lua failure");
        Probe javaError = f.probe();
        javaError.throwJava = true;
        try {
            javaError.shootOnce(false);
            throw new AssertionError("unexpected Java exceptions must propagate");
        } catch (IllegalStateException expected) {
            check(!f.holder.gunScriptFailed, "Java error is not misclassified as pack LuaError");
        }
    }

    private static void malformedReloadStateIsLuaFailure() {
        Fixture f = new Fixture();
        ModernKineticGunItem gun = new ModernKineticGunItem(new AbstractGunItem.Properties());
        ItemStack stack = new ItemStack(gun);
        f.shooter.hand = stack;
        f.draw();
        f.holder.reloadTimestamp = 10;
        f.holder.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        f.index.script = new LuaTable();
        f.index.script.set("tick_reload", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                return LuaValue.varargsOf(new LuaValue[]{LuaValue.valueOf(-1), LuaValue.ZERO});
            }
        });
        ReloadState result = GunScriptGuard.run(f.holder, f.shooter, f.holder.currentGunId,
                "tick_reload", () -> gun.tickReload(f.holder, stack, f.shooter), new ReloadState());
        check(!result.getStateType().isReloading() && f.holder.gunScriptFailed && f.holder.reloadTimestamp == -1,
                "invalid script enum is a contained LuaError, not an array crash");
    }

    private static void asyncWorkTracksDrawAndLifetime() {
        Fixture f = new Fixture();
        f.draw();
        AtomicInteger calls = new AtomicInteger();
        Probe p = f.probe();
        p.safeAsyncTask(new ZeroArgFunction() {
            public LuaValue call() { calls.incrementAndGet(); return LuaValue.TRUE; }
        }, 100, 25, 3);
        GunTime.now = 99;
        CycleTaskHelper.tick();
        check(calls.get() == 0, "delayed task must not fire early");
        f.draw();
        GunTime.now = 100;
        CycleTaskHelper.tick();
        check(calls.get() == 0 && !f.holder.gunScriptFailed, "redraw invalidates only old delayed work");
    }

    public static void main(String[] args) throws Exception {
        initialAndDrawBindingsFire();
        staleAndReentrantDrawsAreDropped();
        reentrantDrawRetainsReplacement();
        drawEventPreservesPreviouslyBoundStack();
        sourceAndHeatReentryStopOldShot();
        redrawDuringProjectileCreationStopsTheOldShot();
        redrawDuringMagazineDebitKeepsPaidRound();
        guardChecksAfterCallbacks();
        unannouncedSameIdSwapCannotInheritDraw();
        exceptionsAreContainedPerDraw();
        malformedReloadStateIsLuaFailure();
        asyncWorkTracksDrawAndLifetime();
        System.out.println("Production draw, fire, Lua failure and scheduler contracts passed against isolated doubles");
    }
}
