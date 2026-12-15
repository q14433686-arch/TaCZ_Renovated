package com.tacz.guns.crafting;

import java.util.Arrays;
import java.util.Random;

/** Runs the production allocator, without Minecraft or loader stubs. */
public final class MaterialAllocationTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void equal(int[] expected, int[] actual, String message) {
        check(Arrays.equals(expected, actual), message + ": " + Arrays.toString(actual));
    }

    private static boolean feasible(int[] demand, int[] stock, boolean[][] match, int input) {
        if (input == demand.length) return true;
        if (demand[input] == 0) return feasible(demand, stock, match, input + 1);
        for (int slot = 0; slot < stock.length; slot++) {
            if (!match[input][slot] || stock[slot] == 0) continue;
            stock[slot]--;
            demand[input]--;
            boolean result = feasible(demand, stock, match, input);
            demand[input]++;
            stock[slot]++;
            if (result) return true;
        }
        return false;
    }

    public static void main(String[] args) {
        equal(new int[]{5}, MaterialAllocation.plan(new int[]{2, 3}, new int[]{5}, (i, s) -> true),
                "one stack pays both distinct costs");
        check(MaterialAllocation.plan(new int[]{2, 3}, new int[]{4, 1}, (i, s) -> s == 0) == null,
                "matching the same stack twice must not duplicate its stock");
        equal(new int[]{3, 2, 3}, MaterialAllocation.plan(new int[]{5, 3}, new int[]{3, 2, 4},
                (i, s) -> i == 0 || s == 0), "broad match reroutes for a narrow match");
        equal(new int[]{0, 0}, MaterialAllocation.plan(new int[]{}, new int[]{4, 2}, (i, s) -> false),
                "explicitly empty list remains a valid zero-cost recipe");
        check(MaterialAllocation.plan(new int[]{0}, new int[]{1}, (i, s) -> true) == null, "zero count rejected");
        check(MaterialAllocation.plan(new int[]{-1}, new int[]{1}, (i, s) -> true) == null, "negative cost rejected");
        check(MaterialAllocation.plan(new int[]{1}, new int[]{-1}, (i, s) -> true) == null, "negative stock rejected");
        check(MaterialAllocation.plan(new int[]{Integer.MAX_VALUE, 1}, new int[]{Integer.MAX_VALUE}, (i, s) -> true) == null,
                "total count must not overflow");

        // Cross-check both completeness and the returned deductions against exhaustive
        // search on thousands of small overlapping ingredient/slot graphs.
        Random random = new Random(120);
        for (int trial = 0; trial < 5000; trial++) {
            int[] demand = new int[random.nextInt(5)], stock = new int[random.nextInt(5)];
            boolean[][] match = new boolean[demand.length][stock.length];
            for (int i = 0; i < demand.length; i++) demand[i] = 1 + random.nextInt(2);
            for (int s = 0; s < stock.length; s++) stock[s] = random.nextInt(3);
            for (int i = 0; i < demand.length; i++)
                for (int s = 0; s < stock.length; s++) match[i][s] = random.nextBoolean();
            int[] beforeDemand = demand.clone(), beforeStock = stock.clone();
            boolean possible = feasible(demand.clone(), stock.clone(), match, 0);
            int[] plan = MaterialAllocation.plan(demand, stock, (i, s) -> match[i][s]);
            check(possible == (plan != null), "feasibility mismatch at trial " + trial);
            equal(beforeDemand, demand, "demands are not mutated");
            equal(beforeStock, stock, "stock is not mutated");
            if (plan != null) {
                check(plan.length == stock.length, "one deduction per slot");
                for (int s = 0; s < stock.length; s++)
                    check(plan[s] >= 0 && plan[s] <= stock[s], "deduction exceeds stock");
                check(Arrays.stream(plan).sum() == Arrays.stream(demand).sum(), "exact total deduction");
                check(feasible(demand.clone(), plan.clone(), match, 0), "deductions satisfy the predicates");
            }
        }
        System.out.println("Material allocation: 5000 exhaustive-reference cases passed");
    }
}
