package com.tacz.guns.api.event.common;

import com.tacz.guns.api.LogicalSide;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 枪械单次击发的事件。{@link GunShootEvent} 每次扣动扳机触发一次，连发则可能多次触发本事件。
 * 服务端在弹药校验和扣弹前触发，可以取消。成功击发通知请监听 {@link GunFirePostEvent}。
 */
public class GunFireEvent extends Event implements KubeJSGunEventPoster<GunFireEvent>, ICancellableEvent {
    private final LivingEntity shooter;
    private final ItemStack gunItemStack;
    private final LogicalSide logicalSide;


    public interface Callback {
        void post(GunFireEvent event);
    }

    public GunFireEvent(LivingEntity shooter, ItemStack gunItemStack, LogicalSide side) {
        this.shooter = shooter;
        this.gunItemStack = gunItemStack;
        this.logicalSide = side;
        postEventToKubeJS(this);
    }

    public LivingEntity getShooter() {
        return shooter;
    }

    public ItemStack getGunItemStack() {
        return gunItemStack;
    }

    public LogicalSide getLogicalSide() {
        return logicalSide;
    }
}
