package com.tacz.guns.loot;

import com.tacz.guns.GunMod;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.pojo.data.loot.LootTableInjection;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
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

    private static ObjectArrayList<ItemStack> applyToTable(ObjectArrayList<ItemStack> generatedLoot, LootContext context, Identifier id) {
        try {
            CommonAssetsManager manager = CommonAssetsManager.getInstance();
            // Inline/unidentified tables report no queried id; they must not match injections.
            if (manager == null || id == null) {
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
