package com.tacz.guns.api.event.common;
import com.tacz.guns.api.LogicalSide;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
public class GunReloadEvent {
    private boolean canceled;
    public GunReloadEvent(LivingEntity e, ItemStack s, LogicalSide side) { }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean value) { canceled = value; }
}
