package com.tacz.guns.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class PreLoadConfig {
    public static ModConfigSpec spec;
    public static ModConfigSpec.BooleanValue override;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("gunpack");
        // 1.2.0 语义：关闭时会按版本/资源变化替换默认包；要重新生成就关掉本项并删除目录后重启。
        builder.comment("Enable to preserve local default gun pack edits.\n"
                + "When disabled, changes to the TACZ version or bundled resources trigger replacement at startup.\n"
                + "To regenerate, disable this option, delete <game directory>/tacz/tacz_default_gun, then restart.");
        override = builder.define("DefaultPackDebug", false);
        builder.pop();
        spec = builder.build();
    }
}
