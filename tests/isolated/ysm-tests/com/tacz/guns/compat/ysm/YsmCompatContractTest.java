package com.tacz.guns.compat.ysm;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.model.functional.MuzzleFlashRender;
import com.tacz.guns.client.model.functional.ShellRender;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Real facade against isolated API fixtures; does not load YSM, Minecraft or a mixin. */
class YsmCompatContractTest {
    private static final Identifier ID = new Identifier("tacz:fixture");
    private static final ItemStack GUN = new ItemStack(new TestGun());

    private static class TestGun implements IGun {
        public Identifier getGunId(ItemStack stack) { return ID; }
        public FireMode getFireMode(ItemStack stack) { return FireMode.SEMI; }
    }
    private static class OperatorEntity extends LivingEntity implements IGunOperator {
        long shoot, reload, melee, draw;
        float aim;
        public long getSynShootCoolDown() { return shoot; }
        public float getSynAimingProgress() { return aim; }
        public ReloadState getSynReloadState() { return new ReloadState(reload); }
        public long getSynMeleeCoolDown() { return melee; }
        public long getSynDrawCoolDown() { return draw; }
    }
    private static class OperatorPlayer extends LocalPlayer implements IGunOperator, IClientPlayerGunOperator {
        long shoot, clientShoot;
        public long getSynShootCoolDown() { return shoot; }
        public long getClientShootCoolDown() { return clientShoot; }
        public float getSynAimingProgress() { return 0; }
        public ReloadState getSynReloadState() { return new ReloadState(0); }
        public long getSynMeleeCoolDown() { return 0; }
        public long getSynDrawCoolDown() { return 0; }
    }

    @BeforeEach
    void reset() {
        ModList.loaded = false;
        RenderConfig.YSM_COMPAT = new RenderConfig.BooleanValue(true);
        TimelessAPI.INDICES.clear();
        YsmCompat.clearExternalGunRender();
        YsmCompat.endSelfFlashPass();
    }

    @Test
    void handshakeRequiresExternalFlagModAndEnabledConfig() {
        assertFalse(YsmCompat.isExternalGunRenderActive());
        YsmCompat.setExternalGunRender(true);
        assertFalse(YsmCompat.isExternalGunRenderActive());
        ModList.loaded = true;
        assertTrue(YsmCompat.isExternalGunRenderActive());
        RenderConfig.YSM_COMPAT = new RenderConfig.BooleanValue(false);
        assertFalse(YsmCompat.isExternalGunRenderActive());
        RenderConfig.YSM_COMPAT = null;
        assertTrue(YsmCompat.isExternalGunRenderActive()); // inherited early-init default
        YsmCompat.clearExternalGunRender();
        assertFalse(YsmCompat.isExternalGunRenderActive());
    }

    @Test
    void explicitReleaseDoesNotSurviveTheNextHandshake() {
        ModList.loaded = true;
        YsmCompat.setExternalGunRender(true);
        assertTrue(YsmCompat.isExternalGunRenderActive());
        YsmCompat.setExternalGunRender(false);
        assertFalse(YsmCompat.isExternalGunRenderActive());
        YsmCompat.setExternalGunRender(true);
        YsmCompat.clearExternalGunRender();
        assertFalse(YsmCompat.isExternalGunRenderActive());
    }

    @Test
    void pairedSelfFlashMethodsSetAndClearBothFlags() {
        YsmCompat.beginSelfFlashPass();
        assertTrue(MuzzleFlashRender.isSelf);
        assertTrue(ShellRender.isSelf);
        YsmCompat.endSelfFlashPass();
        assertFalse(MuzzleFlashRender.isSelf);
        assertFalse(ShellRender.isSelf);
    }

    @Test
    void nullAndEntitiesWithoutOperatorsReturnNeutralValues() {
        LivingEntity none = null;
        LivingEntity npc = new LivingEntity();
        assertFalse(YsmCompat.isHoldingGun(none));
        assertFalse(YsmCompat.isGunItem(null));
        assertEquals("", YsmCompat.getGunId(none));
        assertEquals("", YsmCompat.getGunType(none));
        assertEquals("", YsmCompat.getFireMode(none));
        assertFalse(YsmCompat.isFiring(npc));
        assertFalse(YsmCompat.isAiming(npc));
        assertFalse(YsmCompat.isReloading(npc));
        assertFalse(YsmCompat.isMelee(npc));
        assertFalse(YsmCompat.isDrawing(npc));
    }

    @Test
    void gunIdTypeAndFireModeUseMainHandAndAvailableIndex() {
        LivingEntity entity = new LivingEntity();
        entity.mainHand = GUN;
        assertTrue(YsmCompat.isHoldingGun(entity));
        assertTrue(YsmCompat.isGunItem(GUN));
        assertEquals("tacz:fixture", YsmCompat.getGunId(entity));
        assertEquals("", YsmCompat.getGunType(entity));
        TimelessAPI.INDICES.put(ID, new CommonGunIndex("pistol"));
        assertEquals("pistol", YsmCompat.getGunType(entity));
        assertEquals("SEMI", YsmCompat.getFireMode(entity));
        entity.mainHand = new ItemStack(new Object());
        assertFalse(YsmCompat.isHoldingGun(entity));
        assertEquals("", YsmCompat.getGunId(entity));
        assertEquals("", YsmCompat.getFireMode(entity));
    }

    @Test
    void synchronizedSignalsArePositiveOnly() {
        OperatorEntity entity = new OperatorEntity();
        entity.shoot = 1; entity.reload = 2; entity.melee = 3; entity.draw = 4; entity.aim = .2f;
        assertTrue(YsmCompat.isFiring(entity));
        assertTrue(YsmCompat.isAiming(entity));
        assertTrue(YsmCompat.isReloading(entity));
        assertTrue(YsmCompat.isMelee(entity));
        assertTrue(YsmCompat.isDrawing(entity));
        entity.shoot = -1; entity.reload = 0; entity.melee = -2; entity.draw = 0; entity.aim = 0;
        assertFalse(YsmCompat.isFiring(entity));
        assertFalse(YsmCompat.isAiming(entity));
        assertFalse(YsmCompat.isReloading(entity));
        assertFalse(YsmCompat.isMelee(entity));
        assertFalse(YsmCompat.isDrawing(entity));
    }

    @Test
    void localShootCooldownCanMakeFiringTrueBeforeSyncedState() {
        OperatorPlayer player = new OperatorPlayer();
        player.shoot = 0; player.clientShoot = 5;
        assertTrue(YsmCompat.isFiring(player));
        player.shoot = 5; player.clientShoot = 0;
        assertTrue(YsmCompat.isFiring(player));
        player.shoot = 0;
        assertFalse(YsmCompat.isFiring(player));
    }

    @Test
    void malformedReloadStateReturnsNeutralRatherThanThrowing() {
        OperatorEntity entity = new OperatorEntity() {
            @Override public ReloadState getSynReloadState() { return null; }
        };
        assertFalse(YsmCompat.isReloading(entity));
    }

    @Test
    void firstPersonDiagnosticReadsCameraType() {
        Minecraft client = new Minecraft();
        assertFalse(YsmCompat.isFirstPerson(client));
        client.options.camera.firstPerson = true;
        assertTrue(YsmCompat.isFirstPerson(client));
    }
}
