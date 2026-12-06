package com.tacz.guns.client.model.papi;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.resources.Identifier;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

public class AmmoCountPapi implements Function<ItemStack, String> {
    public static final String NAME = "ammo_count";

    @Override
    public String apply(ItemStack stack) {
        return applyForLocalView(stack, null);
    }

    /**
     * 【本线原有，勿在整份同步时删除】第一人称渲染器能拿到本地玩家，据此解析
     * 「这份弹药数是谁在看的」。公开的 {@link #apply(ItemStack)} 拿不到本地玩家，
     * 只能走通用路径；{@code PapiManager#getTextShow} 与本类同包，故用包级可见性。
     *
     * @param localOwner 当前第一人称渲染的本地玩家；为 {@code null} 时退回通用路径
     */
    String applyForLocalView(ItemStack stack, @Nullable LocalPlayer localOwner) {
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun != null) {
            Identifier gunId = iGun.getGunId(stack);
            ClientGunIndex gunIndex = TimelessAPI.getClientGunIndex(gunId).orElse(null);
            if (gunIndex == null) {
                return "";
            }
            var data = gunIndex.getGunData();
            if (data == null) return "";
            var player = localOwner != null ? localOwner : net.minecraft.client.Minecraft.getInstance().player;
            int ammoCount = iGun.useInventoryAmmo(stack) && player != null && player.getMainHandItem() == stack
                    ? com.tacz.guns.client.gameplay.ClientAmmoCount.getCached(player, stack, iGun)
                    : iGun.getCurrentAmmoCount(stack);
            ammoCount += iGun.hasBulletInBarrel(stack) && data.getBolt() != Bolt.OPEN_BOLT ? 1 : 0;
            return "" + ammoCount;
        }
        return "";
    }
}
