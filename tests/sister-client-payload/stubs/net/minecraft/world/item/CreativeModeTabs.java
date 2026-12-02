package net.minecraft.world.item;

import java.util.List;

/** 夹具替身：26.2 用 {@code allTabs()} 过滤出带搜索栏的页签。 */
public class CreativeModeTabs {
    public static void tryRebuildTabContents(Object features, boolean permissions, Object registry) { }
    public static List<CreativeModeTab> allTabs() { return List.of(); }
    public static CreativeModeTabs searchTab() { return new CreativeModeTabs(); }
    public List<ItemStack> getDisplayItems() { return List.of(); }
}
