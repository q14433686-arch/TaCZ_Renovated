package net.minecraft.world.item.component;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
public final class CustomData { public static void update(Object key, ItemStack stack, Consumer<CompoundTag> action) { action.accept(new CompoundTag()); } }
