package net.minecraft.core.registries;
import net.minecraft.resources.Identifier;
public final class BuiltInRegistries {
    public static final RecipeRegistry RECIPE_TYPE = new RecipeRegistry();
    public static final class RecipeRegistry {
        public Identifier getKey(Object recipe) { return Identifier.parse("tacz:gun_smith_table_crafting"); }
    }
}
