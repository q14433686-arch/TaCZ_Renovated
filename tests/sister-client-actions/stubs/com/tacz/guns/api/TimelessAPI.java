package com.tacz.guns.api;
import java.util.Optional;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
public class TimelessAPI {
    public static GunData data = new GunData();
    public static GunDisplayInstance display = new GunDisplayInstance();
    public static boolean noDisplay, noCommonIndex;
    public static Optional<ClientGunIndex> getClientGunIndex(Identifier id) { return Optional.of(new ClientGunIndex(data)); }
    public static Optional<CommonGunIndex> getCommonGunIndex(Identifier id) { return noCommonIndex ? Optional.empty() : Optional.of(new CommonGunIndex(data)); }
    public static Optional<GunDisplayInstance> getGunDisplay(ItemStack stack) {
        return !noDisplay && stack.getItem() instanceof IGun ? Optional.of(display) : Optional.empty();
    }
}
