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

/**
 * 创造模式标签页（NeoForge，上游 0.4.4 三页：投掷物 / 消耗品 / 近战）。
 *
 * <p>填充策略照上游 {@code ModItems#fillItems}：遍历数据包里的 index，按
 * {@link #CREATIVE_ITEM_ORDER} 排序——先 {@code lrtactical} 命名空间，再按命名空间、
 * {@code sort}、路径。本 jar 自带原作内容包（{@code src/lrtactical_assets} 并入主资源），
 * 兜底栈只在对应 index 文件确实打包时生效，索引同步后由数据驱动列表接手且不重复。</p>
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EquipmentMod.MOD_ID);

    /** 上游 {@code ModItems#CREATIVE_ITEM_ORDER} 的原样移植。 */
    private static final Comparator<ICustomItemIndex> CREATIVE_ITEM_ORDER = Comparator
            .comparingInt((ICustomItemIndex index) -> EquipmentMod.MOD_ID.equals(index.getId().getNamespace()) ? 0 : 1)
            .thenComparing(index -> index.getId().getNamespace())
            .thenComparingInt(ICustomItemIndex::getSort)
            .thenComparing(index -> index.getId().getPath());

    /** 按各自 index 的 {@code sort} 排好的内置条目（上游 cd7a39c）。 */
    private static final List<String> BUILTIN_THROWABLES =
            List.of("m67", "c4", "flash_grenade", "molotov", "rgn", "smoke_grenade");
    private static final List<String> BUILTIN_CONSUMABLES =
            List.of("blood_pack", "ai2", "amoxycillin", "carfak", "cms", "condensed_milk",
                    "goldenstar", "ibuprofen", "surv12", "vaseline");
    private static final List<String> BUILTIN_MELEE =
            List.of("karambit", "baseball_bat", "dagger");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> THROWABLE_TAB =
            TABS.register("throwable", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("item_group." + EquipmentMod.MOD_ID + ".throwable"))
                    .icon(() -> icon(ModItems.THROWABLE.get(), "m67",
                            (stack, id) -> ((me.xjqsh.lrtactical.api.item.IThrowable) ModItems.THROWABLE.get()).setId(stack, id)))
                    .displayItems((parameters, output) -> {
                        addBuiltin(output, "throwable", BUILTIN_THROWABLES, ModItems.THROWABLE.get(),
                                (stack, id) -> ((me.xjqsh.lrtactical.api.item.IThrowable) ModItems.THROWABLE.get()).setId(stack, id),
                                id -> CommonAssetsManager.get().getThrowableIndex(id) != null);
                        fill(LrTacticalAPI.getThrowableIndexes(), output);
                        output.accept(ModItems.DETONATOR.get());
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CONSUMABLE_TAB =
            TABS.register("consumable", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("item_group." + EquipmentMod.MOD_ID + ".consumable"))
                    .icon(() -> icon(ModItems.CONSUMABLE.get(), "blood_pack",
                            (stack, id) -> ((me.xjqsh.lrtactical.api.item.IConsumable) ModItems.CONSUMABLE.get()).setId(stack, id)))
                    .displayItems((parameters, output) -> {
                        addBuiltin(output, "consumable", BUILTIN_CONSUMABLES, ModItems.CONSUMABLE.get(),
                                (stack, id) -> ((me.xjqsh.lrtactical.api.item.IConsumable) ModItems.CONSUMABLE.get()).setId(stack, id),
                                id -> CommonAssetsManager.get().getConsumableIndex(id) != null);
                        fill(LrTacticalAPI.getConsumableIndexes(), output);
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MELEE_TAB =
            TABS.register("melee", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("item_group." + EquipmentMod.MOD_ID + ".melee"))
                    .icon(() -> icon(ModItems.MELEE.get(), "karambit",
                            (stack, id) -> ((me.xjqsh.lrtactical.api.item.IMeleeWeapon) ModItems.MELEE.get()).setId(stack, id)))
                    .displayItems((parameters, output) -> {
                        addBuiltin(output, "melee", BUILTIN_MELEE, ModItems.MELEE.get(),
                                (stack, id) -> ((me.xjqsh.lrtactical.api.item.IMeleeWeapon) ModItems.MELEE.get()).setId(stack, id),
                                id -> CommonAssetsManager.get().getMeleeIndex(id) != null);
                        fill(LrTacticalAPI.getMeleeIndexes(), output);
                        output.accept(ModItems.FLASH_SHIELD.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }

    private static void fill(Collection<? extends ICustomItemIndex> indexes, CreativeModeTab.Output output) {
        indexes.stream().sorted(CREATIVE_ITEM_ORDER).map(ICustomItemIndex::createItemStack).forEach(output::accept);
    }

    private static ItemStack icon(Item item, String path, BiConsumer<ItemStack, Identifier> setId) {
        ItemStack stack = new ItemStack(item);
        setId.accept(stack, id(path));
        return stack;
    }

    private static void addBuiltin(CreativeModeTab.Output output, String kind, List<String> paths, Item item,
                                   BiConsumer<ItemStack, Identifier> setId, Predicate<Identifier> loaded) {
        for (String path : paths) {
            Identifier id = id(path);
            if (loaded.test(id) || !bundled(kind, path)) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            setId.accept(stack, id);
            stack.set(DataComponents.ITEM_NAME, Component.translatable("item." + id.getNamespace() + "." + id.getPath()));
            output.accept(stack);
        }
    }

    /** 该条目的 index 是否随本 jar 打包（见类注释「内置内容的兜底栈」）。 */
    private static boolean bundled(String kind, String path) {
        return ModCreativeTabs.class.getResource("/data/" + EquipmentMod.MOD_ID + "/index/" + kind + "/" + path + ".json") != null;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, path);
    }
}