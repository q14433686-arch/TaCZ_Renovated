package com.tacz.guns.mixin.common;

import com.tacz.guns.api.entity.IMoveDistTracker;
import com.tacz.guns.entity.sync.core.DataHolderCapabilityProvider;
import com.tacz.guns.entity.sync.core.SyncedEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin implements IMoveDistTracker {
    @Unique
    private float tacz$moveDistO;
    @Unique
    private boolean tacz$moveDistInit;

    @Override
    public float tacz$getMoveDistO() {
        return this.tacz$moveDistInit ? this.tacz$moveDistO : ((Entity) (Object) this).moveDist;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void tacz$captureMoveDistO(CallbackInfo ci) {
        this.tacz$moveDistO = ((Entity) (Object) this).moveDist;
        this.tacz$moveDistInit = true;
    }

    /**
     * 同步实体状态的存档副本。
     *
     * <p>数据本体在 {@link DataHolderCapabilityProvider} 里（按实体弱引用挂载），这里只把它
     * 写进实体 NBT 的 {@code ForgeData} 段 —— 与上游同键，换到本线存档也能读。</p>
     */
    @Unique
    private CompoundTag tacz$persistentData;

    @Unique
    private CompoundTag tacz$getPersistentData() {
        if (this.tacz$persistentData == null) {
            this.tacz$persistentData = new CompoundTag();
        }
        return this.tacz$persistentData;
    }

    @Inject(method = "saveWithoutId",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;addAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueOutput;)V"))
    private void tacz$savePersistentData(ValueOutput output, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        DataHolderCapabilityProvider.maybeGet(self)
                .ifPresent(provider -> provider.writeToNbt(this.tacz$getPersistentData()));
        if (this.tacz$persistentData != null) {
            output.store("ForgeData", CompoundTag.CODEC, this.tacz$persistentData.copy());
        }
    }

    /**
     * 读回同步实体状态。
     *
     * <p>这里是<b>惰性创建</b>：只有真的存过 DataHolder 段才去碰
     * {@link DataHolderCapabilityProvider}（那是
     * {@code Collections.synchronizedMap(WeakHashMap)} 上的全局锁 + 弱引用清理）。
     * 绝大多数实体（尤其是刷怪笼每帧重建的 display entity）根本没有这段 NBT，
     * 因此完全不会碰那张 map —— 否则看向刷怪笼会因每帧一次全局锁争用而暴跌帧数。</p>
     */
    @Inject(method = "load",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V"))
    private void tacz$loadPersistentData(ValueInput input, CallbackInfo ci) {
        input.read("ForgeData", CompoundTag.CODEC).ifPresent(tag -> this.tacz$persistentData = tag);
        Entity self = (Entity) (Object) this;
        if (!SyncedEntityData.instance().hasSyncedDataKey(self.getClass())) {
            return;
        }
        CompoundTag persisted = this.tacz$persistentData;
        if (persisted == null || persisted.getListOrEmpty("DataHolder").isEmpty()) {
            return;
        }
        DataHolderCapabilityProvider.get(self).readFromNbt(persisted);
    }
}
