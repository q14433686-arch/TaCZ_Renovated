package me.shedaniel.rei.api.common.entry;
public record EntryIngredient(Object value) { public static EntryIngredient empty() { return new EntryIngredient(null); } }
