package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.entity.sync.core.DataHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * Evidence: AttachmentType.builder(Supplier)#build, revalidated in NeoForge 26.2.0.64 sources.
 */
public class CapabilityRegistry {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GunMod.MOD_ID);

    public static final Supplier<AttachmentType<DataHolder>> DATA_HOLDER = ATTACHMENT_TYPES.register(
            "synced_entity_data",
            () -> AttachmentType.builder(DataHolder::new).build()
    );

    /**
     * 1.2.0 弹药库交互的冷却/累计状态。姊妹线走 {@code IEntityPersistentData} mixin 门面的
     * {@code CompoundTag}；本线没有该门面，改用带序列化器的 NeoForge attachment 存同一份键值。
     * 证据：AttachmentType.Builder#serialize(IAttachmentSerializer)、IAttachmentSerializer#read/write
     * （NeoForge 26.3.x 源码）。
     */
    public static final Supplier<AttachmentType<CompoundTag>> PERSISTENT_DATA = ATTACHMENT_TYPES.register(
            "persistent_data",
            () -> AttachmentType.builder(CompoundTag::new)
                    .serialize(new IAttachmentSerializer<CompoundTag>() {
                        @Override
                        public CompoundTag read(IAttachmentHolder holder, ValueInput input) {
                            return input.read("data", CompoundTag.CODEC).orElseGet(CompoundTag::new);
                        }

                        @Override
                        public boolean write(CompoundTag attachment, ValueOutput output) {
                            output.store("data", CompoundTag.CODEC, attachment);
                            return true;
                        }
                    })
                    .build()
    );

    /**
     * 弹药库方块实体的物品 Transfer API 能力（姊妹线 Fabric {@code SidedStorageBlockEntity} 的等价物）。
     * 证据：RegisterCapabilitiesEvent#registerBlockEntity(BlockCapability, BlockEntityType, ICapabilityProvider)、
     * Capabilities.ItemHandler.BLOCK = BlockCapability&lt;ResourceHandler&lt;ItemResource&gt;, Direction&gt;
     * （NeoForge 26.3.x 源码）。
     */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlocks.AMMO_STORAGE_BE.get(),
                (storage, side) -> storage.getItemStorage(side));
    }
}
