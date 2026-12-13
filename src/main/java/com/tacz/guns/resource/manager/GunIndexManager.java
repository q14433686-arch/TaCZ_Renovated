package com.tacz.guns.resource.manager;

import com.google.gson.JsonElement;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.network.DataType;
import net.minecraft.resources.Identifier;

/** Synchronizes the server's actual Lua capability, not a gun pack's self-reported hint. */
public final class GunIndexManager extends CommonDataManager<CommonGunIndex> {
    public GunIndexManager() {
        super(DataType.GUN_INDEX, CommonGunIndex.class, CommonAssetsManager.GSON, "index/guns", "GunIndexLoader");
    }

    @Override
    protected String toNetwork(Identifier id, JsonElement element) {
        if (!element.isJsonObject()) {
            return super.toNetwork(id, element);
        }
        var synced = element.getAsJsonObject().deepCopy();
        CommonGunIndex index = getData(id);
        synced.addProperty("has_unload_ammo_script", index != null && index.hasUnloadAmmoScript());
        return synced.toString();
    }
}
