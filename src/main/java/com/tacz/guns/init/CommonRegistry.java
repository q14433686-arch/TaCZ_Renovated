package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.advancement.TargetHitTrigger;
import com.tacz.guns.entity.sync.ModSyncedEntityData;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import com.tacz.guns.resource.GunPackLoader;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import net.minecraft.server.packs.PackType;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;

/**
 * Mod-bus listeners are registered from {@link com.tacz.guns.GunMod} via {@code addListener}.
 * Evidence: AddPackFindersEvent implements IModBusEvent ②; EntityAttributeModificationEvent implements IModBusEvent ②.
 */
public final class CommonRegistry {
    private static final Marker MARKER = MarkerFactory.getMarker("CommonRegistry");
    private static boolean LOAD_COMPLETE = false;

    private CommonRegistry() {
    }

    public static void onSetupEvent(FMLCommonSetupEvent event) {
        event.enqueueWork(ModSyncedEntityData::init);
        // 1.2.0：两个自定义进度触发器（姊妹线在 onSetupEvent() 里直接 Registry.register）。
        // 本线同样在 common setup 的主线程阶段写 BuiltInRegistries.TRIGGER_TYPES。
        event.enqueueWork(() -> {
            Registry.register(BuiltInRegistries.TRIGGER_TYPES,
                    Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "target_hit"), TargetHitTrigger.INSTANCE);
            Registry.register(BuiltInRegistries.TRIGGER_TYPES,
                    Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "gun_refit"), GunRefitTrigger.INSTANCE);
        });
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
