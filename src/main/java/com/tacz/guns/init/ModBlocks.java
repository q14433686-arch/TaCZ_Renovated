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
import com.tacz.guns.block.entity.GunDisplayCaseBlockEntity;
import com.tacz.guns.block.entity.GunPegboardBlockEntity;
import com.tacz.guns.block.entity.GunSmithTableBlockEntity;
import com.tacz.guns.block.entity.StatueBlockEntity;
import com.tacz.guns.block.entity.TargetBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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
            p -> p.sound(SoundType.STONE).strength(2.0F, 3.0F).noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunSmithTableBlockEntity>> GUN_SMITH_TABLE_BE =
            TILE_ENTITIES.register("gun_smith_table", () -> new BlockEntityType<>(
                    GunSmithTableBlockEntity::new,
                    GUN_SMITH_TABLE.get(), WORKBENCH_111.get(), WORKBENCH_211.get(), WORKBENCH_121.get()
            ));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TargetBlockEntity>> TARGET_BE =
            TILE_ENTITIES.register("target", () -> new BlockEntityType<>(TargetBlockEntity::new, TARGET.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StatueBlockEntity>> STATUE_BE =
            TILE_ENTITIES.register("statue", () -> new BlockEntityType<>(StatueBlockEntity::new, STATUE.get()));

    public static final DeferredBlock<Block> AMMO_STORAGE = BLOCKS.registerBlock(
            "ammo_storage", p -> new AmmoStorageBlock(AmmoStorageBlock.IRON_CAPACITY_STACKS, p), ModBlocks::metal);
    public static final DeferredBlock<Block> AMMO_STORAGE_GOLD = BLOCKS.registerBlock(
            "ammo_storage_gold", p -> new AmmoStorageBlock(AmmoStorageBlock.GOLD_CAPACITY_STACKS, p), ModBlocks::metal);
    public static final DeferredBlock<Block> AMMO_STORAGE_DIAMOND = BLOCKS.registerBlock(
            "ammo_storage_diamond", p -> new AmmoStorageBlock(AmmoStorageBlock.DIAMOND_CAPACITY_STACKS, p), ModBlocks::metal);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AmmoStorageBlockEntity>> AMMO_STORAGE_BE =
            TILE_ENTITIES.register("ammo_storage", () -> new BlockEntityType<>(AmmoStorageBlockEntity::new,
                    AMMO_STORAGE.get(), AMMO_STORAGE_GOLD.get(), AMMO_STORAGE_DIAMOND.get()));

    // Sister gap-3 display case + gun pegboard: properties verbatim from sister ModBlocks
    // displayProperties (metal/sound, 5f/6f, noOcclusion, DESTROY push) with the case's
    // blast-resistant glass override.
    public static final DeferredBlock<Block> GUN_DISPLAY_CASE = BLOCKS.registerBlock(
            "gun_display_case", GunDisplayCaseBlock::new,
            p -> p.sound(SoundType.GLASS).strength(0.5F, 1200.0F).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<Block> GUN_PEGBOARD = BLOCKS.registerBlock(
            "gun_pegboard", p -> new GunPegboardBlock(false, p), ModBlocks::display);
    public static final DeferredBlock<Block> GLOW_GUN_PEGBOARD = BLOCKS.registerBlock(
            "glow_gun_pegboard", p -> new GunPegboardBlock(true, p), ModBlocks::display);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunDisplayCaseBlockEntity>> GUN_DISPLAY_CASE_BE =
            TILE_ENTITIES.register("gun_display_case", () -> new BlockEntityType<>(GunDisplayCaseBlockEntity::new,
                    GUN_DISPLAY_CASE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunPegboardBlockEntity>> GUN_PEGBOARD_BE =
            TILE_ENTITIES.register("gun_pegboard", () -> new BlockEntityType<>(GunPegboardBlockEntity::new,
                    GUN_PEGBOARD.get(), GLOW_GUN_PEGBOARD.get()));

    public static final TagKey<Block> BULLET_IGNORE_BLOCKS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "bullet_ignore"));

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.WOOD).strength(2.0F, 3.0F).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    /** Sister ammo storage properties: metal sound, 2f strength, DESTROY push reaction. */
    private static BlockBehaviour.Properties metal(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.METAL).strength(2.0F).pushReaction(PushReaction.DESTROY);
    }

    /** Sister displayProperties: metal sound, 5f/6f strength, noOcclusion, DESTROY push. */
    private static BlockBehaviour.Properties display(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.METAL).strength(5.0F, 6.0F).noOcclusion().pushReaction(PushReaction.DESTROY);
    }
}
