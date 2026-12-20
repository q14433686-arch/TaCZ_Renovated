package com.tacz.guns.compat.jei;

import com.tacz.guns.crafting.GunSmithTableRecipe;
import com.tacz.guns.inventory.GunSmithTableMenu;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** JEI 30（26.2 线）的配方转移处理器：只走旧版 transferRecipe 入口，与 26.3 线的 JEI 31 双入口版本语义一致。 */
record GunSmithTableTransferHandler(IRecipeType<GunSmithTableRecipe> type, IRecipeTransferHandlerHelper helper)
        implements IRecipeTransferHandler<GunSmithTableMenu, GunSmithTableRecipe> {
    @Override public Class<GunSmithTableMenu> getContainerClass() { return GunSmithTableMenu.class; }
    @Override public Optional<MenuType<GunSmithTableMenu>> getMenuType() { return Optional.of(GunSmithTableMenu.TYPE); }
    @Override public IRecipeType<GunSmithTableRecipe> getRecipeType() { return type; }

    @Override public @Nullable IRecipeTransferError transferRecipe(GunSmithTableMenu menu, GunSmithTableRecipe recipe,
            IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
        if (menu.selectFromViewer(recipe.getId(), doTransfer)) return null;
        return helper.createUserErrorWithTooltip(Component.translatable("jei.tacz.gun_smith_table.recipe_unavailable"));
    }
}