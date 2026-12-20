package com.tacz.guns.resource;

import com.tacz.guns.resource.pojo.data.block.BlockData;
import com.tacz.guns.resource.pojo.data.block.TabConfig;
import me.xjqsh.lrtactical.api.item.ICustomItem;
import me.xjqsh.lrtactical.init.ModItems;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Actual workbench JSON, Gson and ItemStack codecs, without opening a GUI or loading a world. */
@ExtendWith(EphemeralTestServerProvider.class)
class LrWorkbenchIconsIntegrationTest {
    @BeforeAll static void bindComponents(MinecraftServer server) {
        assertNotNull(server.registryAccess());
    }

    private static ItemStack icon(Map<Identifier, TabConfig> tabs, String tab) {
        TabConfig config = tabs.get(Identifier.parse("lrtactical:" + tab));
        assertNotNull(config, tab);
        ItemStack stack = config.icon().get();
        assertFalse(stack.isEmpty(), tab);
        return stack;
    }

    private static void assertCustomId(ItemStack stack, String expected) {
        ICustomItem item = assertInstanceOf(ICustomItem.class, stack.getItem());
        assertEquals(Identifier.parse("lrtactical:" + expected), item.getId(stack));
    }

    @Test void bundledTabsCreateModernComponentIcons() throws Exception {
        BlockData table;
        try (var stream = Objects.requireNonNull(getClass().getResourceAsStream(
                "/data/lrtactical/data/blocks/smith_table.json"));
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            table = CommonAssetsManager.GSON.fromJson(reader, BlockData.class);
        }
        assertEquals(Identifier.parse("lrtactical:default"), table.getFilter());
        var tabs = table.getTabs().stream().collect(Collectors.toMap(TabConfig::id, Function.identity()));
        assertEquals(4, tabs.size());
        ItemStack melee = icon(tabs, "melee");
        ItemStack throwable = icon(tabs, "throwable");
        ItemStack consumable = icon(tabs, "consumable");
        assertSame(ModItems.MELEE.get(), melee.getItem());
        assertSame(ModItems.THROWABLE.get(), throwable.getItem());
        assertSame(ModItems.CONSUMABLE.get(), consumable.getItem());
        assertCustomId(melee, "karambit");
        assertCustomId(throwable, "flash_grenade");
        assertCustomId(consumable, "blood_pack");
        assertSame(ModItems.FLASH_SHIELD.get(), icon(tabs, "misc").getItem());
    }

    @Test void legacySampleIconsStillUseCustomData() {
        TabConfig tab = CommonAssetsManager.GSON.fromJson("""
                {"id":"lrtactical:legacy", "icon":{"item":"lrtactical:melee",
                  "nbt":{"MeleeWeaponId":"lrtactical:test_knife"}}}
                """, TabConfig.class);
        ItemStack stack = tab.icon().get();
        assertFalse(stack.isEmpty());
        assertSame(ModItems.MELEE.get(), stack.getItem());
        assertCustomId(stack, "test_knife");
    }
}
