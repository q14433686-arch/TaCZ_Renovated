package net.minecraft.world.level.storage.loot.predicates;
import net.minecraft.world.level.storage.loot.LootContext;
@FunctionalInterface public interface LootItemCondition { boolean test(LootContext context); }
