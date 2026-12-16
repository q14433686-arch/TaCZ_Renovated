package com.tacz.guns.compat.rei.display;

import com.tacz.guns.crafting.GunSmithTableIngredient;
import com.tacz.guns.crafting.GunSmithTableRecipe;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Production display over a minimal REI API and synthetic recipe inputs. */
class GunSmithTableDisplayContractTest {
    private static final Identifier TABLE = Identifier.parse("pack:table");
    private static final CategoryIdentifier<GunSmithTableDisplay> CATEGORY = new CategoryIdentifier<>("category");

    @Test void sameTableKeepsEachRecipeIdAndCategory() {
        Identifier a = Identifier.parse("pack:recipe_a"), b = Identifier.parse("pack:recipe_b");
        var first = new GunSmithTableDisplay(new GunSmithTableRecipe(a, List.of(), "output-a"), Map.entry(TABLE, CATEGORY));
        var second = new GunSmithTableDisplay(new GunSmithTableRecipe(b, List.of(), "output-b"), Map.entry(TABLE, CATEGORY));
        assertEquals(Optional.of(a), first.getDisplayLocation());
        assertEquals(Optional.of(b), second.getDisplayLocation());
        assertNotEquals(first.getDisplayLocation(), second.getDisplayLocation());
        assertEquals(CATEGORY, first.getCategoryIdentifier());
        assertEquals(CATEGORY, second.getCategoryIdentifier());
    }

    @Test void materialSlotsAndMissingRecipeIdAreHandledIndependently() {
        var inputs = Arrays.asList(new GunSmithTableIngredient("resolved"), new GunSmithTableIngredient(null), null);
        var display = new GunSmithTableDisplay(new GunSmithTableRecipe(null, inputs, "result"), Map.entry(TABLE, CATEGORY));
        assertEquals(Optional.empty(), display.getDisplayLocation());
        assertEquals(3, display.getInputEntries().size());
        assertEquals("resolved", display.getInputEntries().get(0).value());
        assertNull(display.getInputEntries().get(1).value());
        assertNull(display.getInputEntries().get(2).value());
        assertEquals("result", display.getOutputEntries().get(0).value());
    }
}
