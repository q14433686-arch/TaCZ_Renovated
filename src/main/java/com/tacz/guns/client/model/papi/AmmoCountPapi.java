package com.tacz.guns.client.model.papi;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gameplay.ClientAmmoCount;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.function.Function;

public class AmmoCountPapi implements Function<ItemStack, String> {
    public static final String NAME = "ammo_count";

    @Override
    public String apply(ItemStack stack) {
        // Public callers may pass a remote, world or arbitrary stack with no owner.
        return applyForLocalView(stack, null);
    }

    /**
     * 本线原有语义（26.3 的 {@code apply} 会去猜「Minecraft.getInstance().player 手上是不是同一个对象」，
     * 那不成立：第一人称渲染拿到的常是<b>复制过的</b> stack，身份比较必然落空，于是永远读成模型里的
     * 弹匣数。本线改成「由调用方告诉我它是谁」，并且用 {@link ClientAmmoCount#magazine} 做
     * 组件相等 + 本地持有的判定）。
     *
     * @param localOwner 当前第一人称渲染的本地玩家；为 {@code null} 时退回通用路径（不猜归属）
     */
    String applyForLocalView(ItemStack stack, @Nullable LocalPlayer localOwner) {
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun != null) {
            Identifier gunId = iGun.getGunId(stack);
            ClientGunIndex gunIndex = TimelessAPI.getClientGunIndex(gunId).orElse(null);
            if (gunIndex == null) {
                return "";
            }
            int magazine = localOwner == null
                    ? iGun.getCurrentAmmoCount(stack)
                    : ClientAmmoCount.magazine(localOwner, stack, iGun);
            int chamber = iGun.hasBulletInBarrel(stack) && gunIndex.getGunData().getBolt() != Bolt.OPEN_BOLT ? 1 : 0;
            // 26.3 用 int 相加，满弹匣 + 膛内一发会溢出成负数；先升宽再相加。
            return Long.toString((long) Math.max(0, magazine) + chamber);
        }
        return "";
    }
}
