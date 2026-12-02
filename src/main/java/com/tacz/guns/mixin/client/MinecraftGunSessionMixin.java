package com.tacz.guns.mixin.client;

import com.tacz.guns.client.event.ClientGunTimeLifecycle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cancel before teardown can drain queued client tasks; LoggingOut alone fires too late. */
@Mixin(Minecraft.class)
public abstract class MinecraftGunSessionMixin {
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void tacz$beforeDisconnect(Screen screen, boolean transferring, boolean stopSounds, CallbackInfo ci) {
        ClientGunTimeLifecycle.onWorldCleared((Minecraft) (Object) this);
    }

    @Inject(method = "clearClientLevel(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    private void tacz$beforeClearClientLevel(Screen screen, CallbackInfo ci) {
        ClientGunTimeLifecycle.onWorldCleared((Minecraft) (Object) this);
    }
}
