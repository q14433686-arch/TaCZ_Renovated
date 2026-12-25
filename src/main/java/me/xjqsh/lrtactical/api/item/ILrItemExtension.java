package me.xjqsh.lrtactical.api.item;

import com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * WP-LR2：替代 refab 垫片 {@code cn.sh1rocu.tacz.api.extension.IItem} 的 LR 本地接口。
 *
 * <p>{@link #getCustomRenderer()} 返回类型是客户端类——按本仓纪律这是"惰性解析安全型"：
 * 仅 {@code ModEntitiesRender.registerItemRenderers}（客户端启动链）调用，
 * dedicated 上该方法从不执行，参数/返回类型不触发类加载（与 tacz
 * GunSmithTableItem#getCustomRenderer 同模式，R1 专服 L2 实证）。
 *
 * <p>{@code tacz$onEntitySwing} 保留原有 LR 策略接口。四类 LR 物品通过 NeoForge 的
 * {@code IItemExtension#onEntitySwing(ItemStack, LivingEntity, InteractionHand)} 显式委托
 * 到该方法；不要求专用客户端类或 Fabric 的 LivingEntity mixin。
 */
public interface ILrItemExtension {
    default BuiltinItemRendererRegistry.DynamicItemRenderer getCustomRenderer() {
        return null;
    }

    default boolean tacz$onEntitySwing(ItemStack stack, LivingEntity entity) {
        return false;
    }
}
