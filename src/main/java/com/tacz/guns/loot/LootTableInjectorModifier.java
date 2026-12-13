package com.tacz.guns.loot;

import com.tacz.guns.GunMod;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.pojo.data.loot.LootTableInjection;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Applies the current gun pack's injections through NeoForge's global loot modifier. */
public final class LootTableInjectorModifier {
    private static final AtomicBoolean WARNED = new AtomicBoolean(false);

    private LootTableInjectorModifier() {
    }

    public static @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        return applyToTable(generatedLoot, context, context.getQueriedLootTableId());
    }

    /**
     * Retained for callers of the former table-based helper. Do not call it from an
     * additional loot hook: the registered global modifier already applies injections.
     */
    @Deprecated
    public static @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context, LootTable table) {
        return applyToTable(generatedLoot, context, table.getLootTableId());
    }

    private static ObjectArrayList<ItemStack> applyToTable(ObjectArrayList<ItemStack> generatedLoot, LootContext context, Identifier id) {
        try {
            CommonAssetsManager manager = CommonAssetsManager.getInstance();
            // Inline/unidentified tables must not all match the same unknown sentinel.
            if (manager == null || LootTableIdCondition.UNKNOWN_LOOT_TABLE.equals(id)) {
                return generatedLoot;
            }
            List<LootTableInjection> injections = manager.getLootTableInjections(id);
            if (injections.isEmpty()) {
                return generatedLoot;
            }
            // Stage the extra stacks first, so a broken injection does not leave partially
            // appended drops if we must fall back to the already-generated loot.
            List<ItemStack> additions = new ArrayList<>();
            for (LootTableInjection injection : injections) {
                additions.addAll(injection.createStacks(context));
            }
            generatedLoot.addAll(additions);
        } catch (Exception e) {
            if (WARNED.compareAndSet(false, true)) {
                GunMod.LOGGER.error("TACZ loot injection failed; falling back to original drops. "
                        + "This message is logged only once per session.", e);
            }
        }
        return generatedLoot;
    }
}
