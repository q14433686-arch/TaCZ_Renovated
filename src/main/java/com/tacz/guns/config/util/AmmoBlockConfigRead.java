package com.tacz.guns.config.util;

import com.tacz.guns.GunMod;
import com.tacz.guns.config.common.AmmoConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class AmmoBlockConfigRead {
    private static volatile BlockList passThroughBlocks = new BlockList(Set.of(), List.of());
    private static volatile BlockList destroyBlocks = new BlockList(Set.of(), List.of());

    private AmmoBlockConfigRead() {
    }

    public static void init() {
        // Only migrate the exact obsolete default; never rewrite a player's custom selection.
        if (List.of("#forge:glass", "#forge:glass_panes").equals(AmmoConfig.DESTROY_BLOCKS.get())) {
            AmmoConfig.DESTROY_BLOCKS.set(new java.util.ArrayList<>(AmmoConfig.DEFAULT_DESTROY_BLOCKS));
            AmmoConfig.DESTROY_BLOCKS.save();
        }
        passThroughBlocks = readBlockList(AmmoConfig.PASS_THROUGH_BLOCKS.get(), "PassThroughBlocks");
        destroyBlocks = readBlockList(AmmoConfig.DESTROY_BLOCKS.get(), "DestroyBlocks");
    }

    public static boolean canPassThrough(BlockState state) {
        return passThroughBlocks.matches(state);
    }

    public static boolean canDestroy(BlockState state) {
        return destroyBlocks.matches(state);
    }

    private static BlockList readBlockList(List<? extends String> entries, String configName) {
        // Config events can precede modded block registration. Retain identifiers
        // instead of resolving to Block objects too early; tags also stay live across reloads.
        Set<Identifier> blocks = new HashSet<>();
        Set<TagKey<Block>> tags = new LinkedHashSet<>();
        for (String entry : entries) {
            String value = entry.trim();
            boolean isTag = value.startsWith("#");
            String name = isTag ? value.substring(1) : value;
            Identifier id = name.isEmpty() ? null : Identifier.tryParse(name);
            if (id == null) {
                GunMod.LOGGER.warn("Ignoring invalid block ID or tag '{}' in ammo.{}", entry, configName);
                continue;
            }
            if (isTag) {
                // 配置加载时 tag 尚未绑定，缓存 TagKey 可随数据包重载自动匹配新内容。
                tags.add(TagKey.create(Registries.BLOCK, id));
            } else {
                blocks.add(id);
            }
        }
        return new BlockList(Set.copyOf(blocks), List.copyOf(tags));
    }

    private record BlockList(Set<Identifier> blocks, List<TagKey<Block>> tags) {
        private boolean matches(BlockState state) {
            // getResourceKey avoids the defaulted registry returning air for unknown blocks.
            if (BuiltInRegistries.BLOCK.getResourceKey(state.getBlock())
                    .map(key -> blocks.contains(key.identifier())).orElse(false)) {
                return true;
            }
            for (TagKey<Block> tag : tags) {
                if (state.is(tag)) {
                    return true;
                }
            }
            return false;
        }
    }
}
