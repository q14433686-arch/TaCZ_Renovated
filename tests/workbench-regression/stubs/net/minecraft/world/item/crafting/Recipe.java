package net.minecraft.world.item.crafting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
public interface Recipe<T> {
    boolean matches(T input, Level level);
    boolean isSpecial();
    /**
     * 26.2 的签名是单参 {@code assemble(T)}：本仓 {@code GunSmithTableRecipe} 覆写的就是
     * 这个形状，而 CI 实编译报「没有覆盖抽象方法」，说明抽象方法已不再带
     * {@code HolderLookup.Provider}。替身跟着改，否则实装类永远编不过。
     */
    ItemStack assemble(T input);
    boolean showNotification();
    String group();
    RecipeSerializer<? extends Recipe<T>> getSerializer();
    RecipeType<? extends Recipe<T>> getType();
    PlacementInfo placementInfo();
    RecipeBookCategory recipeBookCategory();
}
