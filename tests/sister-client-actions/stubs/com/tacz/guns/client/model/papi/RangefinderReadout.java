package com.tacz.guns.client.model.papi;

import com.tacz.guns.client.resource.pojo.display.gun.Rangefinder;
import net.minecraft.world.item.ItemStack;

/** 测试桩：与生产 RangefinderReadout#read 同签名；sister-client-actions 不跑世界测距。 */
public final class RangefinderReadout {
    private RangefinderReadout() {}

    public static String read(ItemStack stack, Rangefinder config) {
        return "";
    }
}