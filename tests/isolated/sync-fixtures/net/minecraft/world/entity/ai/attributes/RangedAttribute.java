package net.minecraft.world.entity.ai.attributes;

public class RangedAttribute extends Attribute {
    public final double min, max;
    public RangedAttribute(String description, double defaultValue, double min, double max) {
        super(description, defaultValue);
        this.min = min;
        this.max = max;
    }
}
