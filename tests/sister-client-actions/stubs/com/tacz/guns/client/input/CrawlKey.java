package com.tacz.guns.client.input;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
public final class CrawlKey {
 public static final KeyMapping CRAWL_KEY = new KeyMapping("key.tacz.stub", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), null);
 public static void releaseIfNotHeld(){}
 public static boolean onCrawlControllerPress(boolean isPress){ return false; }
}
