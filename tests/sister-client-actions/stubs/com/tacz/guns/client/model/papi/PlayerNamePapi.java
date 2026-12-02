package com.tacz.guns.client.model.papi;
import java.util.function.Function;
import net.minecraft.world.item.ItemStack;
public class PlayerNamePapi implements Function<ItemStack,String> {
    public static final String NAME = "player_name";
    public String apply(ItemStack stack) { return "local"; }
}
