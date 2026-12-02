package net.minecraft.world.item;

import java.util.List;

/** 夹具替身：搜索栏判定 + 展示列表。 */
public class CreativeModeTab {
    private final boolean searchBar;
    public CreativeModeTab() { this(false); }
    public CreativeModeTab(boolean searchBar) { this.searchBar = searchBar; }
    public boolean hasSearchBar() { return searchBar; }
    public List<ItemStack> getDisplayItems() { return List.of(); }
}
