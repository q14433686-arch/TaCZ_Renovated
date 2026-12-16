package com.tacz.guns.mixin.common;

import com.tacz.guns.api.entity.IMoveDistTracker;
import com.tacz.guns.entity.sync.core.DataHolderPersistence;
import com.tacz.guns.event.TravelToDimensionEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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

    // NeoForge reads native attachments earlier in Entity#load. Only import the sister
    // Fabric format if no native synced-data attachment was present.
    @Inject(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V"))
    private void tacz$loadLegacySyncedData(ValueInput input, CallbackInfo ci) {
        DataHolderPersistence.loadLegacy((Entity) (Object) this, input);
    }

    @Inject(method = "teleportCrossDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/world/entity/Entity;", at = @At("RETURN"))
    private void tacz$afterMobDimensionTravel(ServerLevel oldLevel, ServerLevel newLevel, TeleportTransition transition, CallbackInfoReturnable<Entity> cir) {
        TravelToDimensionEvent.onMobDimensionChange(cir.getReturnValue());
    }
}
