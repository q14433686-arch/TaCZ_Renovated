package com.tacz.guns.api.event.common;

import com.tacz.guns.api.LogicalSide;
import net.neoforged.bus.api.Event;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 射击完成后触发的通知事件，不可取消。
 *
 * <p>NeoForge 26.2 适配：Fabric 的 {@code EventFactory.createArrayBacked} + {@code BaseEvent}
 * 改为 NeoForge {@code Event}（通过 {@code NeoForge.EVENT_BUS.post} 触发）。</p>
 */
public class GunFirePostEvent extends Event implements KubeJSGunEventPoster<GunFirePostEvent> {
    private final LivingEntity shooter;
    private final ItemStack gunItemStack;
    private final LogicalSide logicalSide;

    public GunFirePostEvent(LivingEntity shooter, ItemStack gunItemStack, LogicalSide side) {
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

    public interface Callback {
        void post(GunFirePostEvent event);
    }
}
