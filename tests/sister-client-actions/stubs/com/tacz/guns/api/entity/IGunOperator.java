package com.tacz.guns.api.entity;
import net.minecraft.client.player.LocalPlayer;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
public interface IGunOperator {
    static IGunOperator fromLivingEntity(LocalPlayer player) { return player.operator; }
    long getSynShootCoolDown();
    ReloadState getSynReloadState();
    long getSynDrawCoolDown();
    boolean getSynIsBolting();
    long getSynMeleeCoolDown();
    float getSynSprintTime();
    default boolean getSynIsAiming() { return false; }
    default float getSynAimingProgress() { return 0; }
    boolean consumesAmmoOrNot();
    boolean needCheckAmmo();
    AttachmentCacheProperty getCacheProperty();
    default void initialData() { }
}
