package com.tacz.guns.loot;

import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.pojo.data.loot.LootTableInjection;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Production modifier and extracted createStacks, with simulated Minecraft/NeoForge APIs. */
class GunPackLootContractTest {
    private static final Identifier TARGET = Identifier.parse("minecraft:chests/spawn_bonus_chest");
    private static final Identifier OTHER = Identifier.parse("minecraft:chests/simple_dungeon");
    private final LootContext targetContext = new LootContext(TARGET, new ServerLevel());
    private CommonAssetsManager manager;

    @BeforeEach void setUp() {
        manager = new CommonAssetsManager();
        CommonAssetsManager.INSTANCE = manager;
    }

    private static LootTable table(ItemStack... stacks) { return new LootTable(List.of(stacks)); }
    private static ObjectArrayList<ItemStack> base() { return new ObjectArrayList<>(List.of(new ItemStack("vanilla", 1))); }
    private void register(Identifier id, LootTable... tables) {
        manager.injections.put(id, java.util.Arrays.stream(tables).map(LootTableInjection::new).toList());
    }

    @Test void noManagerLeavesOriginalListUntouched() {
        CommonAssetsManager.INSTANCE = null;
        var drops = base();
        assertSame(drops, LootTableInjectorModifier.doApply(drops, targetContext));
        assertEquals(List.of(new ItemStack("vanilla", 1)), drops);
    }

    @Test void matchingTargetAppendsAllInjectionTablesInOrder() {
        var gun = table(new ItemStack("gun", 1));
        var ammo = table(new ItemStack("ammo", 38));
        register(TARGET, gun, ammo);
        var drops = base();
        assertSame(drops, new GunPackLootModifier(Optional.empty(), 1000).apply(drops, targetContext));
        assertEquals(List.of(new ItemStack("vanilla", 1), new ItemStack("gun", 1), new ItemStack("ammo", 38)), drops);
        assertEquals(1, gun.rawCalls);
        assertEquals(1, ammo.rawCalls);
    }

    @Test void anotherTableDoesNotReceiveTheInjection() {
        var injection = table(new ItemStack("gun", 1));
        register(TARGET, injection);
        var drops = base();
        LootTableInjectorModifier.doApply(drops, new LootContext(OTHER, new ServerLevel()));
        assertEquals(List.of(new ItemStack("vanilla", 1)), drops);
        assertEquals(0, injection.rawCalls);
    }

    @Test void replacementManagerAndTargetChangesAreObservedWithoutStaleIdCache() {
        var first = table(new ItemStack("first", 1));
        register(TARGET, first);
        LootTableInjectorModifier.doApply(base(), targetContext);
        CommonAssetsManager.INSTANCE = manager = new CommonAssetsManager();
        var replacement = table(new ItemStack("replacement", 1));
        register(TARGET, replacement);
        var drops = base();
        LootTableInjectorModifier.doApply(drops, targetContext);
        assertEquals(List.of(new ItemStack("vanilla", 1), new ItemStack("replacement", 1)), drops);
        assertEquals(1, first.rawCalls);
        assertEquals(1, replacement.rawCalls);
    }

    @Test void unknownTableSentinelCannotActAsAWildcard() {
        var injection = table(new ItemStack("unexpected", 1));
        register(LootTableIdCondition.UNKNOWN_LOOT_TABLE, injection);
        var drops = base();
        LootTableInjectorModifier.doApply(drops, new LootContext(LootTableIdCondition.UNKNOWN_LOOT_TABLE, new ServerLevel()));
        assertEquals(List.of(new ItemStack("vanilla", 1)), drops);
        assertEquals(0, injection.rawCalls);
    }

    @Test void injectedStacksUseTheNormalStackSplitterAndFeatureGate() {
        var injection = table(new ItemStack("ammo", 130, 64, true), new ItemStack("disabled", 1, 64, false));
        register(TARGET, injection);
        var drops = base();
        LootTableInjectorModifier.doApply(drops, targetContext);
        assertEquals(List.of(new ItemStack("vanilla", 1), new ItemStack("ammo", 64),
                new ItemStack("ammo", 64), new ItemStack("ammo", 2)), drops);
    }

    @Test void failedSubtableDoesNotLeaveEarlierOrPartialInjectedDrops() {
        var first = table(new ItemStack("earlier", 1));
        var broken = table(new ItemStack("partial", 1));
        broken.fail = true;
        register(TARGET, first, broken);
        var drops = base();
        assertSame(drops, LootTableInjectorModifier.doApply(drops, targetContext));
        assertEquals(List.of(new ItemStack("vanilla", 1)), drops);
        assertEquals(1, first.rawCalls);
        assertEquals(1, broken.rawCalls);
    }

    @Test void modifierConditionAndPriorityFlowThroughTheLoaderBaseClass() {
        var injection = table(new ItemStack("gun", 1));
        register(TARGET, injection);
        Holder<LootItemCondition> condition = new Holder<>(ctx -> false);
        var modifier = new GunPackLootModifier(Optional.of(condition), 17);
        var drops = base();
        assertSame(drops, modifier.apply(drops, targetContext));
        assertEquals(List.of(new ItemStack("vanilla", 1)), drops);
        assertEquals(0, injection.rawCalls);
        assertEquals(17, modifier.priority());
        assertSame(GunPackLootModifier.CODEC, modifier.codec());
    }

    @Test void noMatchingInjectionsIsAFastNoOp() {
        var drops = base();
        assertSame(drops, LootTableInjectorModifier.doApply(drops, targetContext));
        assertEquals(List.of(new ItemStack("vanilla", 1)), drops);
    }

    @SuppressWarnings("deprecation")
    @Test void formerTableBasedHelperRemainsCallable() {
        register(TARGET, table(new ItemStack("gun", 1)));
        var queriedTable = table();
        queriedTable.id = TARGET;
        var drops = base();
        LootTableInjectorModifier.doApply(drops, new LootContext(OTHER, new ServerLevel()), queriedTable);
        assertEquals(List.of(new ItemStack("vanilla", 1), new ItemStack("gun", 1)), drops);
    }
}
