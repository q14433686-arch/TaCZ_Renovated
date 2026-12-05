package com.tacz.guns.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class PreLoadConfig {
    public static ModConfigSpec spec;
    public static ModConfigSpec.BooleanValue override;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("gunpack");
        builder.comment("Enable to preserve local default gun pack edits.\nWhen disabled, changes to the TACZ version or bundled resources trigger replacement at startup.\nTo regenerate, disable this option, delete <game directory>/tacz/tacz_default_gun, then restart.");
        override = builder.define("DefaultPackDebug", false);
        builder.pop();
        spec = builder.build();
    }
}
