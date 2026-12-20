package com.tacz.guns.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** NeoForge entry point for gun pack loot injections. */
public final class GunPackLootModifier extends LootModifier {
    public static final MapCodec<GunPackLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            codecStart(instance).apply(instance, GunPackLootModifier::new));

    // 26.2 的 LootModifier 基类构造取 LootItemCondition[] + priority（26.3 改为
    // Optional<Holder<LootItemCondition>>），codecStart 提供的正是这两字段。
    public GunPackLootModifier(LootItemCondition[] conditions, int priority) {
        super(conditions, priority);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        return LootTableInjectorModifier.doApply(generatedLoot, context);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
