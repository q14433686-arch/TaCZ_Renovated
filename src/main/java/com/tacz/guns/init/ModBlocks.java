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

    // 挂板（墙挂展示架）。glowing 变体发光（lightLevel 在方块构造内设）。props 近似（木质感），行为不依赖精确 props。
    public static final DeferredBlock<Block> GUN_PEGBOARD = BLOCKS.registerBlock(
            "gun_pegboard", props -> new GunPegboardBlock(false, props), ModBlocks::wood);
    public static final DeferredBlock<Block> GLOW_GUN_PEGBOARD = BLOCKS.registerBlock(
            "glow_gun_pegboard", props -> new GunPegboardBlock(true, props), ModBlocks::wood);

    // 展示柜（玻璃展示框，多方块可连接成墙）。props 近似（木质感），行为不依赖精确 props。
    public static final DeferredBlock<Block> GUN_DISPLAY_CASE = BLOCKS.registerBlock(
            "gun_display_case", GunDisplayCaseBlock::new, ModBlocks::wood);

    // 弹药库（ammo storage）。metal 质感，容量按变体固定（iron/gold/diamond）。姊妹用 strength(2f)，此处近似 (2,3)。
    public static final DeferredBlock<Block> AMMO_STORAGE = BLOCKS.registerBlock(
            "ammo_storage", props -> new AmmoStorageBlock(AmmoStorageBlock.IRON_CAPACITY_STACKS, props), ModBlocks::ammoStorage);
    public static final DeferredBlock<Block> AMMO_STORAGE_GOLD = BLOCKS.registerBlock(
            "ammo_storage_gold", props -> new AmmoStorageBlock(AmmoStorageBlock.GOLD_CAPACITY_STACKS, props), ModBlocks::ammoStorage);
    public static final DeferredBlock<Block> AMMO_STORAGE_DIAMOND = BLOCKS.registerBlock(
            "ammo_storage_diamond", props -> new AmmoStorageBlock(AmmoStorageBlock.DIAMOND_CAPACITY_STACKS, props), ModBlocks::ammoStorage);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunSmithTableBlockEntity>> GUN_SMITH_TABLE_BE =
            TILE_ENTITIES.register("gun_smith_table", () -> new BlockEntityType<>(
                    GunSmithTableBlockEntity::new,
                    GUN_SMITH_TABLE.get(), WORKBENCH_111.get(), WORKBENCH_211.get(), WORKBENCH_121.get()
            ));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TargetBlockEntity>> TARGET_BE =
            TILE_ENTITIES.register("target", () -> new BlockEntityType<>(TargetBlockEntity::new, TARGET.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StatueBlockEntity>> STATUE_BE =
            TILE_ENTITIES.register("statue", () -> new BlockEntityType<>(StatueBlockEntity::new, STATUE.get()));
    // GUN_PEGBOARD 与 GLOW_GUN_PEGBOARD 共享同一 BlockEntityType（姊妹 FabricBlockEntityTypeBuilder 同此）。
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunPegboardBlockEntity>> GUN_PEGBOARD_BE =
            TILE_ENTITIES.register("gun_pegboard", () -> new BlockEntityType<>(GunPegboardBlockEntity::new, GUN_PEGBOARD.get(), GLOW_GUN_PEGBOARD.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GunDisplayCaseBlockEntity>> GUN_DISPLAY_CASE_BE =
            TILE_ENTITIES.register("gun_display_case", () -> new BlockEntityType<>(GunDisplayCaseBlockEntity::new, GUN_DISPLAY_CASE.get()));
    // 弹药库三个变体共享同一 BlockEntityType（姊妹 FabricBlockEntityTypeBuilder 同此）。
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AmmoStorageBlockEntity>> AMMO_STORAGE_BE =
            TILE_ENTITIES.register("ammo_storage", () -> new BlockEntityType<>(AmmoStorageBlockEntity::new,
                    AMMO_STORAGE.get(), AMMO_STORAGE_GOLD.get(), AMMO_STORAGE_DIAMOND.get()));

    public static final TagKey<Block> BULLET_IGNORE_BLOCKS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "bullet_ignore"));

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.WOOD).strength(2.0F, 3.0F).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties ammoStorage(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.METAL).strength(2.0F, 3.0F).pushReaction(PushReaction.DESTROY);
    }
}
