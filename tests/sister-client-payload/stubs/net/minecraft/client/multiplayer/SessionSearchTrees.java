package net.minecraft.client.multiplayer;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;

/** 26.2 的索引入口带 registry provider 与「按 tab 的 key」。 */
public class SessionSearchTrees {
    public int tooltips, tags;
    public void updateCreativeTooltips(HolderLookup.Provider holders, List<ItemStack> stacks, Object key) { tooltips++; }
    public void updateCreativeTags(List<ItemStack> stacks, Object key) { tags++; }
}
