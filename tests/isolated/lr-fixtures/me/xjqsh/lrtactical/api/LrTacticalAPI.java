package me.xjqsh.lrtactical.api;
import java.util.Optional;
import me.xjqsh.lrtactical.client.resource.display.MeleeDisplayInstance;
import net.minecraft.world.item.ItemStack;
public final class LrTacticalAPI {
 public static MeleeDisplayInstance predictedDisplay;
 public static Optional<MeleeDisplayInstance> getMeleeDisplay(ItemStack stack){return Optional.ofNullable(predictedDisplay);}
}
