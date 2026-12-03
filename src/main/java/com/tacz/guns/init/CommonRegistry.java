package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.advancement.TargetHitTrigger;
import com.tacz.guns.entity.sync.ModSyncedEntityData;
import com.tacz.guns.resource.GunPackLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

/**
 * Mod-bus listeners are registered from {@link com.tacz.guns.GunMod} via {@code addListener}.
 * Evidence: AddPackFindersEvent implements IModBusEvent ②; EntityAttributeModificationEvent implements IModBusEvent ②.
 */
public final class CommonRegistry {
    private static final Marker MARKER = MarkerFactory.getMarker("CommonRegistry");
    private static boolean LOAD_COMPLETE = false;

    private CommonRegistry() {
    }

    public static void registerCriteria(RegisterEvent event) {
        // NeoForge unfreezes registries for RegisterEvent and freezes them again
        // before FMLCommonSetupEvent. Preserve the shared instances used by the
        // hit/refit callers and by the advancement registry.
        event.register(Registries.TRIGGER_TYPE, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "target_hit"), TargetHitTrigger.INSTANCE);
            registry.register(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "gun_refit"), GunRefitTrigger.INSTANCE);
        });
    }

    public static void onSetupEvent(FMLCommonSetupEvent event) {
        event.enqueueWork(ModSyncedEntityData::init);
    }

    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        LOAD_COMPLETE = true;
    }

    public static boolean isLoadComplete() {
        return LOAD_COMPLETE;
    }

    public static void registerAttributes(EntityAttributeModificationEvent event) {
        event.getTypes().forEach(type -> event.add(type, ModAttributes.BULLET_RESISTANCE));
    }

    public static void onAddPackFinders(AddPackFindersEvent event) {
        // 1.2.0：按事件自身的 PackType 生成仓库（两个仓库在集成服务端并存），
        // 不再用「可被后一次事件覆盖」的单例字段。
        PackType type = event.getPackType();
        GunMod.LOGGER.info(MARKER, "onAddPackFinders called with packType={}", type);
        event.addRepositorySource(GunPackLoader.forType(type));
    }
}
