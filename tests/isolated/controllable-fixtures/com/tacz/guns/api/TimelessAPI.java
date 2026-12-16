package com.tacz.guns.api;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.resource.pojo.display.gun.ControllableData;
import net.minecraft.world.item.ItemStack;
import java.util.*;
public final class TimelessAPI {
    public static Display display;
    public static Optional<Display> getGunDisplay(ItemStack stack) { return Optional.ofNullable(display); }
    public static final class Display {
        public final EnumMap<FireMode, ControllableData> values = new EnumMap<>(FireMode.class);
        public EnumMap<FireMode, ControllableData> getControllableData() { return values; }
    }
}
