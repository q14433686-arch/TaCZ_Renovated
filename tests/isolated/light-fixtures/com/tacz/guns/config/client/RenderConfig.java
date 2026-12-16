package com.tacz.guns.config.client;
public class RenderConfig { public static final Setting MUZZLE_SURFACE_LIGHT=new Setting(true),EXPLOSION_SURFACE_LIGHT=new Setting(true),DEBUG_DISABLE_MUZZLE_FLASH=new Setting(false); public static final IntSetting TARGET_RENDER_DISTANCE=new IntSetting();
 public static class Setting { public boolean value; public Setting(boolean v){value=v;} public Boolean get(){return value;} } public static class IntSetting { public int get(){return 64;} }
}
