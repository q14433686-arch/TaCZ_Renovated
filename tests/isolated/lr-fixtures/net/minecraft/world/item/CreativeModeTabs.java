package net.minecraft.world.item;
import java.util.*;
import me.xjqsh.lrtactical.resource.CommonAssetsManager;
public final class CreativeModeTabs {
 public static final List<Boolean> PERMISSIONS=new ArrayList<>();
 public static void tryRebuildTabContents(Object features, boolean permissions, Object registries) {
  PERMISSIONS.add(permissions); CommonAssetsManager.EVENTS.add("rebuild:"+permissions);
 }
}
