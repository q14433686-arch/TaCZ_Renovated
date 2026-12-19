package com.tacz.guns.config.client;
import com.tacz.guns.client.renderer.crosshair.CrosshairType;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class RenderConfig {
    public static final ModConfigSpec.EnumValue<CrosshairType> CROSSHAIR_TYPE = new ModConfigSpec.EnumValue<>(CrosshairType.CROSS_1);
}
