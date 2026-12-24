package com.tacz.guns.client.init;

import com.tacz.guns.client.renderer.item.AmmoBoxStatueProperty;
import com.tacz.guns.client.renderer.item.TaczDynamicItemModel;
import me.xjqsh.lrtactical.client.renderer.item.HasCustomDisplayProperty;
import me.xjqsh.lrtactical.client.renderer.item.LrDynamicItemModel;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * 客户端物品模型类型 / 选择属性 / 条件属性的注册（NeoForge 26.4）。
 *
 * <p>26.4 移除了 RegisterItemModelsEvent、RegisterSelectItemModelPropertyEvent、
 * RegisterConditionalItemModelPropertyEvent。这些注册表在 {@link RegisterEvent} 的解冻窗口内
 * 写入即可，且必须早于客户端物品 JSON 解码——与姊妹线 26.4 的注册时机一致。
 *
 * <p>覆盖的类型：tacz:dynamic_item、lrtactical:dynamic_item（物品模型）；
 * tacz:ammo_statue（选择属性）；lrtactical:has_custom_display（条件属性）。
 */
public final class ClientItemModelTypes {
    private ClientItemModelTypes() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterEvent.class, ClientItemModelTypes::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        var registry = event.getRegistry();
        if (registry == BuiltInClientRegistries.ITEM_MODEL_TYPE) {
            Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE,
                    TaczDynamicItemModel.TYPE_ID, TaczDynamicItemModel.Unbaked.MAP_CODEC);
            Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE,
                    LrDynamicItemModel.TYPE_ID, LrDynamicItemModel.Unbaked.MAP_CODEC);
        } else if (registry == BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE) {
            Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE,
                    AmmoBoxStatueProperty.ID, AmmoBoxStatueProperty.TYPE);
        } else if (registry == BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE) {
            Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE,
                    HasCustomDisplayProperty.ID, HasCustomDisplayProperty.MAP_CODEC);
        }
    }
}
