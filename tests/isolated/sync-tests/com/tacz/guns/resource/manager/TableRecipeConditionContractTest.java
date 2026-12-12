package com.tacz.guns.resource.manager;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** Real manager against synthetic resources, registry lookup, condition predicate and recipe parser. */
class TableRecipeConditionContractTest {
    private static final Identifier ID = Identifier.parse("example:conditional");

    private static JsonObject recipe() {
        var recipe = new JsonObject();
        recipe.addProperty("type", "tacz:gun_smith_table_crafting");
        return recipe;
    }

    private static JsonObject conditionalRecipe() {
        var recipe = recipe();
        recipe.add("neoforge:conditions", new JsonArray());
        return recipe;
    }

    private static JsonObject wrapper(JsonElement body) {
        var wrapper = new JsonObject();
        wrapper.add("neoforge:conditions", new JsonArray());
        wrapper.add("neoforge:value", body);
        return wrapper;
    }

    private static TableRecipeManager run(ResourceManager resources, Predicate<Identifier> registry,
                                          Predicate<JsonElement> legacyConditions) {
        var manager = new TableRecipeManager(registry, legacyConditions);
        manager.apply(manager.prepare(resources, null), resources, null);
        return manager;
    }

    private static void assertBothCaches(TableRecipeManager manager, boolean expected) {
        assertEquals(expected, manager.getAllData().containsKey(ID), "server cache");
        assertEquals(expected, manager.getNetworkCache().containsKey(ID), "network cache");
    }

    @Test void unconditionalCurrentRecipeIsActuallyAccepted() {
        var resources = new ResourceManager();
        resources.current.put(ID, recipe());
        assertBothCaches(run(resources, id -> false, json -> false), true);
    }

    @Test void absentCurrentConditionalRecipeDoesNotEnterEitherCache() {
        var resources = new ResourceManager();
        resources.current.put(ID, conditionalRecipe());
        assertBothCaches(run(resources, id -> false, json -> true), false);
    }

    @Test void registeredCurrentConditionalRecipeIsAcceptedWithoutReevaluating() {
        var resources = new ResourceManager();
        resources.current.put(ID, conditionalRecipe());
        assertBothCaches(run(resources, ID::equals, json -> fail("current condition was evaluated twice")), true);
    }

    @Test void failedRegistryLookupSkipsOnlyTheAffectedConditionalRecipe() {
        var resources = new ResourceManager();
        var other = Identifier.parse("example:plain");
        resources.current.put(ID, conditionalRecipe());
        resources.current.put(other, recipe());
        var manager = run(resources, id -> { throw new IllegalStateException("lookup failed"); }, json -> true);
        assertBothCaches(manager, false);
        assertTrue(manager.getAllData().containsKey(other));
        assertTrue(manager.getNetworkCache().containsKey(other));
    }

    @Test void legacyConditionalRecipeUsesReloadPredicateInsteadOfMissingRegistryEntry() {
        var resources = new ResourceManager();
        var source = conditionalRecipe();
        resources.legacy.put(ID, source);
        var calls = new AtomicInteger();
        var manager = run(resources, id -> false, json -> { assertSame(source, json); calls.incrementAndGet(); return true; });
        assertBothCaches(manager, true);
        assertEquals(1, calls.get());
    }

    @Test void falseOrMalformedLegacyConditionsAreNotCached() {
        var resources = new ResourceManager();
        resources.legacy.put(ID, conditionalRecipe());
        assertBothCaches(run(resources, id -> true, json -> false), false);
        assertBothCaches(run(resources, id -> true, json -> { throw new IllegalArgumentException("bad condition"); }), false);
    }

    @Test void noLegacyContextFailsClosedOnlyForConditionalRecipes() {
        var resources = new ResourceManager();
        resources.legacy.put(ID, conditionalRecipe());
        var manager = new TableRecipeManager(id -> true);
        manager.apply(manager.prepare(resources, null), resources, null);
        assertBothCaches(manager, false);
        resources.legacy.put(ID, recipe());
        manager.apply(manager.prepare(resources, null), resources, null);
        assertBothCaches(manager, true);
    }

    @Test void disabledCurrentRecipeStillShadowsEnabledLegacyRecipe() {
        var resources = new ResourceManager();
        resources.legacy.put(ID, recipe());
        resources.current.put(ID, conditionalRecipe());
        assertBothCaches(run(resources, id -> false, json -> true), false);
    }

    @Test void unconditionalCurrentOverridesConditionalLegacyWithoutEvaluatingIt() {
        var resources = new ResourceManager();
        resources.legacy.put(ID, conditionalRecipe());
        resources.current.put(ID, recipe());
        assertBothCaches(run(resources, id -> false, json -> fail("shadowed legacy recipe was evaluated")), true);
    }

    @Test void conditionalWrapperUsesBodyOnlyAfterRegistryAcceptsIt() {
        var body = recipe();
        var source = wrapper(body);
        var resources = new ResourceManager();
        resources.current.put(ID, source);
        var accepted = new TableRecipeManager(id -> true, json -> fail("not a legacy recipe"));
        assertSame(body, accepted.selectRecipes(Map.of(), resources.current).get(ID));
        accepted.apply(accepted.prepare(resources, null), resources, null);
        assertBothCaches(accepted, true);
        assertBothCaches(run(resources, id -> false, json -> true), false);
    }

    @Test void conditionalLegacyWrapperEvaluatesTheWholeWrapperAndUsesItsBody() {
        var body = recipe();
        var source = wrapper(body);
        var resources = new ResourceManager();
        resources.legacy.put(ID, source);
        var manager = new TableRecipeManager(id -> false, json -> { assertSame(source, json); return true; });
        assertSame(body, manager.selectRecipes(resources.legacy, Map.of()).get(ID));
        manager.apply(manager.prepare(resources, null), resources, null);
        assertBothCaches(manager, true);
    }

    @Test void conditionOnlyCurrentSentinelCannotResurrectLegacyRecipe() {
        var resources = new ResourceManager();
        resources.legacy.put(ID, recipe());
        var sentinel = new JsonObject();
        sentinel.add("neoforge:conditions", new JsonArray());
        resources.current.put(ID, sentinel);
        assertBothCaches(run(resources, id -> false, json -> true), false);
    }

    @Test void invalidAcceptedRecipeIsRemovedFromBothCaches() {
        var resources = new ResourceManager();
        var malformed = recipe();
        malformed.addProperty("invalid", true);
        resources.current.put(ID, malformed);
        assertBothCaches(run(resources, id -> true, json -> true), false);
    }

    @Test void fabricKeyRetainsTheExistingRegistryGateWithoutPretendingToEvaluateIt() {
        var resources = new ResourceManager();
        var foreign = recipe();
        foreign.add("fabric:load_conditions", new JsonObject());
        resources.current.put(ID, foreign);
        assertBothCaches(run(resources, id -> false, json -> true), false);
        assertBothCaches(run(resources, id -> true, json -> false), true);
    }
}
