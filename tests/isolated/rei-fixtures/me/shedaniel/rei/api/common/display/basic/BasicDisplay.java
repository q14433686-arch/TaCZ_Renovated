package me.shedaniel.rei.api.common.display.basic;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import net.minecraft.resources.Identifier;
import java.util.List;
import java.util.Optional;
public abstract class BasicDisplay {
    private final List<EntryIngredient> inputs, outputs; private final Optional<Identifier> location;
    public BasicDisplay(List<EntryIngredient> inputs, List<EntryIngredient> outputs, Optional<Identifier> location) {
        this.inputs=inputs; this.outputs=outputs; this.location=location;
    }
    public List<EntryIngredient> getInputEntries() { return inputs; }
    public List<EntryIngredient> getOutputEntries() { return outputs; }
    public Optional<Identifier> getDisplayLocation() { return location; }
    public abstract CategoryIdentifier<?> getCategoryIdentifier();
    public abstract DisplaySerializer<?> getSerializer();
}
