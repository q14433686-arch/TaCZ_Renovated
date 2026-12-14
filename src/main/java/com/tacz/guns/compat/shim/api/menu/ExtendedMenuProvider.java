package com.tacz.guns.compat.shim.api.menu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * 26.2/NeoForge 的「带额外数据的菜单提供者」适配层。
 *
 * <p>姊妹仓 Fabric 线的 {@code net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider} 由 Fabric
 * 自己把 {@code getScreenOpeningData} 写进网络缓冲并调用 {@code ExtendedMenuType}。
 * 本线没有这层 API：{@link net.neoforged.neoforge.common.extensions.IMenuTypeExtension}
 * 直接提供 {@code (id, inv, buf)} 构造器，方块实体的额外数据由菜单的
 * {@code STREAM_CODEC} 自己读。因此这里退化成 vanilla 的 {@link MenuProvider}，
 * 只保留同名方法让回填的方块族代码保持同构。</p>
 */
public interface ExtendedMenuProvider<D> extends MenuProvider {
    @Override
    Component getDisplayName();

    @Override
    AbstractContainerMenu createMenu(int id, Inventory inventory, Player player);
}
