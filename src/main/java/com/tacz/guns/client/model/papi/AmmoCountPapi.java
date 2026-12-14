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

    String applyForLocalView(ItemStack stack, @Nullable LocalPlayer player) {
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun != null) {
            Identifier gunId = iGun.getGunId(stack);
            ClientGunIndex gunIndex = TimelessAPI.getClientGunIndex(gunId).orElse(null);
            if (gunIndex == null) {
                return "";
            }
            int magazine = player == null ? iGun.getCurrentAmmoCount(stack) : ClientAmmoCount.magazine(player, stack, iGun);
            int chamber = iGun.hasBulletInBarrel(stack) && gunIndex.getGunData().getBolt() != Bolt.OPEN_BOLT ? 1 : 0;
            return Long.toString((long) Math.max(0, magazine) + chamber);
        }
        return "";
    }
}
