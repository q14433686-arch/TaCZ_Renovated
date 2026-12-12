package com.tacz.guns.crafting;
import net.minecraft.resources.Identifier;
import java.util.List;
public final class GunSmithTableRecipe {
    private final Identifier id; private final List<GunSmithTableIngredient> inputs; private final Object output;
    public GunSmithTableRecipe(Identifier id, List<GunSmithTableIngredient> inputs, Object output) { this.id=id; this.inputs=inputs; this.output=output; }
    public Identifier getId() { return id; }
    public List<GunSmithTableIngredient> getInputs() { return inputs; }
    public Object getOutput() { return output; }
}
