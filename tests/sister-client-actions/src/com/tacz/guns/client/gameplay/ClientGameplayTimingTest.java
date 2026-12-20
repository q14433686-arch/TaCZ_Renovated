package com.tacz.guns.client.gameplay;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.other.KeepingItemRenderer;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.event.ClientGunTimeLifecycle;
import com.tacz.guns.client.event.CommonNetworkCacheEvent;
import com.tacz.guns.client.event.InventoryEvent;
import com.tacz.guns.client.model.papi.PapiManager;
import com.tacz.guns.client.network.ClientPacketSession;
import com.tacz.guns.client.renderer.item.AnimateGeoItemRenderer;
import com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.network.message.ClientMessagePlayerShoot;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.DelayedTask;
import com.tacz.guns.util.time.ClientGunTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientPauseChangeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

/** Exercises actual shooting, drawing, ammo and lifecycle code with isolated Minecraft doubles. */
public final class ClientGameplayTimingTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static final class Operator implements IGunOperator {
        boolean needAmmo = true, consume = true;
        long shootCooldown, drawCooldown, meleeCooldown;
        boolean bolting;
        float sprint;
        final ReloadState reload = new ReloadState();
        @Override public long getSynShootCoolDown() { return shootCooldown; }
        @Override public ReloadState getSynReloadState() { return reload; }
        @Override public long getSynDrawCoolDown() { return drawCooldown; }
        @Override public boolean getSynIsBolting() { return bolting; }
        @Override public long getSynMeleeCoolDown() { return meleeCooldown; }
        @Override public float getSynSprintTime() { return sprint; }
        @Override public boolean consumesAmmoOrNot() { return consume; }
        @Override public boolean needCheckAmmo() { return needAmmo; }
        @Override public AttachmentCacheProperty getCacheProperty() { return null; }
    }

    private static final class Gun extends com.tacz.guns.api.item.gun.AbstractGunItem {
        FireMode mode = FireMode.SEMI;
        boolean inventory, dummy, chamber, overheated;
        int magazine = 10, dummyCount;
        String display = "display";
        @Override public Identifier getGunId(ItemStack stack) { return new Identifier("gun:" + stack.components); }
        @Override public Identifier getGunDisplayId(ItemStack stack) { return new Identifier(display); }
        @Override public FireMode getFireMode(ItemStack stack) { return mode; }
        @Override public boolean hasBulletInBarrel(ItemStack stack) { return chamber; }
        @Override public boolean useInventoryAmmo(ItemStack stack) { return inventory; }
        @Override public boolean useDummyAmmo(ItemStack stack) { return dummy; }
        @Override public int getDummyAmmoAmount(ItemStack stack) { return dummyCount; }
        @Override public boolean hasInventoryAmmo(LocalPlayer player, ItemStack stack, boolean needCheck) {
            return !needCheck || ClientAmmoCount.get(player, stack, this) > 0;
        }
        @Override public int getCurrentAmmoCount(ItemStack stack) { return magazine; }
        @Override public boolean isOverheatLocked(ItemStack stack) { return overheated; }
        @Override public boolean canReload(LocalPlayer player, ItemStack stack) { return true; }
    }

    private static final class Ammo implements IAmmo {
        static int checks;
        @Override public boolean isAmmoOfGun(ItemStack gun, ItemStack ammo) { checks++; return gun.components == ammo.components; }
    }

    private static final class Box implements IAmmoBox {
        int amount;
        int writes;
        Identifier ammoId = new Identifier("fixture:ammo");
        boolean creative, all;
        @Override public boolean isAmmoBoxOfGun(ItemStack gun, ItemStack ammo) { return all || gun.components == ammo.components; }
        @Override public boolean isAllTypeCreative(ItemStack ammo) { return all; }
        @Override public boolean isCreative(ItemStack ammo) { return creative; }
        @Override public int getAmmoCount(ItemStack ammo) { return amount; }
        @Override public void setAmmoCount(ItemStack ammo, int count) { amount = count; writes++; }
        @Override public void setAmmoId(ItemStack ammo, Identifier id) { ammoId = id; writes++; }
    }

    private static final class Case {
        final Minecraft mc = Minecraft.getInstance();
        final ManualScheduler timer = new ManualScheduler();
        final LocalPlayer player = new LocalPlayer();
        final Operator operator = new Operator();
        final Gun gun = new Gun();
        final ItemStack held = new ItemStack(gun);
        final LocalPlayerDataHolder data = new LocalPlayerDataHolder(player, timer);
        final LocalPlayerShoot shoot = new LocalPlayerShoot(data, player);
        final LocalPlayerDraw draw = new LocalPlayerDraw(data, player);

        Case() {
            mc.player = player;
            mc.level = new Object();
            mc.connection = new Object();
            mc.paused = false;
            mc.queued.clear();
            player.data = data;
            player.operator = operator;
            player.inventory.slots[0] = held;
            ClientGunTime.paused = false;
            ClientGunTime.now = 1_000_000;
            ClientGunTimeLifecycle.reconcile(mc);
            LocalPlayerDataHolder.clientClickButtonTimestamp = -1;
            LocalPlayerDataHolder.clientBaseTimestamp = System.currentTimeMillis() - 5_000;
            TimelessAPI.data = new GunData();
            TimelessAPI.display = new GunDisplayInstance();
            TimelessAPI.noDisplay = false;
            BuiltinItemRendererRegistry.INSTANCE.renderer = null;
            ClientPacketDistributor.SENT.clear();
            SoundPlayManager.fires = SoundPlayManager.draws = SoundPlayManager.putAways = SoundPlayManager.dry = 0;
            SoundPlayManager.soundThread = null;
        }

        void wake() throws Exception { timer.wakeOnWorker(); drain(); }
        void drain() { while (!mc.queued.isEmpty()) mc.queued.remove().run(); }
        List<ClientMessagePlayerShoot> shots() {
            return ClientPacketDistributor.SENT.stream().filter(ClientMessagePlayerShoot.class::isInstance)
                    .map(ClientMessagePlayerShoot.class::cast).toList();
        }
        void advance(long millis) { ClientGunTime.advance(millis); }
        void pause(boolean value) {
            mc.paused = value;
            ClientGunTimeLifecycle.onPauseChanged(new ClientPauseChangeEvent.Post(value));
        }
        void ammo(int slot, int count, int component) {
            ItemStack ammo = new ItemStack(new Ammo(), count);
            ammo.components = component;
            player.inventory.slots[slot] = ammo;
            player.inventory.setChanged();
        }
    }

    private static void shotAndWireClock() throws Exception {
        Case c = new Case();
        NeoForge.EVENT_BUS.gunFirePostCount = 0;
        check(c.shoot.shoot() == ShootResult.SUCCESS && !c.data.isShootRecorded, "semi shot scheduled");
        check(c.shots().isEmpty() && SoundPlayManager.fires == 0 && NeoForge.EVENT_BUS.gunFirePostCount == 0,
                "worker must not send or play before client wake, and no post event fires early");
        c.wake();
        check(c.shots().size() == 1 && SoundPlayManager.fires == 1 && c.data.isShootRecorded, "semi shot executed once");
        check(NeoForge.EVENT_BUS.gunFirePostCount == 1, "exactly one GunFirePostEvent follows the executed local shot");
        check(SoundPlayManager.soundThread == Thread.currentThread(), "effects run on client thread");
        long wire = c.shots().getFirst().timestamp();
        check(wire >= 4_900 && wire < 10_000, "wire timestamp remains wall-clock based, not pause clock");
        check(c.data.clientShootTimestamp == ClientGunTime.now && c.timer.liveCount() == 0, "local timestamp and timer cleanup");
        check(c.shoot.shoot() == ShootResult.COOL_DOWN, "normal cooldown still applies");
    }

    private static void burstAmmoAndHandshake() throws Exception {
        Case c = new Case();
        c.gun.mode = FireMode.BURST;
        c.gun.inventory = true;
        c.gun.magazine = 0; // The HUD never populated the gun stack.
        c.ammo(1, 2, 0);
        check(c.shoot.shoot() == ShootResult.SUCCESS, "inventory-fed burst without HUD side effects");
        c.wake();
        c.advance(49); c.wake();
        check(c.shots().size() == 1 && SoundPlayManager.fires == 1, "burst waits until due");
        c.advance(1); c.wake();
        c.advance(100); c.wake();
        check(c.shots().size() == 1 && SoundPlayManager.fires == 2 && c.timer.liveCount() == 0,
                "two available rounds cap burst; one packet per trigger");

        Case empty = new Case();
        empty.gun.inventory = true;
        check(empty.shoot.shoot() == ShootResult.NO_AMMO && SoundPlayManager.dry == 1 && empty.timer.liveCount() == 0,
                "empty inventory plays dry sound without scheduling");

        Case creative = new Case();
        creative.gun.inventory = true;
        creative.gun.mode = FireMode.BURST;
        creative.operator.needAmmo = false;
        creative.operator.consume = true;
        check(creative.shoot.shoot() == ShootResult.SUCCESS, "creative inventory availability bypass");
        creative.wake(); creative.advance(50); creative.wake(); creative.advance(50); creative.wake();
        check(creative.shots().size() == 1 && SoundPlayManager.fires == 3,
                "creative direct-feed remains unlimited even if shooting consume flag is enabled");

        Case magazine = new Case();
        magazine.gun.mode = FireMode.BURST;
        magazine.gun.magazine = 1;
        magazine.gun.chamber = true;
        TimelessAPI.data.bolt = Bolt.CLOSED_BOLT;
        magazine.operator.needAmmo = false;
        magazine.operator.consume = true;
        check(magazine.shoot.shoot() == ShootResult.SUCCESS, "creative magazine shot");
        magazine.wake(); magazine.advance(50); magazine.wake(); magazine.advance(50); magazine.wake();
        check(SoundPlayManager.fires == 2, "creative consuming magazines count magazine plus chamber");

        Case noHandshake = new Case();
        LocalPlayerDataHolder.clientBaseTimestamp = -1;
        check(noHandshake.shoot.shoot() == ShootResult.SUCCESS, "pre-handshake request scheduled");
        noHandshake.wake();
        check(noHandshake.shots().isEmpty() && SoundPlayManager.fires == 0 && noHandshake.data.isShootRecorded
                        && noHandshake.timer.liveCount() == 0,
                "pre-handshake request must stop without a shot or stuck future");
        LocalPlayerDataHolder.clientBaseTimestamp = System.currentTimeMillis();
        check(noHandshake.shoot.shoot() == ShootResult.SUCCESS, "later handshake permits retry");
        noHandshake.wake();
        check(noHandshake.shots().size() == 1, "retry after handshake sent");
    }

    private static void customAmmoPrediction() throws Exception {
        Case c = new Case();
        c.gun.inventory = true;
        c.gun.mode = FireMode.BURST;
        c.gun.magazine = 0;
        c.ammo(1, 9, 0); // An owning source must mask these unrelated vanilla rounds.
        final class ExternalSource implements AmmoSource {
            boolean available = true;
            java.util.OptionalInt exact = java.util.OptionalInt.empty();
            @Override public boolean hasAmmo(net.minecraft.world.entity.LivingEntity owner, ItemStack stack) {
                return available;
            }
            @Override public int consumeAmmo(net.minecraft.world.entity.LivingEntity owner, ItemStack stack, int requested) {
                throw new AssertionError("client prediction must not consume addon ammunition");
            }
            @Override public java.util.OptionalInt getAvailableAmmoCount(net.minecraft.world.entity.LivingEntity owner,
                                                                         ItemStack stack) {
                return exact;
            }
        }
        ExternalSource source = new ExternalSource();
        AmmoSourceRegistry.register((owner, stack) -> owner == c.player && stack == c.held ? source : null);
        check(ClientAmmoCount.magazine(c.player, c.held.copy(), c.gun) == 1,
                "a render copy resolves custom source with the actual held stack");
        ItemStack equivalentOtherStack = c.held.copy();
        c.player.inventory.slots[0] = equivalentOtherStack; // no inventory version bump
        check(ClientAmmoCount.magazine(c.player, equivalentOtherStack.copy(), c.gun) == 9,
                "switching to an equal but distinct held stack invalidates the source cache");
        c.player.inventory.slots[0] = c.held;
        check(ClientAmmoCount.magazine(c.player, c.held.copy(), c.gun) == 1,
                "switching back immediately restores the original custom source");
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 1
                        && ClientAmmoCount.getForPrediction(c.player, c.held, c.gun, 3) == 3,
                "unknown custom count displays availability but predicts a whole burst");
        check(c.shoot.shoot() == ShootResult.SUCCESS, "custom direct-feed burst starts");
        c.wake(); c.advance(50); c.wake(); c.advance(50); c.wake();
        check(c.shots().size() == 1 && SoundPlayManager.fires == 3 && c.timer.liveCount() == 0,
                "unknown count does not suppress the server's remaining burst effects");
        source.exact = java.util.OptionalInt.of(2);
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 2
                        && ClientAmmoCount.getForPrediction(c.player, c.held, c.gun, 3) == 2,
                "opt-in exact count caps prediction without reading inventory");
        source.exact = java.util.OptionalInt.of(Integer.MAX_VALUE);
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == ClientAmmoCount.MAX_DISPLAY_COUNT,
                "exact custom count respects display cap");
        source.exact = java.util.OptionalInt.of(-4);
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 0, "negative custom count is clamped");
        source.exact = java.util.OptionalInt.empty(); source.available = false;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 0
                        && ClientAmmoCount.getForPrediction(c.player, c.held, c.gun, 3) == 0,
                "empty custom source does not fall back to unrelated inventory");
        c.gun.dummy = true; c.gun.dummyCount = 4;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 4, "dummy ammunition retains priority");
        c.operator.needAmmo = false;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == ClientAmmoCount.MAX_DISPLAY_COUNT,
                "creative bypass retains priority");
    }

    private static void pauseAndStall() throws Exception {
        Case c = new Case();
        c.data.clientShootTimestamp = ClientGunTime.now - 70; // 30ms of cooldown left
        check(c.shoot.shoot() == ShootResult.SUCCESS, "short remaining cooldown schedules shot");
        c.timer.wakeOnWorker(); // queued just before the game pauses
        c.pause(true);
        c.advance(5000);
        c.drain();
        check(c.shots().isEmpty() && SoundPlayManager.fires == 0 && c.timer.liveCount() == 1,
                "queued wake waits through true game pause");
        check(c.shoot.shoot() == ShootResult.COOL_DOWN, "paused input blocked");
        c.pause(false);
        c.advance(29); c.wake();
        check(c.shots().isEmpty(), "remaining cooldown survives pause");
        c.advance(1); c.wake();
        check(c.shots().size() == 1 && SoundPlayManager.fires == 1, "shot resumes at due time");

        Case delayedHook = new Case();
        check(delayedHook.shoot.shoot() == ShootResult.SUCCESS, "pause event race scheduled");
        delayedHook.timer.wakeOnWorker();
        delayedHook.mc.paused = true; // Clock has not yet received the change event.
        delayedHook.drain();
        check(delayedHook.shots().isEmpty(), "Minecraft pause also blocks a queued wake");
        delayedHook.mc.paused = false;
        delayedHook.wake();
        check(delayedHook.shots().size() == 1, "pending wake resumes");

        Case stall = new Case();
        stall.gun.mode = FireMode.BURST;
        check(stall.shoot.shoot() == ShootResult.SUCCESS, "burst for frame stall");
        stall.wake(); stall.advance(10_000); stall.wake();
        check(SoundPlayManager.fires == 2, "stalled frame does not replay unbounded burst backlog");
        stall.wake();
        check(SoundPlayManager.fires == 2, "no extra burst at unchanged time");
        stall.advance(50); stall.wake();
        check(SoundPlayManager.fires == 3 && stall.timer.liveCount() == 0, "remaining burst completes on cadence");
    }

    private static void staleWake(String label, java.util.function.Consumer<Case> change) throws Exception {
        Case c = new Case();
        check(c.shoot.shoot() == ShootResult.SUCCESS, label + " scheduled");
        c.timer.wakeOnWorker();
        change.accept(c);
        c.drain();
        check(c.shots().isEmpty() && SoundPlayManager.fires == 0 && !c.data.hasPendingShoot(), label + " invalidated queued shot");
    }

    private static void invalidation() throws Exception {
        staleWake("slot", c -> c.player.inventory.selected = 1);
        staleWake("item", c -> c.player.inventory.slots[0] = new ItemStack(new Gun()));
        staleWake("in-place gun identity", c -> c.held.components = 1);
        staleWake("display identity", c -> c.gun.display = "different");
        staleWake("player", c -> c.mc.player = new LocalPlayer());
        staleWake("level", c -> c.mc.level = new Object());
        staleWake("connection", c -> c.mc.connection = new Object());
        staleWake("death", c -> c.player.dead = true);
        staleWake("epoch", c -> ClientGunTime.invalidateEpoch());
        staleWake("non-shoot lock", c -> c.data.lockState(op -> true));
        staleWake("clone", c -> ClientGunTimeLifecycle.onClone(new ClientPlayerNetworkEvent.Clone(c.player)));

        Case c = new Case();
        check(c.shoot.shoot() == ShootResult.SUCCESS, "gun switch shot scheduled");
        c.timer.wakeOnWorker();
        c.player.inventory.slots[0] = new ItemStack(new Object());
        c.data.clientReloadStarting = true;
        c.data.clientBoltStarting = true;
        c.draw.draw(c.held);
        c.drain();
        check(!c.data.clientReloadStarting && !c.data.clientBoltStarting && c.shots().isEmpty()
                        && SoundPlayManager.fires == 0 && c.timer.liveCount() == 0,
                "drawing a non-gun clears action predictions and invalidates an already queued shot");

        Case rejected = new Case();
        rejected.timer.reject = true;
        try {
            rejected.shoot.shoot();
            throw new AssertionError("executor rejection swallowed");
        } catch (java.util.concurrent.RejectedExecutionException expected) {
            check(rejected.data.isShootRecorded && !rejected.data.hasPendingShoot(), "rejected schedule recovers shoot flag");
        }
    }

    private static void drawAndLifecycle() throws Exception {
        Case c = new Case();
        AnimateGeoItemRenderer<?, ?> renderer = new AnimateGeoItemRenderer<>();
        renderer.putAwayTime = 100;
        BuiltinItemRendererRegistry.INSTANCE.renderer = renderer;
        ItemStack old = new ItemStack(new Gun());
        c.data.clientDrawTimestamp = ClientGunTime.now - 100;
        c.draw.draw(old);
        check(c.data.drawFuture != null && c.timer.liveCount() == 1 && SoundPlayManager.draws == 0,
                "draw sound scheduled after put-away");
        c.timer.wakeOnWorker();
        c.pause(true); c.advance(5000); c.drain();
        check(SoundPlayManager.draws == 0, "queued draw sound waits while paused");
        c.pause(false); c.advance(99); c.wake();
        check(SoundPlayManager.draws == 0, "draw waits for remaining delay");
        c.advance(1); c.wake();
        check(SoundPlayManager.draws == 1 && SoundPlayManager.soundThread == Thread.currentThread()
                && c.data.drawFuture.isDone() && c.timer.liveCount() == 0, "draw sound executes once on client thread");

        Case shutdown = new Case();
        check(shutdown.shoot.shoot() == ShootResult.SUCCESS, "teardown shot scheduled");
        shutdown.timer.wakeOnWorker();
        int oldReset = InventoryEvent.resets;
        int oldCacheReset = CommonNetworkCacheEvent.resets;
        int oldKeeps = KeepingItemRenderer.INSTANCE.clears;
        long oldEpoch = ClientGunTime.epoch();
        DelayedTask.add(() -> { }, 1);
        ClientGunTimeLifecycle.onWorldCleared(shutdown.mc);
        check(ClientGunTimeLifecycle.isWorldEnding(shutdown.mc) && ClientGunTime.epoch() == oldEpoch + 1,
                "teardown marks old player and invalidates epoch");
        check(InventoryEvent.resets == oldReset + 1 && CommonNetworkCacheEvent.resets == oldCacheReset + 1
                        && KeepingItemRenderer.INSTANCE.clears == oldKeeps + 1 && DelayedTask.SUPPLIERS.isEmpty()
                        && LocalPlayerDataHolder.clientBaseTimestamp == -1,
                "world clear drops client caches, pending initialization, time base and kept item");
        shutdown.drain();
        check(shutdown.shots().isEmpty() && SoundPlayManager.fires == 0, "teardown cancels queued effects");
        ClientGunTimeLifecycle.reconcile(shutdown.mc); // simulate nested runTick before player is nulled
        int packetCount = ClientPacketDistributor.SENT.size();
        shutdown.draw.draw(ItemStack.EMPTY);
        check(shutdown.shoot.shoot() == ShootResult.COOL_DOWN && ClientPacketDistributor.SENT.size() == packetCount,
                "nested teardown tick cannot create new actions");
        ClientGunTimeLifecycle.onLoggingOut(new ClientPlayerNetworkEvent.LoggingOut(shutdown.player));
        check(ClientGunTime.epoch() == oldEpoch + 1 && InventoryEvent.resets == oldReset + 1, "duplicate logout is idempotent");
        Case next = new Case();
        check(!ClientGunTimeLifecycle.isWorldEnding(next.mc) && next.shoot.shoot() == ShootResult.SUCCESS,
                "new player starts a fresh session");
        next.wake();
        check(next.shots().size() == 1, "new session can fire");

        Case cloned = new Case();
        cloned.player.dead = true;
        cloned.pause(true);
        long cloneEpoch = ClientGunTime.epoch();
        int cacheBeforeClone = CommonNetworkCacheEvent.resets;
        ClientGunTimeLifecycle.onClone(new ClientPlayerNetworkEvent.Clone(cloned.player));
        check(ClientGunTime.epoch() == cloneEpoch + 1 && !ClientGunTime.shouldTick(), "clone invalidates without unpausing");
        check(CommonNetworkCacheEvent.resets == cacheBeforeClone, "respawn/dimension clone does not clear world pack cache");
    }

    private static void ammoCountsAndCache() {
        Case c = new Case();
        c.gun.inventory = true;
        c.gun.magazine = 7;
        c.ammo(1, 3, 0);
        c.ammo(2, 8, 1); // another gun's ammunition
        Box box = new Box(); box.amount = 5;
        ItemStack boxStack = new ItemStack(box); c.player.inventory.slots[3] = boxStack;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 8, "loose plus matching box, excluding other ammo");
        check(ClientAmmoCount.magazine(c.player, c.held, c.gun) == 8 && c.gun.magazine == 7,
                "read-only inventory magazine never mutates gun data");
        box.amount = Integer.MAX_VALUE;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 9999, "large box saturates without overflow");
        box.amount = -1;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 3, "negative count ignored");
        box.creative = true;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 9999, "creative box unlimited");
        box.creative = false;
        c.gun.dummy = true; c.gun.dummyCount = 4;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 4, "dummy amount replaces inventory");
        c.gun.dummyCount = -10;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 0, "negative dummy clamped");
        c.operator.needAmmo = false;
        check(ClientAmmoCount.get(c.player, c.held, c.gun) == 9999, "creative availability is independent of consume policy");
        c.operator.needAmmo = true; c.gun.dummy = false;

        c.data.cancelPendingActions();
        box.amount = 0;
        check(ClientAmmoCount.getCached(c.player, c.held, c.gun) == 3, "initial cache");
        c.player.inventory.slots[1] = ItemStack.EMPTY;
        c.player.inventory.setChanged();
        check(ClientAmmoCount.getCached(c.player, c.held, c.gun) == 0, "inventory version invalidates cache");
        c.held.components = 1;
        check(ClientAmmoCount.getCached(c.player, c.held, c.gun) == 8, "in-place gun identity invalidates cache");
        c.operator.needAmmo = false;
        check(ClientAmmoCount.getCached(c.player, c.held, c.gun) == 9999, "game mode invalidates cache");
        c.operator.needAmmo = true;
        check(ClientAmmoCount.getCached(c.player, c.held, c.gun) == 8, "game mode restore invalidates cache");
        c.player.inventory.slots[2] = ItemStack.EMPTY; // simulate mutation without setChanged
        check(ClientAmmoCount.getCached(c.player, c.held, c.gun) == 8, "unmarked mutation can be cached for at most 50ms");
        c.advance(50);
        check(ClientAmmoCount.getCached(c.player, c.held, c.gun) == 0, "TTL refreshes unmarked mutations");
        c.gun.inventory = false;
        check(ClientAmmoCount.magazine(c.player, c.held, c.gun) == 7, "ordinary guns still use stored magazine");
    }

    private static void localPresentation() {
        Case c = new Case();
        c.gun.inventory = true;
        c.gun.magazine = 7;
        c.gun.chamber = true;
        TimelessAPI.data.bolt = Bolt.CLOSED_BOLT;
        c.ammo(1, 5, 0);
        check(ClientAmmoCount.isLocalHeld(c.player, c.held.copy()), "identical first-person copy identifies held gun");
        check(ClientAmmoCount.magazine(c.player, c.held.copy(), c.gun) == 5, "copied sight sees local inventory");
        int checks = Ammo.checks;
        check(ClientAmmoCount.magazine(c.player, c.held.copy(), c.gun) == 5 && Ammo.checks == checks,
                "equivalent model copies share the inventory-count cache");
        ItemStack other = c.held.copy();
        other.components = 123;
        check(!ClientAmmoCount.isLocalHeld(c.player, other) && ClientAmmoCount.magazine(c.player, other, c.gun) == 7,
                "another gun never sees local inventory");
        check(PapiManager.getTextShow("%ammo_count%", c.held.copy(), c.player).equals("6"),
                "local scope copy uses inventory and chamber");
        check(PapiManager.getTextShow("%ammo_count%", other, c.player).equals("8"),
                "different held data falls back to its own magazine");
        check(PapiManager.getTextShow("%ammo_count%", c.held.copy()).equals("8"),
                "ownerless public PAPI does not infer inventory from a matching stack");
        LocalPlayer obsoletePlayer = c.player;
        c.mc.player = new LocalPlayer();
        check(ClientAmmoCount.magazine(obsoletePlayer, c.held, c.gun) == 7,
                "a stale LocalPlayer cannot borrow a new session's inventory");
        c.mc.player = c.player;
        c.gun.inventory = false;
        c.gun.magazine = Integer.MAX_VALUE;
        check(PapiManager.getTextShow("%ammo_count%", c.held).equals("2147483648"),
                "PAPI chamber addition cannot overflow");
        PapiManager.addPapi("ammo_count", stack -> "addon");
        check(PapiManager.getTextShow("%ammo_count%", c.held, c.player).equals("addon"),
                "custom PAPI registration still wins");
    }

    /**
     * 26.2 的受体契约是 {@code AmmoBoxSlotHandler extends ResourceHandler<ItemResource>}：
     * {@code size/getResource/getAmountAsInt/extract} 取代了 1.21.11 的
     * {@code getSlots/getStackInSlot/extractItem}。散弹的可扣量以一次
     * {@code extract(..., 1, ...)} 探测为准，所以这里按实际扣减返回。
     */
    private static final class Slots implements AmmoSourceRegistry.AmmoBoxSlotHandler {
        final ItemStack[] items;
        boolean allowQuery = true, allowCommit = true;
        Slots(ItemStack... items) { this.items = items; }
        @Override public int size() { return items.length; }
        @Override public net.neoforged.neoforge.transfer.item.ItemResource getResource(int slot) {
            return net.neoforged.neoforge.transfer.item.ItemResource.of(items[slot]);
        }
        @Override public int getAmountAsInt(int slot) { return items[slot].getCount(); }
        @Override public boolean canReplaceAmmoBox(int slot, ItemStack expected) {
            return allowQuery && ItemStack.matches(items[slot], expected);
        }
        @Override public boolean replaceAmmoBox(int slot, ItemStack expected, ItemStack replacement) {
            if (!allowCommit || !ItemStack.matches(items[slot], expected)) return false;
            items[slot] = replacement;
            return true;
        }
        @Override public int extract(int slot, net.neoforged.neoforge.transfer.item.ItemResource resource,
                                     int amount, net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            ItemStack item = items[slot];
            // 只认「与当前槽资源一致、且真抽得出来」的请求 —— 与 VanillaContainerWrapper 同语义。
            if (amount <= 0 || item.isEmpty() || !net.neoforged.neoforge.transfer.item.ItemResource.of(item).equals(resource)) {
                return 0;
            }
            // 真实语义：变更只在 transaction 提交时生效 —— hasAmmo 的探测事务从不提交，
            // 所以「查出有散弹」这件事本身绝不能扣掉散弹；扣减本身按本目录既有夹具的
            // 约定就地作用在原 stack 上（断言读的正是同一个对象）。
            int extracted = Math.min(amount, item.getCount());
            transaction.stage(() -> item.count -= extracted);
            return extracted;
        }
        @Override public int insert(int slot, net.neoforged.neoforge.transfer.item.ItemResource resource,
                                    int amount, net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return 0;
        }
    }

    /** Stores ammo in stack components, like the production accessor, not on the item singleton. */
    private static final class ComponentBox implements IAmmoBox {
        ItemStack forbidden;
        int writes;
        @Override public boolean isAmmoBoxOfGun(ItemStack gun, ItemStack box) { return true; }
        @Override public boolean isAllTypeCreative(ItemStack box) { return false; }
        @Override public boolean isCreative(ItemStack box) { return false; }
        @Override public int getAmmoCount(ItemStack box) { return box.components; }
        @Override public void setAmmoCount(ItemStack box, int count) {
            check(box != forbidden, "ItemUtil#getStack's returned stack must not be modified");
            box.components = count;
            writes++;
        }
        @Override public void setAmmoId(ItemStack box, Identifier id) {
            check(box != forbidden && id.equals(DefaultAssets.EMPTY_AMMO_ID), "clear id only on the copied stack");
            writes++;
        }
    }

    /** 可读、不可写的资源处理器：取不出东西，也没有弹药盒整格替换契约。 */
    private static final class ReadOnlySlots implements net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.item.ItemResource> {
        final ItemStack item;
        ReadOnlySlots(ItemStack item) { this.item = item; }
        @Override public int size() { return 1; }
        @Override public net.neoforged.neoforge.transfer.item.ItemResource getResource(int slot) {
            return net.neoforged.neoforge.transfer.item.ItemResource.of(item);
        }
        @Override public int getAmountAsInt(int slot) { return item.getCount(); }
        @Override public int extract(int slot, net.neoforged.neoforge.transfer.item.ItemResource resource,
                                     int amount, net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return 0;
        }
        @Override public int insert(int slot, net.neoforged.neoforge.transfer.item.ItemResource resource,
                                    int amount, net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return 0;
        }
    }

    /**
     * 只有 {@code insert}（= 1.21.11 的 setStackInSlot）却没有
     * {@link AmmoSourceRegistry.AmmoBoxSlotHandler} 契约的处理器：绝不能靠它替换弹药盒。
     */
    private static final class RejectingModifiable implements net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.item.ItemResource> {
        final ItemStack stack;
        int setCalls;
        RejectingModifiable(ItemStack stack) { this.stack = stack; }
        @Override public int size() { return 1; }
        @Override public net.neoforged.neoforge.transfer.item.ItemResource getResource(int slot) {
            return net.neoforged.neoforge.transfer.item.ItemResource.of(stack);
        }
        @Override public int getAmountAsInt(int slot) { return stack.getCount(); }
        @Override public int extract(int slot, net.neoforged.neoforge.transfer.item.ItemResource resource,
                                     int amount, net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return 0;
        }
        @Override public int insert(int slot, net.neoforged.neoforge.transfer.item.ItemResource resource,
                                    int amount, net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            setCalls++;
            throw new UnsupportedOperationException("handler does not permit foreign slot overrides");
        }
    }

    private static void ammoSourceSemantics() {
        Gun gun = new Gun();
        ItemStack held = new ItemStack(gun);
        Box empty = new Box();
        ItemStack emptyBox = new ItemStack(empty);
        check(!AmmoSourceRegistry.hasAmmo(new Slots(emptyBox), held), "empty box is not available ammo");
        empty.amount = -3;
        check(!AmmoSourceRegistry.hasAmmo(new Slots(emptyBox), held)
                        && AmmoSourceRegistry.consumeAmmo(new Slots(emptyBox), held, 3) == 0 && empty.writes == 0,
                "negative box cannot create ammo or mutate on consume");
        Box box = new Box(); box.amount = 3;
        ItemStack loose = new ItemStack(new Ammo(), 2);
        ItemStack other = new ItemStack(new Ammo(), 20); other.components = 1;
        Slots mixed = new Slots(loose, other, new ItemStack(box));
        check(AmmoSourceRegistry.hasAmmo(mixed, held), "matching ammunition detected");
        check(AmmoSourceRegistry.consumeAmmo(mixed, held, 4) == 4 && loose.count == 0
                        && other.count == 20 && box.amount == 1 && box.writes == 1,
                "matching loose ammo and finite box consumed in order");
        check(AmmoSourceRegistry.consumeAmmo(mixed, held, 4) == 1 && box.amount == 0
                        && box.ammoId.equals(DefaultAssets.EMPTY_AMMO_ID),
                "depleted box clears its ammo id");
        check(!AmmoSourceRegistry.hasAmmo(mixed, held), "depleted matching source is no longer available");
        Box creative = new Box(); creative.creative = true;
        Slots matching = new Slots(new ItemStack(creative));
        check(AmmoSourceRegistry.hasAmmo(matching, held) && AmmoSourceRegistry.consumeAmmo(matching, held, 30) == 30
                        && creative.writes == 0, "typed creative box provides unlimited ammo without mutation");
        matching.items[0].components = 1;
        check(!AmmoSourceRegistry.hasAmmo(matching, held), "typed creative box must still match ammo");
        creative.creative = false; creative.all = true;
        check(AmmoSourceRegistry.hasAmmo(matching, held) && AmmoSourceRegistry.consumeAmmo(matching, held, 30) == 30
                        && creative.writes == 0, "all-type creative box matches all guns without mutation");
        check(!AmmoSourceRegistry.hasAmmo(new Slots(new ItemStack(creative, 0)), held), "empty stack ignored");
        check(AmmoSourceRegistry.consumeAmmo(matching, held, 0) == 0, "non-positive request is a no-op");
        check(AmmoSourceRegistry.hasAmmo(new ReadOnlySlots(matching.items[0]), held)
                        && AmmoSourceRegistry.consumeAmmo(new ReadOnlySlots(matching.items[0]), held, 4) == 4,
                "read-only handlers may still expose inexhaustible creative boxes");

        ComponentBox componentBox = new ComponentBox();
        ItemStack original = new ItemStack(componentBox); original.components = 7;
        componentBox.forbidden = original;
        ReadOnlySlots readOnly = new ReadOnlySlots(original);
        check(!AmmoSourceRegistry.hasAmmo(readOnly, held) && AmmoSourceRegistry.consumeAmmo(readOnly, held, 4) == 0
                        && original.components == 7 && componentBox.writes == 0,
                "finite boxes in nonmodifiable handlers are never mutated or counted as consumable");
        RejectingModifiable rejecting = new RejectingModifiable(original);
        check(!AmmoSourceRegistry.hasAmmo(rejecting, held) && AmmoSourceRegistry.consumeAmmo(rejecting, held, 4) == 0
                        && rejecting.setCalls == 0 && original.components == 7,
                "a modifiable interface alone never authorizes foreign slot replacement");
        check(!AmmoSourceRegistry.hasAmmo(new ReadOnlySlots(new ItemStack(new Ammo(), 2)), held),
                "visible loose ammo which rejects simulated extraction is not consumable");
        Slots denied = new Slots(original);
        denied.allowQuery = false;
        check(!AmmoSourceRegistry.hasAmmo(denied, held) && AmmoSourceRegistry.consumeAmmo(denied, held, 4) == 0
                        && original.components == 7,
                "an explicit adapter can refuse access without mutation");
        denied.allowQuery = true;
        denied.allowCommit = false;
        check(AmmoSourceRegistry.hasAmmo(denied, held) && AmmoSourceRegistry.consumeAmmo(denied, held, 4) == 0
                        && original.components == 7 && denied.items[0] == original,
                "a refused commit cannot grant rounds or replace the original");
        componentBox.writes = 0;
        Slots modifiable = new Slots(original);
        check(AmmoSourceRegistry.hasAmmo(modifiable, held)
                        && AmmoSourceRegistry.consumeAmmo(modifiable, held, 4) == 4
                        && original.components == 7 && modifiable.items[0] != original
                        && modifiable.items[0].components == 3 && componentBox.writes == 1,
                "finite box components are changed on a copy and installed into the slot");
        componentBox.forbidden = modifiable.items[0];
        check(AmmoSourceRegistry.consumeAmmo(modifiable, held, 3) == 3
                        && modifiable.items[0].components == 0 && componentBox.writes == 3,
                "final component consumption also clears ammo id on the replacement");

        net.minecraft.world.entity.player.Player owner = new net.minecraft.world.entity.player.Player();
        ItemStack owned = new ItemStack(componentBox); owned.components = 5;
        componentBox.forbidden = owned;
        owner.inventory.setItem(0, owned);
        check(AmmoSourceRegistry.hasAmmo(owner, held) && AmmoSourceRegistry.consumeAmmo(owner, held, 2) == 2
                        && owned.components == 5 && owner.inventory.getItem(0).components == 3
                        && owner.inventory.version == 1,
                "player inventory replacement explicitly marks changed for synchronization and cached counts");
    }

    private static void sessionBoundary() {
        Case c = new Case();
        Object socket = new Object();
        record Listener(Object connection) { }
        Listener oldPlay = new Listener(socket);
        Listener newPlay = new Listener(socket);
        c.mc.connection = oldPlay;
        check(ClientPacketSession.accepts(c.mc.getConnection(), oldPlay, true, ClientGunTimeLifecycle.isWorldEnding(c.mc)),
                "active play listener accepted");
        ClientGunTimeLifecycle.onWorldCleared(c.mc);
        check(!ClientPacketSession.accepts(c.mc.getConnection(), oldPlay, true, ClientGunTimeLifecycle.isWorldEnding(c.mc)),
                "old play payload rejected during nested teardown tick");
        c.mc.player = null; c.mc.level = null; c.mc.connection = null;
        check(!ClientPacketSession.accepts(c.mc.getConnection(), oldPlay, true, ClientGunTimeLifecycle.isWorldEnding(c.mc)),
                "no play listener during configuration");
        c.mc.player = new LocalPlayer(); c.mc.level = new Object(); c.mc.connection = newPlay;
        // The new login installed the player, but no tick/reconcile has happened yet.
        check(!ClientPacketSession.accepts(c.mc.getConnection(), oldPlay, true, ClientGunTimeLifecycle.isWorldEnding(c.mc)),
                "old queued payload rejected even though the socket is reused");
        check(ClientPacketSession.accepts(c.mc.getConnection(), newPlay, true, ClientGunTimeLifecycle.isWorldEnding(c.mc)),
                "new play snapshot/timestamp accepted before first tick");
        check(!ClientPacketSession.accepts(c.mc.getConnection(), newPlay, false, false), "closed connection rejected");
        ClientGunTimeLifecycle.reconcile(c.mc);
        check(!ClientGunTimeLifecycle.isWorldEnding(c.mc), "new session reconciles without losing sync");
    }

    public static void main(String[] args) throws Exception {
        shotAndWireClock();
        burstAmmoAndHandshake();
        pauseAndStall();
        invalidation();
        drawAndLifecycle();
        ammoCountsAndCache();
        ammoSourceSemantics();
        localPresentation();
        sessionBoundary();
        customAmmoPrediction();
        System.out.println("Production client shooting, drawing, pause, lifecycle and ammo tests passed against stubs");
    }
}
