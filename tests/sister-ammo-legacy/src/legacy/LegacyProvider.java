package legacy;
import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.item.ammo.AmmoSourceProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
/** Compiled against the old interfaces, then loaded with the production interfaces. */
public final class LegacyProvider implements AmmoSourceProvider {
    @Override public AmmoSource findAmmoSource(LivingEntity shooter, ItemStack gun) {
        return new AmmoSource() {
            @Override public boolean hasAmmo(LivingEntity entity, ItemStack stack) { return true; }
            @Override public int consumeAmmo(LivingEntity entity, ItemStack stack, int amount) { return amount; }
        };
    }
}
