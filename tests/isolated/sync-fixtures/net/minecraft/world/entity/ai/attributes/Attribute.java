package net.minecraft.world.entity.ai.attributes;

public class Attribute {
    public final String description;
    public final double defaultValue;
    public boolean syncable;
    public Attribute(String description, double defaultValue) {
        this.description = description;
        this.defaultValue = defaultValue;
    }
    public Attribute setSyncable(boolean syncable) {
        this.syncable = syncable;
        return this;
    }
}
