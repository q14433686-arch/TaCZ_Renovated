package com.tacz.guns.api.client.other;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * 用来在收物品时，让其保持一段时间渲染的接口
 */
public interface KeepingItemRenderer {
    /**
     * 物品保持渲染的时间
     *
     * @param itemStack 保持的物品
     * @param timeMs    时间，单位毫秒
     */
    void keep(ItemStack itemStack, long timeMs);

    /**
     * 获取当前主手正在渲染的物品
     */
    ItemStack getCurrentItem();

    /** Drop a session's put-away viewmodel when the client leaves its world. */
    default void clearKeptItem() {
    }

    /**
     * ItemInHandRenderer 通过 Mixin 的方式实现了此接口。
     *
     * @return 返回 ItemInHandRenderer 实例
     */
    static KeepingItemRenderer getRenderer() {
        return (KeepingItemRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer();
    }

    /**
     * {@link #getRenderer()} + {@link #getCurrentItem()} 的空安全组合。
     *
     * <p>绝大多数调用点只是想知道「这一帧该画哪把枪」，渲染器尚未就绪时
     * 答案就是「什么都不画」，用本方法即可。</p>
     *
     * @return 当前主手正在渲染的物品；渲染器尚未就绪时返回 {@link ItemStack#EMPTY}
     */
    static ItemStack getCurrentRenderItem() {
        KeepingItemRenderer renderer = getRenderer();
        return renderer == null ? ItemStack.EMPTY : renderer.getCurrentItem();
    }
}
