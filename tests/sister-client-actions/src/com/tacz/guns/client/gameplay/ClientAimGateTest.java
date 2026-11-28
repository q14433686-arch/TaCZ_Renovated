package com.tacz.guns.client.gameplay;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.network.message.ClientMessagePlayerAim;
import com.tacz.guns.network.message.ClientMessagePlayerBoltGun;
import com.tacz.guns.network.message.ClientMessagePlayerReloadGun;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.time.ClientGunTime;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

/** Production local aim/reload/bolt methods against loader and game doubles. */
public final class ClientAimGateTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static final class Operator implements IGunOperator {
        final ReloadState reload = new ReloadState();
        boolean bolting;
        public long getSynShootCoolDown() { return 0; }
        public ReloadState getSynReloadState() { return reload; }
        public long getSynDrawCoolDown() { return 0; }
        public boolean getSynIsBolting() { return bolting; }
        public long getSynMeleeCoolDown() { return 0; }
        public float getSynSprintTime() { return 0; }
        public boolean consumesAmmoOrNot() { return true; }
        public boolean needCheckAmmo() { return true; }
        public AttachmentCacheProperty getCacheProperty() { return null; }
    }
    private static final class Gun extends AbstractGunItem {
        boolean chamber, canReload = true;
        public Identifier getGunId(ItemStack stack) { return new Identifier("test:gun"); }
        public Identifier getGunDisplayId(ItemStack stack) { return new Identifier("test:display"); }
        public FireMode getFireMode(ItemStack stack) { return FireMode.SEMI; }
        public boolean hasBulletInBarrel(ItemStack stack) { return chamber; }
        public boolean useInventoryAmmo(ItemStack stack) { return false; }
        public boolean useDummyAmmo(ItemStack stack) { return false; }
        public int getDummyAmmoAmount(ItemStack stack) { return 0; }
        public boolean hasInventoryAmmo(LocalPlayer player, ItemStack stack, boolean check) { return true; }
        public int getCurrentAmmoCount(ItemStack stack) { return 10; }
        public boolean isOverheatLocked(ItemStack stack) { return false; }
        public boolean canReload(LocalPlayer player, ItemStack stack) { return canReload; }
    }
    private static final class Case {
        final LocalPlayer player = new LocalPlayer();
        final Operator operator = new Operator();
        final Gun gun = new Gun();
        final LocalPlayerDataHolder data = new LocalPlayerDataHolder(player, new ManualScheduler());
        final LocalPlayerAim aim = new LocalPlayerAim(data, player);
        final LocalPlayerReload reload = new LocalPlayerReload(data, player);
        final LocalPlayerBolt bolt = new LocalPlayerBolt(data, player);
        Case() {
            player.operator = operator;
            player.data = data;
            player.inventory.slots[0] = new ItemStack(gun);
            TimelessAPI.data = new GunData();
            TimelessAPI.noDisplay = false;
            ClientGunTime.now = 1_000_000;
            ClientGunTime.paused = false;
            ClientPacketDistributor.SENT.clear();
            NeoForge.EVENT_BUS.cancelReload = false;
        }
    }
    public static void main(String[] args) {
        Case legacy = new Case();
        legacy.operator.reload.reloading = true;
        legacy.operator.bolting = true;
        legacy.aim.aim(true);
        check(legacy.data.clientIsAiming, "absent flags preserve legacy aiming");

        Case reload = new Case();
        TimelessAPI.data.forceReload = true;
        reload.aim.aim(true);
        ClientPacketDistributor.SENT.clear();
        reload.reload.reload();
        check(reload.data.clientReloadStarting && reload.data.clientStateLock && !reload.data.clientIsAiming,
                "accepted reload predicts the block and exits aim immediately");
        check(ClientPacketDistributor.SENT.size() == 2
                        && ClientPacketDistributor.SENT.get(0) instanceof ClientMessagePlayerReloadGun
                        && ClientPacketDistributor.SENT.get(1) instanceof ClientMessagePlayerAim a && !a.isAim(),
                "reload and exit-aim packets retain their order");
        reload.aim.aim(true);
        check(!reload.data.clientIsAiming && ClientPacketDistributor.SENT.size() == 2,
                "held aim cannot bypass pending reload or spam true packets");
        ClientGunTime.setPaused(true);
        ClientGunTime.advance(5_000);
        reload.data.tickStateLock();
        check(reload.data.clientReloadStarting, "pending reload timeout freezes while paused");
        ClientGunTime.setPaused(false);
        ClientGunTime.advance(100);
        reload.operator.reload.reloading = true;
        reload.data.tickStateLock();
        check(!reload.data.clientReloadStarting && reload.data.clientStateLock,
                "server acknowledgement replaces prediction without opening reload lock");
        reload.aim.aim(true);
        check(!reload.data.clientIsAiming, "synced reload still blocks aiming");
        reload.operator.reload.reloading = false;
        reload.data.tickStateLock();
        reload.aim.aim(true);
        check(reload.data.clientIsAiming && !reload.data.clientStateLock, "aim resumes after reload ends");

        Case rejected = new Case();
        TimelessAPI.data.forceReload = true;
        rejected.aim.aim(true);
        ClientPacketDistributor.SENT.clear();
        rejected.reload.reload();
        ClientGunTime.advance(251);
        rejected.data.tickStateLock();
        check(!rejected.data.clientReloadStarting && !rejected.data.clientStateLock,
                "an unacknowledged reload uses the existing timeout rather than blocking aim forever");
        rejected.aim.aim(true);
        check(rejected.data.clientIsAiming, "aim available after rejected reload times out");

        Case cancelled = new Case();
        TimelessAPI.data.forceReload = true;
        cancelled.aim.aim(true);
        cancelled.data.chargeProgress = 0.5f;
        ClientPacketDistributor.SENT.clear();
        NeoForge.EVENT_BUS.cancelReload = true;
        cancelled.reload.reload();
        check(cancelled.data.clientIsAiming && !cancelled.data.clientStateLock && !cancelled.data.clientReloadStarting
                        && cancelled.data.chargeProgress == 0.5f && ClientPacketDistributor.SENT.isEmpty(),
                "cancelled NeoForge reload event leaves local state and wire untouched");
        NeoForge.EVENT_BUS.cancelReload = false;

        Case bolt = new Case();
        TimelessAPI.data.forceBolt = true;
        TimelessAPI.data.bolt = Bolt.MANUAL_ACTION;
        bolt.aim.aim(true);
        ClientPacketDistributor.SENT.clear();
        bolt.bolt.bolt();
        check(bolt.data.isBolting && !bolt.data.clientIsAiming
                        && ClientPacketDistributor.SENT.get(0) instanceof ClientMessagePlayerBoltGun
                        && ClientPacketDistributor.SENT.get(1) instanceof ClientMessagePlayerAim a && !a.isAim(),
                "accepted manual bolt exits aim on the client");
        bolt.aim.aim(true);
        check(!bolt.data.clientIsAiming && ClientPacketDistributor.SENT.size() == 2,
                "locally predicted bolt blocks aim before server sync");
        bolt.gun.chamber = true;
        bolt.bolt.tickAutoBolt();
        check(!bolt.data.isBolting, "chamber sync completes local bolt prediction");
        bolt.operator.bolting = true;
        bolt.aim.aim(true);
        check(!bolt.data.clientIsAiming, "server bolt state continues to block");
        bolt.operator.bolting = false;
        bolt.aim.aim(true);
        check(bolt.data.clientIsAiming, "aim resumes after bolt completes");

        Case rejectedBolt = new Case();
        TimelessAPI.data.forceBolt = true;
        TimelessAPI.data.bolt = Bolt.MANUAL_ACTION;
        rejectedBolt.aim.aim(true);
        rejectedBolt.bolt.bolt();
        ClientGunTime.advance(251);
        rejectedBolt.data.tickStateLock();
        check(!rejectedBolt.data.clientBoltStarting && rejectedBolt.data.isBolting,
                "unacknowledged bolt expires prediction without re-enabling auto-bolt spam");
        rejectedBolt.aim.aim(true);
        check(rejectedBolt.data.clientIsAiming, "rejected bolt cannot close the aim gate indefinitely");
        rejectedBolt.operator.bolting = true;
        rejectedBolt.aim.aim(true);
        check(!rejectedBolt.data.clientIsAiming, "a late authoritative bolt state still blocks aim");
        rejectedBolt.data.clientReloadStarting = true;
        rejectedBolt.data.clientBoltStarting = true;
        rejectedBolt.data.reset();
        check(!rejectedBolt.data.clientReloadStarting && !rejectedBolt.data.clientBoltStarting,
                "player reset drops pending action predictions");
        System.out.println("Production client aim, reload and bolt gates passed against stubs");
    }
}
