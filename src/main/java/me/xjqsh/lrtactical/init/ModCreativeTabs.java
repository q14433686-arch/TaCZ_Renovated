package me.xjqsh.lrtactical.init;

import me.xjqsh.lrtactical.EquipmentMod;
import me.xjqsh.lrtactical.api.LrTacticalAPI;
import me.xjqsh.lrtactical.api.index.ICustomItemIndex;
import me.xjqsh.lrtactical.resource.CommonAssetsManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Three LR tabs, sorted by the content index and refreshed after network synchronization. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EquipmentMod.MOD_ID);

    private static final Comparator<ICustomItemIndex> CREATIVE_ITEM_ORDER = Comparator
            .comparingInt((ICustomItemIndex index) -> EquipmentMod.MOD_ID.equals(index.getId().getNamespace()) ? 0 : 1)
            .thenComparing(index -> index.getId().getNamespace())
            .thenComparingInt(ICustomItemIndex::getSort)
            .thenComparing(index -> index.getId().getPath());

    // Built-in fallback stacks are displayed only if their index is actually in the jar.
    // Keep the original test entries too: existing worlds and testing workflows use them.
    private static final List<String> THROWABLES = List.of("m67", "c4", "flash_grenade", "molotov", "rgn",
            "smoke_grenade", "test_grenade", "test_sticky_grenade", "test_smoke_grenade", "test_gas_grenade",
            "test_splash_grenade", "test_flashbang", "test_c4");
    private static final List<String> CONSUMABLES = List.of("blood_pack", "ai2", "amoxycillin", "carfak", "cms",
            "condensed_milk", "goldenstar", "ibuprofen", "surv12", "vaseline", "test_medkit");
    private static final List<String> MELEE = List.of("karambit", "baseball_bat", "dagger", "test_knife");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> THROWABLE_TAB =
            TABS.register("throwable", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("item_group.lrtactical.throwable"))
                    .icon(() -> icon(ModItems.THROWABLE.get(), "m67", ModItems.THROWABLE.get()::setId))
                    .displayItems((parameters, output) -> {
                        addBuiltin(output, "throwable", THROWABLES, ModItems.THROWABLE.get(),
                                ModItems.THROWABLE.get()::setId,
                                id -> CommonAssetsManager.get().getThrowableIndex(id) != null);
                        fill(LrTacticalAPI.getThrowableIndexes(), output);
                        output.accept(ModItems.DETONATOR.get());
                    }).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CONSUMABLE_TAB =
            TABS.register("consumable", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .withTabsBefore(THROWABLE_TAB.getId())
                    .title(Component.translatable("item_group.lrtactical.consumable"))
                    .icon(() -> icon(ModItems.CONSUMABLE.get(), "blood_pack", ModItems.CONSUMABLE.get()::setId))
                    .displayItems((parameters, output) -> {
                        addBuiltin(output, "consumable", CONSUMABLES, ModItems.CONSUMABLE.get(),
                                ModItems.CONSUMABLE.get()::setId,
                                id -> CommonAssetsManager.get().getConsumableIndex(id) != null);
                        fill(LrTacticalAPI.getConsumableIndexes(), output);
                    }).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MELEE_TAB =
            TABS.register("melee", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .withTabsBefore(CONSUMABLE_TAB.getId())
                    .title(Component.translatable("item_group.lrtactical.melee"))
                    .icon(() -> icon(ModItems.MELEE.get(), "karambit", ModItems.MELEE.get()::setId))
                    .displayItems((parameters, output) -> {
                        addBuiltin(output, "melee", MELEE, ModItems.MELEE.get(), ModItems.MELEE.get()::setId,
                                id -> CommonAssetsManager.get().getMeleeIndex(id) != null);
                        fill(LrTacticalAPI.getMeleeIndexes(), output);
                        output.accept(ModItems.FLASH_SHIELD.get());
                    }).build());

    private ModCreativeTabs() {
    }

    private static void fill(Collection<? extends ICustomItemIndex> indexes, CreativeModeTab.Output output) {
        indexes.stream().sorted(CREATIVE_ITEM_ORDER).map(ICustomItemIndex::createItemStack).forEach(output::accept);
    }

    private static ItemStack icon(Item item, String path, BiConsumer<ItemStack, Identifier> setId) {
        ItemStack stack = new ItemStack(item);
        setId.accept(stack, EquipmentMod.id(path));
        return stack;
    }

    private static void addBuiltin(CreativeModeTab.Output output, String kind, List<String> paths, Item item,
                                   BiConsumer<ItemStack, Identifier> setId, Predicate<Identifier> loaded) {
        for (String path : paths) {
            Identifier id = EquipmentMod.id(path);
            if (loaded.test(id) || !bundled(kind, path)) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            setId.accept(stack, id);
            stack.set(DataComponents.ITEM_NAME, Component.translatable("item." + id.getNamespace() + "." + id.getPath()));
            output.accept(stack);
        }
    }

    private static boolean bundled(String kind, String path) {
        return ModCreativeTabs.class.getResource("/data/" + EquipmentMod.MOD_ID + "/index/" + kind + "/" + path + ".json") != null;
    }
}
