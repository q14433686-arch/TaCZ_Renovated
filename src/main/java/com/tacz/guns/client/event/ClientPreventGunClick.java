package com.tacz.guns.client.event;

import net.neoforged.neoforge.client.event.InputEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.input.InteractKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class ClientPreventGunClick {
    public static void onClickInput(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        // 当交互键按下时，允许交互。
        // 另外两种情形也必须放行，否则「交互键 = 使用键」（默认都是 O）的玩家永远打不开箱子/门：
        //  · isDispatchingUse()：这次 use 是本模组交互键主动派发的；
        //  · sharesUseBinding(...)：交互键与使用键同绑一键，原版已经在处理这次点击了。
        if (InteractKey.INTERACT_KEY.isDown() || event.isUseItem()
                && (InteractKey.isDispatchingUse() || InteractKey.sharesUseBinding(event.getKeyMapping()))) {
            return;
        }
        // 只要主手有枪，那么禁止交互
        ItemStack itemInHand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (itemInHand.getItem() instanceof IGun) {
            // 展示框可以交互
            HitResult hitResult = Minecraft.getInstance().hitResult;
            if (hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() instanceof ItemFrame) {
                return;
            }
            // 这个设置为 false 就能阻止客户端粒子的生成
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }
}
