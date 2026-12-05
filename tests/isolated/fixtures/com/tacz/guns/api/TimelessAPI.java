package com.tacz.guns.api; import java.util.*; import net.minecraft.resources.Identifier;
public class TimelessAPI {public record AmmoIndex(int stackSize){public int getStackSize(){return stackSize;}}
 public static Optional<AmmoIndex> getCommonAmmoIndex(Identifier id){return Optional.of(new AmmoIndex(64));}}
