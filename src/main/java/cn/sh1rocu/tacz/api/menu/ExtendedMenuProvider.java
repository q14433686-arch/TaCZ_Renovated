package cn.sh1rocu.tacz.api.menu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * 26.2 版「带额外数据的菜单提供者」。
 *
 * <p>对照姊妹仓 Fabric 线的 {@code net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider}：
 * Fabric 由 API 侧把 {@link #getScreenOpeningData} 写进 buf 再调用
 * {@link MenuType} 的构造器；本线（NeoForge）没有这层 API，因此沿用本仓
 * {@code GunSmithTableMenu} 已在使用的方式 —— 菜单自身持有 {@code (id, inv, buf)} 构造器，
 * 由 {@code IMenuTypeExtension.create} 注册。这里只保留 Fabric 侧的方法名，让回填的方块族
 * 代码保持同构。</p>
 *
 * @param <D> 打开屏幕时随包发送的额外数据
 */
public interface ExtendedMenuProvider<D> {
    /** 打开菜单时要写给客户端的数据。 */
    D getScreenOpeningData(net.minecraft.server.level.ServerPlayer player);

    /** 由 {@link #getScreenOpeningData} 得到的值写入网络缓冲。 */
    void writeScreenOpeningData(net.minecraft.server.level.ServerPlayer player, RegistryFriendlyByteBuf buf);

    /** 构造菜单实例。 */
    AbstractContainerMenu createMenu(int id, Inventory inventory, Player player);
}
