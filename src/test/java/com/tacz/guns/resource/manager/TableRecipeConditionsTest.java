package com.tacz.guns.resource.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** NeoForge's real conditional codec with synthetic reload maps and condition context. */
class TableRecipeConditionsTest {
    private static final Identifier ID = Identifier.parse("example:conditional");
    private static final String BODY = "{\"type\":\"tacz:gun_smith_table_crafting\",\"materials\":[],"
            + "\"result\":{\"type\":\"ammo\",\"id\":\"example:ammo\"}}";

    private static JsonElement inline(String condition) {
        String fields = BODY.substring(1, BODY.length() - 1);
        return JsonParser.parseString("{" + fields + ",\"neoforge:conditions\":[" + condition + "]}");
    }

    private static JsonElement wrapped(String condition) {
        return JsonParser.parseString("{\"neoforge:conditions\":[" + condition + "],\"neoforge:value\":" + BODY + "}");
    }

    private static TableRecipeManager manager(Predicate<Identifier> registry, ICondition.IContext context) {
        var ops = new ConditionalOps<>(RegistryAccess.EMPTY.createSerializationContext(JsonOps.INSTANCE), context);
        return new TableRecipeManager(registry, json -> ICondition.conditionsMatched(ops, json));
    }

    private static void apply(TableRecipeManager manager, Map<Identifier, JsonElement> legacy,
                              Map<Identifier, JsonElement> current) {
        manager.apply(manager.selectRecipes(legacy, current), null, null);
    }

    private static void assertCached(TableRecipeManager manager, boolean expected) {
        assertEquals(expected, manager.getAllData().containsKey(ID));
        assertEquals(expected, manager.getNetworkCache().containsKey(ID));
    }

    @Test void nativeAlwaysAndNeverControlLegacyWorkbenchRecipes() {
        var manager = manager(id -> false, ICondition.IContext.EMPTY);
        apply(manager, Map.of(ID, inline("{\"type\":\"neoforge:always\"}")), Map.of());
        assertCached(manager, true);
        apply(manager, Map.of(ID, inline("{\"type\":\"neoforge:never\"}")), Map.of());
        assertCached(manager, false);
    }

    @Test void legacyTagConditionReadsTheProvidedReloadContext() {
        String tagEmpty = "{\"type\":\"neoforge:tag_empty\",\"tag\":\"example:test\"}";
        ICondition.IContext nonempty = new ICondition.IContext() {
            @Override public <T> boolean isTagLoaded(TagKey<T> tag) { return true; }
            @Override public <T> Collection<Holder<T>> getTag(TagKey<T> tag) { return Collections.singletonList(null); }
        };
        var emptyManager = manager(id -> false, ICondition.IContext.EMPTY);
        apply(emptyManager, Map.of(ID, inline(tagEmpty)), Map.of());
        assertCached(emptyManager, true);
        var filledManager = manager(id -> false, nonempty);
        apply(filledManager, Map.of(ID, inline(tagEmpty)), Map.of());
        assertCached(filledManager, false);
    }

    @Test void malformedLegacyConditionsFailClosedWithoutBreakingOtherRecipes() {
        var manager = manager(id -> false, ICondition.IContext.EMPTY);
        var other = Identifier.parse("example:plain");
        apply(manager, Map.of(ID, inline("{\"type\":\"example:unknown\"}"), other, JsonParser.parseString(BODY)), Map.of());
        assertCached(manager, false);
        assertTrue(manager.getAllData().containsKey(other));
        assertTrue(manager.getNetworkCache().containsKey(other));
    }

    @Test void nativeConditionalValueIsUnwrappedForBothCaches() {
        var manager = manager(id -> false, ICondition.IContext.EMPTY);
        apply(manager, Map.of(ID, wrapped("{\"type\":\"neoforge:always\"}")), Map.of());
        assertCached(manager, true);
        JsonElement network = JsonParser.parseString(manager.getNetworkCache().get(ID));
        assertEquals("tacz:gun_smith_table_crafting", network.getAsJsonObject().get("type").getAsString());
        assertFalse(network.getAsJsonObject().has("neoforge:value"));
    }

    @Test void currentRegistryFailureSkipsThatRecipeWithoutBreakingTheReload() {
        var plain = Identifier.parse("example:plain");
        var manager = manager(id -> { throw new IllegalStateException("registry lookup failed"); }, ICondition.IContext.EMPTY);
        apply(manager, Map.of(), Map.of(ID, inline("{\"type\":\"neoforge:always\"}"), plain, JsonParser.parseString(BODY)));
        assertCached(manager, false);
        assertTrue(manager.getAllData().containsKey(plain));
        assertTrue(manager.getNetworkCache().containsKey(plain));
    }

    @Test void currentRegistryDecisionAndShadowingAreAuthoritative() {
        var legacy = Map.of(ID, JsonParser.parseString(BODY));
        var current = Map.of(ID, inline("{\"type\":\"neoforge:never\"}"));
        var disabled = manager(id -> false, ICondition.IContext.EMPTY);
        apply(disabled, legacy, current);
        assertCached(disabled, false);
        // The lookup represents the already evaluated current registry, even if a
        // separately supplied test context would reach a different result.
        var present = manager(ID::equals, ICondition.IContext.EMPTY);
        apply(present, legacy, current);
        assertCached(present, true);
    }
}
