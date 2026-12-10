package com.tacz.guns.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 【Friends / Interact 抢键】26.2 里社交界面（Friends）与 TACZ 互动键默认都是 O。
 *
 * <p>原版先跑 {@code handleGlobalKeyPress}，Friends 一旦命中就打开社交界面，
 * 普通键盘回调根本没机会执行 —— 于是「对着弹药储罐按互动键」会变成「弹社交面板」。</p>
 *
 * <p>这里只做一件事：当互动键<b>在当前准星下真的可用</b>时，把 Friends 的这次匹配
 * 结果改成 false，让按键落到普通回调（{@code InputEvent.Key} → InteractKey）。
 * 屏幕、截图、全屏等其它全局快捷键完全不受影响（我们只改 Friends 的那一次匹配）。</p>
 */
@Mixin(Minecraft.class)
public abstract class MinecraftInteractKeyMixin {

    @ModifyExpressionValue(
            method = "handleGlobalKeyPress",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/KeyMapping;matches(Lcom/mojang/blaze3d/platform/InputConstants$Key;)Z"),
            slice = @org.spongepowered.asm.mixin.injection.Slice(
                    from = @At(value = "FIELD",
                            target = "Lnet/minecraft/client/Options;keyFriends:Lnet/minecraft/client/KeyMapping;")))
    private boolean tacz$preferTargetedInteract(boolean friends, InputConstants.Key key, boolean repeat) {
        return friends && !com.tacz.guns.client.input.InteractKey.hasWorldTarget(key);
    }
}
