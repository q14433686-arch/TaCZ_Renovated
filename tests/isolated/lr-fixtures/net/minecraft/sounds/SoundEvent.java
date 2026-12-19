package net.minecraft.sounds;
import net.minecraft.resources.Identifier;
public record SoundEvent(Identifier id) {
 public static SoundEvent createVariableRangeEvent(Identifier id){return new SoundEvent(id);}
}
