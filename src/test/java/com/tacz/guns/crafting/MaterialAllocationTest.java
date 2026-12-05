package com.tacz.guns.crafting;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaterialAllocationTest {
    @Test void oneItemCannotPayTwoIngredients() {
        assertNull(MaterialAllocation.plan(new int[]{1, 1}, new int[]{1}, (i, s) -> true));
    }
    @Test void broadIngredientYieldsToSpecificIngredient() {
        assertArrayEquals(new int[]{1, 1}, MaterialAllocation.plan(new int[]{1, 1}, new int[]{1, 1},
                (ingredient, slot) -> ingredient == 0 || slot == 0));
    }
    @Test void rejectedBillDoesNotMutateItsInputs() {
        int[] demand = {2, 2}, stock = {3};
        assertNull(MaterialAllocation.plan(demand, stock, (i, s) -> true));
        assertArrayEquals(new int[]{2, 2}, demand);
        assertArrayEquals(new int[]{3}, stock);
    }
    @Test void explicitFreeRecipeAndOverflowSafeTotals() {
        assertArrayEquals(new int[]{0}, MaterialAllocation.plan(new int[0], new int[]{1}, (i, s) -> false));
        assertNull(MaterialAllocation.plan(new int[]{Integer.MAX_VALUE, 1}, new int[]{Integer.MAX_VALUE}, (i, s) -> true));
    }
}
