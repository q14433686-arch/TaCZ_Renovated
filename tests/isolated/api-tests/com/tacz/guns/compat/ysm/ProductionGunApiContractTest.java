package com.tacz.guns.compat.ysm;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/** Production interfaces and facade compiled together, with lower-level game dependencies replaced. */
class ProductionGunApiContractTest {
    private static final Identifier ID = new Identifier("tacz:api_fixture");

    private static IGun gun() {
        return (IGun) Proxy.newProxyInstance(IGun.class.getClassLoader(), new Class<?>[]{IGun.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getGunId" -> ID;
                    case "getFireMode" -> FireMode.SEMI;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void realNoOpImplementsUnloadAndKeepsNeutralState() {
        IGunOperator operator = IGunOperator.fromLivingEntity(new LivingEntity());
        assertNotNull(operator);
        assertDoesNotThrow(operator::unloadAmmo);
        assertEquals(0, operator.getSynShootCoolDown());
        assertEquals(0, operator.getSynMeleeCoolDown());
        assertEquals(0, operator.getSynDrawCoolDown());
        assertEquals(ReloadState.NOT_RELOADING_COUNTDOWN, operator.getSynReloadState().getCountDown());
        assertEquals(ShootResult.UNKNOWN_FAIL, operator.shoot(() -> 0f, () -> 0f));
        assertTrue(operator.getProcessedSprintStatus(true));
    }

    @SuppressWarnings("deprecation")
    @Test
    void realGunHelpersAndLegacyAliasesUseTheSameMainHand() {
        LivingEntity entity = new LivingEntity();
        assertNull(IGun.getIGunOrNull(null));
        assertFalse(IGun.mainHandHoldGun(entity));
        assertEquals(FireMode.UNKNOWN, IGun.getMainHandFireMode(entity));
        IGun actual = gun();
        entity.mainHand = new ItemStack(actual);
        assertSame(actual, IGun.getIGunOrNull(entity.mainHand));
        assertTrue(IGun.mainHandHoldGun(entity));
        assertTrue(IGun.mainhandHoldGun(entity));
        assertEquals(FireMode.SEMI, IGun.getMainHandFireMode(entity));
        assertEquals(FireMode.SEMI, IGun.getMainhandFireMode(entity));
    }

    @Test
    void realFacadeReadsProductionGunHelpers() {
        LivingEntity entity = new LivingEntity();
        entity.mainHand = new ItemStack(gun());
        TimelessAPI.INDICES.clear();
        TimelessAPI.INDICES.put(ID, new CommonGunIndex("pistol"));
        assertTrue(YsmCompat.isHoldingGun(entity));
        assertTrue(YsmCompat.isGunItem(entity.mainHand));
        assertEquals("tacz:api_fixture", YsmCompat.getGunId(entity));
        assertEquals("pistol", YsmCompat.getGunType(entity));
        assertEquals("SEMI", YsmCompat.getFireMode(entity));
    }

    @Test
    void realFacadeReadsProductionOperatorAndReloadState() {
        OperatorEntity entity = new OperatorEntity();
        assertSame(entity, IGunOperator.fromLivingEntity(entity));
        assertFalse(YsmCompat.isReloading(entity));
        entity.reload.setStateType(ReloadState.StateType.TACTICAL_RELOAD_FEEDING);
        entity.reload.setCountDown(10);
        entity.shoot = 1;
        entity.aim = 0.5f;
        entity.melee = 2;
        entity.draw = 3;
        assertTrue(YsmCompat.isFiring(entity));
        assertTrue(YsmCompat.isReloading(entity));
        assertTrue(YsmCompat.isAiming(entity));
        assertTrue(YsmCompat.isMelee(entity));
        assertTrue(YsmCompat.isDrawing(entity));
        entity.reload.setStateType(ReloadState.StateType.NOT_RELOADING);
        assertFalse(YsmCompat.isReloading(entity));
    }

    @Test
    void publicDescriptorsUsedByFacadeMatchProductionInterfaces() throws Exception {
        assertEquals(boolean.class, IGun.class.getMethod("mainHandHoldGun", LivingEntity.class).getReturnType());
        assertTrue(Modifier.isStatic(IGun.class.getMethod("mainHandHoldGun", LivingEntity.class).getModifiers()));
        assertEquals(FireMode.class, IGun.class.getMethod("getMainHandFireMode", LivingEntity.class).getReturnType());
        assertEquals(IGun.class, IGun.class.getMethod("getIGunOrNull", ItemStack.class).getReturnType());
        assertEquals(Identifier.class, IGun.class.getMethod("getGunId", ItemStack.class).getReturnType());
        assertEquals(FireMode.class, IGun.class.getMethod("getFireMode", ItemStack.class).getReturnType());
        assertEquals(ReloadState.class, IGunOperator.class.getMethod("getSynReloadState").getReturnType());
        assertEquals(void.class, IGunOperator.class.getMethod("unloadAmmo").getReturnType());
        assertEquals(long.class, IClientPlayerGunOperator.class.getMethod("getClientShootCoolDown").getReturnType());
        assertEquals(IClientPlayerGunOperator.class,
                IClientPlayerGunOperator.class.getMethod("fromLocalPlayer", LocalPlayer.class).getReturnType());
    }

    /** Minimal concrete implementation of the real operator interface for facade tests. */
    private static class OperatorEntity extends LivingEntity implements IGunOperator {
        long shoot, melee, draw;
        float aim;
        final ReloadState reload = new ReloadState();
        public long getSynShootCoolDown() { return shoot; }
        public long getSynMeleeCoolDown() { return melee; }
        public long getSynDrawCoolDown() { return draw; }
        public boolean getSynIsBolting() { return false; }
        public ReloadState getSynReloadState() { return reload; }
        public float getSynAimingProgress() { return aim; }
        public boolean getSynIsAiming() { return false; }
        public float getSynSprintTime() { return 0; }
        public void initialData() {}
        public void draw(Supplier<ItemStack> item) {}
        public void bolt() {}
        public void reload() {}
        public void unloadAmmo() {}
        public void cancelReload() {}
        public void fireSelect() {}
        public void zoom() {}
        public void melee() {}
        public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw) { return ShootResult.UNKNOWN_FAIL; }
        public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw, long timestamp) { return ShootResult.UNKNOWN_FAIL; }
        public boolean needCheckAmmo() { return false; }
        public boolean consumesAmmoOrNot() { return false; }
        public boolean getProcessedSprintStatus(boolean sprint) { return sprint; }
        public void aim(boolean value) {}
        public void crawl(boolean value) {}
        public void updateCacheProperty(AttachmentCacheProperty property) {}
        public AttachmentCacheProperty getCacheProperty() { return null; }
        public ShooterDataHolder getDataHolder() { return null; }
        public boolean nextBulletIsTracer(int interval) { return false; }
    }
}
