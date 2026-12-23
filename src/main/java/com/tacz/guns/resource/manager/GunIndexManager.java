package com.tacz.guns.resource.manager;

import com.google.gson.JsonElement;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.network.DataType;
import net.minecraft.resources.Identifier;

/**
 * Gun index manager (1.2.0, sister-aligned): refines the network wire form so the synced gun
 * index carries the server-computed {@code has_unload_ammo_script} capability instead of a pack's
 * self-reported value. Logic scripts are never synced.
 *
 * <p>Ported from the sister line's {@code GunIndexManager} ({@code 05232859}). The client-side
 * consumption of the synced field and {@code CommonGunIndex.canUnloadAmmo()} land in a later
 * batch — see docs/records/PORT_120_TO_12111_20261223.md.</p>
 */
public class GunIndexManager extends CommonDataManager<CommonGunIndex> {
    public GunIndexManager() {
        super(DataType.GUN_INDEX, CommonGunIndex.class, CommonAssetsManager.GSON, "index/guns", "GunIndexLoader");
    }

    @Override
    protected String toNetwork(Identifier id, JsonElement element) {
        var index = getData(id);
        if (!element.isJsonObject()) {
            return super.toNetwork(id, element);
        }
        // Never sync logic scripts. Disregard a pack's self-reported capability on the server.
        var synced = element.getAsJsonObject().deepCopy();
        synced.addProperty("has_unload_ammo_script", index != null && index.hasUnloadAmmoScript());
        return synced.toString();
    }
}