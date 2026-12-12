package me.shedaniel.rei.api.common.util;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
public final class EntryIngredients {
    public static EntryIngredient of(Object value) { return new EntryIngredient(value); }
    public static EntryIngredient ofIngredient(Object value) { return new EntryIngredient(value); }
}
