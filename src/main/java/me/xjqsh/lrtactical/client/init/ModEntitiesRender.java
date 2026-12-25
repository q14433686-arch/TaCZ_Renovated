package me.xjqsh.lrtactical.client.init;

import me.xjqsh.lrtactical.EquipmentMod;
import me.xjqsh.lrtactical.api.item.ILrItemExtension;
import com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry;
import me.xjqsh.lrtactical.client.overlay.BlindnessOverlay;
import me.xjqsh.lrtactical.client.overlay.UsingProgressOverlay;
import me.xjqsh.lrtactical.client.particle.SmokeCloudParticle;
import me.xjqsh.lrtactical.client.renderer.entity.ThrowableEntityRenderer;
import me.xjqsh.lrtactical.client.resource.LrClientAssetsManager;
import me.xjqsh.lrtactical.entity.EffectCloudGrenadeEntity;
import me.xjqsh.lrtactical.entity.GrenadeEntity;
import me.xjqsh.lrtactical.entity.SmokeGrenadeEntity;
import me.xjqsh.lrtactical.entity.StickyGrenadeEntity;
import me.xjqsh.lrtactical.entity.StunGrenadeEntity;
import me.xjqsh.lrtactical.entity.sp.SpEffectCloudEntity;
import me.xjqsh.lrtactical.init.ModEntities;
import me.xjqsh.lrtactical.init.ModItems;
import me.xjqsh.lrtactical.init.ModParticleTypes;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import me.xjqsh.lrtactical.client.particle.SmokeCloudParticle;
import me.xjqsh.lrtactical.init.ModParticleTypes;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;

/**
 * LR 客户端注册面（WP-LR2：refab 的显式调用链 → NeoForge 事件形态）。
 *
 * <p>各事件方法由 {@code LrClientEvents} 转调；{@link #registerItemRenderers()} 则由
 * tacz 的 {@code GunModClient} 在 {@code FMLClientSetupEvent.enqueueWork} 中调用——
 * 26.1.2 LR2 的注册时序教训：
 * 构造期调用时 DeferredRegister 字段尚未填充，注册静默跳过。
 */
public final class ModEntitiesRender {
    private ModEntitiesRender() {
    }

    /**
     * 客户端实体渲染器与粒子工厂（NeoForge 26.4）。物品模型类型由 {@code ClientItemModelTypes} 统一注册。
     * 由 {@code GunModClient} 在构造期调用；取代已移除的 RegisterRenderers / RegisterParticleProvidersEvent。
     */
    public static void register(IEventBus modBus) {
        var entityRenderers = DependentDeferredRegister.createEntityRenderers(EquipmentMod.MOD_ID);
        entityRenderers.registerRenderer(ModEntities.GRENADE, ThrowableEntityRenderer::new);
        entityRenderers.registerRenderer(ModEntities.STICKY_GRENADE, ThrowableEntityRenderer::new);
        entityRenderers.registerRenderer(ModEntities.SMOKE_GRENADE, ThrowableEntityRenderer::new);
        entityRenderers.registerRenderer(ModEntities.EFFECT_CLOUD_GRENADE, ThrowableEntityRenderer::new);
        entityRenderers.registerRenderer(ModEntities.STUN_GRENADE, ThrowableEntityRenderer::new);
        // 效果云本体不绘制模型，但必须注册渲染器（否则进入视野即 NPE）。
        entityRenderers.registerRenderer(ModEntities.SP_EFFECT_CLOUD, NoopRenderer::new);
        entityRenderers.register(modBus);

        var particles = DependentDeferredRegister.createParticleProviders(EquipmentMod.MOD_ID);
        particles.registerSpriteRegistration(ModParticleTypes.SMOKE_CLOUD,
                spriteSet -> new SmokeCloudParticle.Provider(spriteSet));
        particles.register(modBus);
    }

    /** Called by the central client setup after the TaCZ asset listeners are registered. */
    public static void onAddClientReloadListeners(AddClientReloadListenersEvent event) {
        LrClientAssetsManager.INSTANCE.reloadAndRegister(event);
    }

    /**
     * HUD 覆盖层。registerAboveAll 语义 = Fabric addLast（画在既有元素之上）；
     * 致盲遮罩最后注册，盖住包括物品栏/血条在内的全部 HUD（玩法语义，见 refab 注释）。
     */
    public static void onRegisterGuiLayers(RegisterHudLayersEvent event) {
        event.registerAboveAll(EquipmentMod.id("using_progress"), graphics ->
                UsingProgressOverlay.render(graphics, net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks()));
        event.registerAboveAll(EquipmentMod.id("blindness"), graphics ->
                BlindnessOverlay.render(graphics, net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks()));
    }

    /** 物品渲染器登记——必须在 FMLClientSetupEvent.enqueueWork 之后（r29）。 */
    public static void registerItemRenderers() {
        register(ModItems.MELEE.get());
        register(ModItems.THROWABLE.get());
        register(ModItems.CONSUMABLE.get());
        register(ModItems.FLASH_SHIELD.get());
    }

    private static void register(Item item) {
        if (item instanceof ILrItemExtension ext) {
            var renderer = ext.getCustomRenderer();
            if (renderer != null) {
                BuiltinItemRendererRegistry.INSTANCE.register(item, renderer);
            }
        }
    }
}
