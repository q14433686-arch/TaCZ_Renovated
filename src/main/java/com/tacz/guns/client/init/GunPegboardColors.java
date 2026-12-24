package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.block.entity.GunPegboardBlockEntity;
import com.tacz.guns.init.ModBlocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * 1.2.0 染色 tint：对齐姊妹 {@code client/init/GunPegboardColors}（Fabric ColorProviderRegistry.BLOCK +
 * FabricBlockView#getBlockEntityRenderData）。NeoForge 等价物：RegisterColorHandlersEvent.Block +
 * BlockColor，直接从方块实体读染色（姊妹把颜色塞进 render data，NeoForge 读 BE#getColor）。
 * 只作用于 dyed=true 的挂板模型（tintindex=0），普通挂板模型无 tintindex 不受影响。
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class GunPegboardColors {
    private GunPegboardColors() {
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, view, pos, tint) -> {
            if (view == null || pos == null) {
                return -1;
            }
            if (view.getBlockEntity(pos) instanceof GunPegboardBlockEntity board && board.getColor() >= 0) {
                return 0xff000000 | board.getColor();
            }
            return -1;
        }, ModBlocks.GUN_PEGBOARD.get(), ModBlocks.GLOW_GUN_PEGBOARD.get());
    }
}