package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.entity.sync.core.DataHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * Evidence: AttachmentType.builder(Supplier)#build, revalidated in NeoForge 26.2.0.64 sources.
 * Capability registration: RegisterCapabilitiesEvent#registerBlockEntity(BlockCapability,
 * BlockEntityType, ICapabilityProvider) + Capabilities.Item.BLOCK = BlockCapability
 * &lt;ResourceHandler&lt;ItemResource&gt;, Direction&gt;, revalidated in NeoForge 26.2.x sources.
 */
public class CapabilityRegistry {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GunMod.MOD_ID);

    public static final Supplier<AttachmentType<DataHolder>> DATA_HOLDER = ATTACHMENT_TYPES.register(
            "synced_entity_data",
            () -> AttachmentType.builder(DataHolder::new).build()
    );

    /**
     * Hopper/funnel automation for the ammo storage: exposes the bulk inventory as the
     * NeoForge item-resource transfer handler (Fabric sister: SidedStorageBlockEntity).
     */
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlocks.AMMO_STORAGE_BE.get(),
                (be, side) -> be.getItemStorage(side));
    }
}
