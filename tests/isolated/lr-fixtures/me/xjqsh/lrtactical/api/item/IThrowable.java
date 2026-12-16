package me.xjqsh.lrtactical.api.item;
import java.util.Optional; import net.minecraft.world.item.ItemStack;
public interface IThrowable {
 Optional<Index> getThrowableIndex(ItemStack stack);
 record Index(Data data) { public Data getData() { return data; } }
 record Data(int prepareTime) { public int getPrepareTime() { return prepareTime; } }
}
