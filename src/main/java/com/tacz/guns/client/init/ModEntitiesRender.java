package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.client.renderer.block.DisplayRackRenderer;
import com.tacz.guns.client.renderer.block.GunSmithTableRenderer;
import com.tacz.guns.client.renderer.block.StatueRenderer;
import com.tacz.guns.client.renderer.block.TargetRenderer;
import com.tacz.guns.client.renderer.entity.EntityBulletRenderer;
import com.tacz.guns.client.renderer.entity.TargetMinecartRenderer;
import com.tacz.guns.init.ModBlocks;
import com.tacz.guns.init.ModEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/**
 * 客户端实体 / 方块实体渲染器登记。
 *
 * <p>NeoForge 26.4 移除了 {@code EntityRenderersEvent.RegisterRenderers}，改用
 * {@link DependentDeferredRegister}（注册表项须是通用注册表的 {@code DeferredHolder}）。
 * 仅由 {@code GunModClient}（客户端入口）调用，不得在通用代码中引用。
 */
public final class ModEntitiesRender {
    private ModEntitiesRender() {
    }

    public static void register(IEventBus modBus) {
        var entityRenderers = DependentDeferredRegister.createEntityRenderers(GunMod.MOD_ID);
        entityRenderers.registerRenderer(ModEntities.BULLET, EntityBulletRenderer::new);
        entityRenderers.registerRenderer(ModEntities.TARGET_MINECART, TargetMinecartRenderer::new);
        entityRenderers.register(modBus);

        var blockEntityRenderers = DependentDeferredRegister.createBlockEntityRenderers(GunMod.MOD_ID);
        blockEntityRenderers.registerRenderer(ModBlocks.GUN_SMITH_TABLE_BE, GunSmithTableRenderer::new);
        blockEntityRenderers.registerRenderer(ModBlocks.TARGET_BE, TargetRenderer::new);
        blockEntityRenderers.registerRenderer(ModBlocks.STATUE_BE, StatueRenderer::new);
        // 1.2.0：展示柜与挂板共用渲染器（染色见 ClientSetupEvent#onRegisterBlockTintSources，
        // 选中格描边见 DisplayRackHighlight）。
        blockEntityRenderers.registerRenderer(ModBlocks.GUN_DISPLAY_CASE_BE, DisplayRackRenderer::new);
        blockEntityRenderers.registerRenderer(ModBlocks.GUN_PEGBOARD_BE, DisplayRackRenderer::new);
        blockEntityRenderers.register(modBus);
    }
}
