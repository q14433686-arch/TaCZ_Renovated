package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.block.AmmoStorageBlock;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunPegboardBlock;
import com.tacz.guns.block.GunSmithTableBlockA;
import com.tacz.guns.block.GunSmithTableBlockB;
import com.tacz.guns.block.GunSmithTableBlockC;
import com.tacz.guns.block.StatueBlock;
import com.tacz.guns.block.TargetBlock;
import com.tacz.guns.block.entity.AmmoStorageBlockEntity;
import com.tacz.guns.block.entity.GunSmithTableBlockEntity;
import com.tacz.guns.block.entity.GunDisplayCaseBlockEntity;
import com.tacz.guns.block.entity.GunPegboardBlockEntity;
import com.tacz.guns.block.entity.StatueBlockEntity;
import com.tacz.guns.block.entity.TargetBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GunMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> TILE_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GunMod.MOD_ID);

    public static final DeferredBlock<Block> GUN_SMITH_TABLE = BLOCKS.registerBlock(
            "gun_smith_table", GunSmithTableBlockB::new, ModBlocks::wood);
    public static final DeferredBlock<Block> WORKBENCH_111 = BLOCKS.registerBlock(
            "workbench_a", GunSmithTableBlockA::new, ModBlocks::wood);
    public static final DeferredBlock<Block> WORKBENCH_211 = BLOCKS.registerBlock(
            "workbench_b", GunSmithTableBlockB::new, ModBlocks::wood);
    public static final DeferredBlock<Block> WORKBENCH_121 = BLOCKS.registerBlock(
            "workbench_c", GunSmithTableBlockC::new, ModBlocks::wood);

    public static final DeferredBlock<Block> TARGET = BLOCKS.registerBlock(
            "target", TargetBlock::new, ModBlocks::wood);
    public static final DeferredBlock<Block> STATUE = BLOCKS.registerBlock(
            "statue", StatueBlock::new,
            p -> p.sound(BlockSoundSets.STONE).strength(2.0F, 3.0F).noOcclusion().pushReaction(PushReaction.POPPED));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunSmithTableBlockEntity>> GUN_SMITH_TABLE_BE =
            TILE_ENTITIES.register("gun_smith_table", () -> new BlockEntityType<>(
                    GunSmithTableBlockEntity::new,
                    GUN_SMITH_TABLE.get(), WORKBENCH_111.get(), WORKBENCH_211.get(), WORKBENCH_121.get()
            ));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TargetBlockEntity>> TARGET_BE =
            TILE_ENTITIES.register("target", () -> new BlockEntityType<>(TargetBlockEntity::new, TARGET.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StatueBlockEntity>> STATUE_BE =
            TILE_ENTITIES.register("statue", () -> new BlockEntityType<>(StatueBlockEntity::new, STATUE.get()));

    // 1.2.0：三级弹药库（铁/金/钻石）、枪械展示柜、可染色挂板/发光挂板
    public static final DeferredBlock<Block> AMMO_STORAGE = BLOCKS.registerBlock(
            "ammo_storage", p -> new AmmoStorageBlock(AmmoStorageBlock.IRON_CAPACITY_STACKS, storageProps("ammo_storage")));
    public static final DeferredBlock<Block> AMMO_STORAGE_GOLD = BLOCKS.registerBlock(
            "ammo_storage_gold", p -> new AmmoStorageBlock(AmmoStorageBlock.GOLD_CAPACITY_STACKS, storageProps("ammo_storage_gold")));
    public static final DeferredBlock<Block> AMMO_STORAGE_DIAMOND = BLOCKS.registerBlock(
            "ammo_storage_diamond", p -> new AmmoStorageBlock(AmmoStorageBlock.DIAMOND_CAPACITY_STACKS, storageProps("ammo_storage_diamond")));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AmmoStorageBlockEntity>> AMMO_STORAGE_BE =
            TILE_ENTITIES.register("ammo_storage", () -> new BlockEntityType<>(
                    AmmoStorageBlockEntity::new,
                    AMMO_STORAGE.get(), AMMO_STORAGE_GOLD.get(), AMMO_STORAGE_DIAMOND.get()));

    public static final DeferredBlock<Block> GUN_DISPLAY_CASE = BLOCKS.registerBlock(
            "gun_display_case", p -> new GunDisplayCaseBlock(displayProps("gun_display_case").sound(BlockSoundSets.GLASS).strength(0.5f, 1200f)));
    public static final DeferredBlock<Block> GUN_PEGBOARD = BLOCKS.registerBlock(
            "gun_pegboard", p -> new GunPegboardBlock(false, displayProps("gun_pegboard").sound(BlockSoundSets.METAL)));
    public static final DeferredBlock<Block> GLOW_GUN_PEGBOARD = BLOCKS.registerBlock(
            "glow_gun_pegboard", p -> new GunPegboardBlock(true, displayProps("glow_gun_pegboard").sound(BlockSoundSets.METAL)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunDisplayCaseBlockEntity>> GUN_DISPLAY_CASE_BE =
            TILE_ENTITIES.register("gun_display_case", () -> new BlockEntityType<>(GunDisplayCaseBlockEntity::new, GUN_DISPLAY_CASE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunPegboardBlockEntity>> GUN_PEGBOARD_BE =
            TILE_ENTITIES.register("gun_pegboard", () -> new BlockEntityType<>(GunPegboardBlockEntity::new, GUN_PEGBOARD.get(), GLOW_GUN_PEGBOARD.get()));

    public static final TagKey<Block> BULLET_IGNORE_BLOCKS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "bullet_ignore"));

    private static BlockBehaviour.Properties displayProps(String name) {
        return BlockBehaviour.Properties.of().setId(blockKey(name)).strength(5f, 6f).noOcclusion().pushReaction(PushReaction.POPPED);
    }

    private static BlockBehaviour.Properties storageProps(String name) {
        return BlockBehaviour.Properties.of().setId(blockKey(name)).sound(BlockSoundSets.METAL).strength(2f).pushReaction(PushReaction.POPPED);
    }

    private static ResourceKey<Block> blockKey(String name) {
        return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(GunMod.MOD_ID, name));
    }

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        return properties.sound(BlockSoundSets.WOOD).strength(2.0F, 3.0F).noOcclusion().pushReaction(PushReaction.POPPED);
    }
}
