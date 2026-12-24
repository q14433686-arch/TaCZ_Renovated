package com.tacz.guns.config.util;

import com.google.common.collect.Lists;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.sync.SyncConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 挂板/展示架可放置物品判定。白/黑名单来自 {@link SyncConfig}（gun_pegboard 段）+
 * {@code tacz:gun_pegboard/whitelist|blacklist} 物品标签；默认允许 TACZ 枪/配件/弹药/弹药盒。
 *
 * <p>适配说明：姊妹用 {@code org.apache.commons.lang3.StringUtils.isBlank}，本线以
 * {@code data == null || data.isBlank()} 等价替代（Java 11+ {@code String#isBlank}），免新增 commons-lang3 依赖。
 */
public final class GunPegboardItemConfigRead {
    private static final List<Identifier> WHITELIST = Lists.newArrayList();
    private static final List<Identifier> BLACKLIST = Lists.newArrayList();
    private static final TagKey<Item> WHITELIST_ITEMS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "gun_pegboard/whitelist"));
    private static final TagKey<Item> BLACKLIST_ITEMS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "gun_pegboard/blacklist"));

    private GunPegboardItemConfigRead() {
    }

    public static void init() {
        WHITELIST.clear();
        BLACKLIST.clear();
        handleConfigData(SyncConfig.GUN_PEGBOARD_WHITELIST_ITEMS.get(), WHITELIST);
        handleConfigData(SyncConfig.GUN_PEGBOARD_BLACKLIST_ITEMS.get(), BLACKLIST);
    }

    public static boolean canPlace(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (BLACKLIST.contains(itemId) || stack.is(BLACKLIST_ITEMS)) {
            return false;
        }
        if (WHITELIST.contains(itemId) || stack.is(WHITELIST_ITEMS)) {
            return true;
        }
        Item item = stack.getItem();
        return item instanceof IGun || item instanceof IAttachment || item instanceof IAmmo || item instanceof IAmmoBox;
    }

    private static void handleConfigData(List<String> configData, List<Identifier> storeList) {
        configData.forEach(data -> {
            if (data == null || data.isBlank()) {
                return;
            }
            var id = Identifier.tryParse(data);
            if (id != null) storeList.add(id);
        });
    }
}
