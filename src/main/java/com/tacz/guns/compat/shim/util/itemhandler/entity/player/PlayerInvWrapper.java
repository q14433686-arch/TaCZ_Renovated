package com.tacz.guns.compat.shim.util.itemhandler.entity.player;

import com.tacz.guns.compat.shim.util.itemhandler.CombinedInvWrapper;
import net.minecraft.world.entity.player.Inventory;

public class PlayerInvWrapper extends CombinedInvWrapper {
    public PlayerInvWrapper(Inventory inv) {
        super(new PlayerMainInvWrapper(inv), new PlayerArmorInvWrapper(inv), new PlayerOffhandInvWrapper(inv));
    }
}