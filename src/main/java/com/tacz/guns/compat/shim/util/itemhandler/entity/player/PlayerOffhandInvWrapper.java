package com.tacz.guns.compat.shim.util.itemhandler.entity.player;

import com.tacz.guns.compat.shim.util.itemhandler.InvWrapper;
import com.tacz.guns.compat.shim.util.itemhandler.RangedWrapper;
import net.minecraft.world.entity.player.Inventory;

public class PlayerOffhandInvWrapper extends RangedWrapper {
    public PlayerOffhandInvWrapper(Inventory inv) {
        super(new InvWrapper(inv), inv.getNonEquipmentItems().size() + 4, inv.getNonEquipmentItems().size() + 4 + 1);
    }
}