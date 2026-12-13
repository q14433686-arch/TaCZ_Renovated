package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.item.gun.GunItemManager;
import com.tacz.guns.item.AmmoBoxItem;
import com.tacz.guns.item.AmmoItem;
import com.tacz.guns.item.AmmoStorageBlockItem;
import com.tacz.guns.item.AttachmentItem;
import com.tacz.guns.item.DefaultTableItem;
import com.tacz.guns.item.GunPegboardItem;
import com.tacz.guns.item.GunSmithTableItem;
import com.tacz.guns.item.ModernKineticGunItem;
import com.tacz.guns.item.TargetMinecartItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GunMod.MOD_ID);

    public static final DeferredItem<ModernKineticGunItem> MODERN_KINETIC_GUN =
            ITEMS.registerItem("modern_kinetic_gun", ModernKineticGunItem::new);

    public static final DeferredItem<AmmoItem> AMMO =
            ITEMS.registerItem("ammo", AmmoItem::new);
    public static final DeferredItem<AttachmentItem> ATTACHMENT =
            ITEMS.registerItem("attachment", AttachmentItem::new);

    public static final DeferredItem<GunSmithTableItem> GUN_SMITH_TABLE =
            ITEMS.registerItem("gun_smith_table",
                    props -> new DefaultTableItem(ModBlocks.GUN_SMITH_TABLE.get(), blockItemProps(props)));
    public static final DeferredItem<GunSmithTableItem> WORKBENCH_111 =
            ITEMS.registerItem("workbench_a",
                    props -> new GunSmithTableItem(ModBlocks.WORKBENCH_111.get(), blockItemProps(props)));
    public static final DeferredItem<GunSmithTableItem> WORKBENCH_211 =
            ITEMS.registerItem("workbench_b",
                    props -> new GunSmithTableItem(ModBlocks.WORKBENCH_211.get(), blockItemProps(props)));
    public static final DeferredItem<GunSmithTableItem> WORKBENCH_121 =
            ITEMS.registerItem("workbench_c",
                    props -> new GunSmithTableItem(ModBlocks.WORKBENCH_121.get(), blockItemProps(props)));

    public static final DeferredItem<BlockItem> TARGET =
            ITEMS.registerItem("target", props -> new BlockItem(ModBlocks.TARGET.get(), blockItemProps(props)));
    public static final DeferredItem<BlockItem> STATUE =
            ITEMS.registerItem("statue", props -> new BlockItem(ModBlocks.STATUE.get(), blockItemProps(props)));
    public static final DeferredItem<AmmoBoxItem> AMMO_BOX =
            ITEMS.registerItem("ammo_box", AmmoBoxItem::new);

    // 1.2.0：展示柜、挂板（普通/发光）、三级弹药库（不可堆叠）
    public static final DeferredItem<BlockItem> GUN_DISPLAY_CASE =
            ITEMS.registerItem("gun_display_case",
                    props -> new BlockItem(ModBlocks.GUN_DISPLAY_CASE.get(), blockItemProps(props)));
    public static final DeferredItem<GunPegboardItem> GUN_PEGBOARD =
            ITEMS.registerItem("gun_pegboard",
                    props -> new GunPegboardItem(ModBlocks.GUN_PEGBOARD.get(), blockItemProps(props)));
    public static final DeferredItem<GunPegboardItem> GLOW_GUN_PEGBOARD =
            ITEMS.registerItem("glow_gun_pegboard",
                    props -> new GunPegboardItem(ModBlocks.GLOW_GUN_PEGBOARD.get(), blockItemProps(props)));
    public static final DeferredItem<AmmoStorageBlockItem> AMMO_STORAGE =
            ITEMS.registerItem("ammo_storage",
                    props -> new AmmoStorageBlockItem(ModBlocks.AMMO_STORAGE.get(), blockItemProps(props).stacksTo(1)));
    public static final DeferredItem<AmmoStorageBlockItem> AMMO_STORAGE_GOLD =
            ITEMS.registerItem("ammo_storage_gold",
                    props -> new AmmoStorageBlockItem(ModBlocks.AMMO_STORAGE_GOLD.get(), blockItemProps(props).stacksTo(1)));
    public static final DeferredItem<AmmoStorageBlockItem> AMMO_STORAGE_DIAMOND =
            ITEMS.registerItem("ammo_storage_diamond",
                    props -> new AmmoStorageBlockItem(ModBlocks.AMMO_STORAGE_DIAMOND.get(), blockItemProps(props).stacksTo(1)));

    public static final DeferredItem<TargetMinecartItem> TARGET_MINECART =
            ITEMS.registerItem("target_minecart", TargetMinecartItem::new);

    /**
     * 方块物品（{@link BlockItem} 及其子类）专用的 Properties 收尾。
     *
     * <p>姊妹线 1.2.0 的 {@code blockItemProps} 显式调用 {@code useBlockDescriptionPrefix()}：
     * 26.2 起 {@code BlockItem} 不再覆写 {@code getDescriptionId()}，前缀改由 Properties 上的
     * {@code descriptionId} 决定（默认 {@code item.}），不显式声明就会得到语言文件里不存在的
     * {@code item.tacz.*} 键。本线此前用 {@code registerSimpleBlockItem}（等价于不声明），
     * 标靶与石像因此显示原始键名；此处统一按姊妹线的语义补上。</p>
     */
    private static Item.Properties blockItemProps(Item.Properties props) {
        return props.useBlockDescriptionPrefix();
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        GunItemManager.registerGunItem(ModernKineticGunItem.TYPE_NAME, MODERN_KINETIC_GUN.get());
        GunMod.LOGGER.info(
                "WP② registries ready: gun={} workbench_a={} gun_smith_table={} recipe={}",
                MODERN_KINETIC_GUN.getId(),
                ModBlocks.WORKBENCH_111.getId(),
                GUN_SMITH_TABLE.getId(),
                ModRecipe.GUN_SMITH_TABLE_CRAFTING.getId());
    }
}
