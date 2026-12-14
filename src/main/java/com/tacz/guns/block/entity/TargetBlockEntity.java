package com.tacz.guns.block.entity;

import com.mojang.authlib.GameProfile;
import com.tacz.guns.block.TargetBlock;
import com.tacz.guns.config.common.OtherConfig;
import com.tacz.guns.init.ModBlocks;
import com.tacz.guns.init.ModSounds;
import com.tacz.guns.util.TargetOwnerProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Nameable;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import static com.tacz.guns.block.TargetBlock.OUTPUT_POWER;
import static com.tacz.guns.block.TargetBlock.STAND;

public class TargetBlockEntity extends BlockEntity implements Nameable {
    /**
     * 标靶复位时间，暂定为 5 秒
     */
    private static final int RESET_TIME = 5 * 20;
    /** 与原生头颅同一键、同一 CODEC：既能只存名字，也能存「名字 + UUID + 皮肤属性」。 */
    private static final String PROFILE_TAG = "profile";
    private static final String ALTERNATE_PROFILE_TAG = "OwnerProfile";
    /** 本分支 26.2 早期的扁平键（PR #115），以及上游 1.20.1 的复合标签；只读不写。 */
    private static final String LEGACY_OWNER_UUID_TAG = "owner_uuid";
    private static final String OWNER_NAME_TAG = "owner_name";
    private static final String LEGACY_OWNER_TAG = "Owner";
    private static final String CUSTOM_NAME_TAG = "CustomName";
    public float rot = 0;
    public float oRot = 0;
    private @Nullable ResolvableProfile owner;
    /** owner_name 也可能是「只有 UUID 的档案」的显示名提示。 */
    private String ownerNameHint = "";
    private @Nullable Component name;

    public TargetBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlocks.TARGET_BE.get(), pos, blockState);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TargetBlockEntity pBlockEntity) {
        pBlockEntity.oRot = pBlockEntity.rot;
        if (state.getValue(STAND)) {
            pBlockEntity.rot = Math.max(pBlockEntity.rot - 18, 0);
        } else {
            pBlockEntity.rot = Math.min(pBlockEntity.rot + 45, 90);
        }
    }

    /** 渲染/集成侧读取的档案；皮肤解析由客户端的皮肤缓存异步完成。 */
    @Nullable
    public ResolvableProfile getOwner() {
        return owner;
    }

    /** 部分身份（UUID + 名字 + 属性），供需要 authlib 原型的调用方使用。 */
    @Nullable
    public GameProfile getOwnerProfile() {
        if (owner == null) {
            return null;
        }
        GameProfile partial = owner.partialProfile();
        return partial.name().isEmpty() && !ownerNameHint.isEmpty()
                ? new GameProfile(partial.id(), ownerNameHint, partial.properties())
                : partial;
    }

    public void setOwner(@Nullable ResolvableProfile owner) {
        this.owner = owner;
        this.ownerNameHint = owner == null ? "" : owner.partialProfile().name();
        this.refresh();
    }

    /** 铁砧/放置时给的名字不是权威 UUID，也不是皮肤快照。 */
    public void setOwnerName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            setOwner(null);
            return;
        }
        setOwner(com.tacz.guns.util.TargetOwnerProfiles.fromName(name));
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ownerNameHint = input.getString(OWNER_NAME_TAG).orElse("");
        // 主路径：与原版头颅同一个键、同一个 CODEC。
        ResolvableProfile loaded = input.read(PROFILE_TAG, ResolvableProfile.CODEC)
                .or(() -> input.read(ALTERNATE_PROFILE_TAG, ResolvableProfile.CODEC))
                .orElse(null);
        if (loaded == null) {
            // 老存档兼容：本分支早期的 owner_uuid/owner_name，以及上游 1.20.1 的 Owner 复合标签。
            // 读到之后下一次保存就会以原版 profile 键覆盖，属于一次性迁移。
            loaded = readLegacyOwner(input);
        }
        this.owner = loaded;
        this.name = readCustomName(input);
    }

    /**
     * 读老版本的主人写法。只读不写 —— 保存时统一写 {@link #PROFILE_TAG}。
     *
     * <p>三种历史格式：{@code Owner} 复合标签（上游 1.20.1）、{@code owner_uuid} /
     * {@code owner_name} 两个字符串（本分支 26.2 早期）、两者都没有（没有主人）。
     * 解析不出来不算错误：档案仍是合法的「未解析档案」，客户端解析不到就退回默认皮肤。</p>
     */
    private @Nullable ResolvableProfile readLegacyOwner(ValueInput input) {
        String name = ownerNameHint;
        UUID id = parseUuid(getStringOrEmpty(input, LEGACY_OWNER_UUID_TAG));
        Optional<ValueInput> legacyOwner = input.child(LEGACY_OWNER_TAG);
        if (legacyOwner.isPresent()) {
            ValueInput child = legacyOwner.get();
            if (name.isEmpty()) {
                name = getStringOrEmpty(child, "Name");
            }
            if (id == null) {
                id = child.getIntArray("Id").filter(array -> array.length == 4)
                        .map(UUIDUtil::uuidFromIntArray)
                        .orElseGet(() -> parseUuid(getStringOrEmpty(child, "Id")));
            }
        }
        ownerNameHint = name;
        // 有 UUID 就用 UUID 建未解析档案；没有 UUID 才退回名字。构造时不联网、不校验。
        if (id != null) {
            return ResolvableProfile.createUnresolved(id);
        }
        return name.isEmpty() ? null : com.tacz.guns.util.TargetOwnerProfiles.fromName(name);
    }

    /** {@code ValueInput#getString} 遇到类型不匹配的旧存档可能抛异常，读不到就当空串。 */
    private static String getStringOrEmpty(ValueInput input, String key) {
        try {
            return input.getString(key).orElse("");
        } catch (RuntimeException e) {
            return "";
        }
    }

    private static @Nullable UUID parseUuid(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 读自定义名。主路径是 {@link ComponentSerialization#CODEC}（与 NBT 里的组件写法一致）；
     * 老存档把组件用 JsonOps 编码成字符串再当字符串存，读回来会变成字面量 {@code {"text":"名字"}}，
     * 这里识别这种形态并重新解析。
     */
    private static @Nullable Component readCustomName(ValueInput input) {
        Optional<Component> parsed = input.read(CUSTOM_NAME_TAG, ComponentSerialization.CODEC);
        String raw = getStringOrEmpty(input, CUSTOM_NAME_TAG);
        if (raw.startsWith("{\"")) {
            try {
                Component legacy = ComponentSerialization.CODEC
                        .parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString(raw))
                        .result()
                        .orElse(null);
                // 只有「重解析后确实不同」才采纳：玩家真把名字起成 {"text":"x"} 时解析结果与原文一样。
                if (legacy != null && !raw.equals(legacy.getString())) {
                    return legacy;
                }
            } catch (RuntimeException ignored) {
                // 不是合法 JSON：按字面量处理，落到下面。
            }
        }
        return parsed.orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) {
            var name = owner.name();
            boolean canEncode = name.isEmpty() || net.minecraft.util.StringUtil.isValidPlayerName(name.get());
            if (canEncode) {
                output.store(PROFILE_TAG, ResolvableProfile.CODEC, owner);
            }
            // 铁砧接受名字长度超出档案编码器上限；这些原样保留，UUID-only 档案也保留已知显示名。
            if (!canEncode || name.isEmpty() && !ownerNameHint.isEmpty()) {
                output.putString(OWNER_NAME_TAG, name.orElse(ownerNameHint));
            }
        }
        if (this.name != null) {
            output.storeNullable(CUSTOM_NAME_TAG, ComponentSerialization.CODEC, this.name);
        }
    }

    @Override
    public Component getName() {
        return this.name != null ? this.name : Component.empty();
    }

    @Nullable
    @Override
    public Component getCustomName() {
        return this.name;
    }

    public void setCustomName(Component name) {
        this.name = name;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider provider) {
        return saveWithoutMetadata(provider);
    }

    public void refresh() {
        this.setChanged();
        if (level != null) {
            BlockState state = level.getBlockState(worldPosition);
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    // In Minecraft 26.2+, getRenderBoundingBox() is handled differently
    // Rendering bounds are now typically managed through BlockEntityRenderers

    public void hit(Level level, BlockState state, BlockHitResult hit, boolean isUpperBlock) {
        if (this.level != null && state.getValue(STAND)) {
            BlockPos blockPos = hit.getBlockPos();
            // 如果是击中上方，把状态移动到下方处理
            if (isUpperBlock) {
                blockPos = blockPos.below();
                state = level.getBlockState(blockPos);
            }
            int redstoneStrength = TargetBlock.getRedstoneStrength(hit, isUpperBlock);
            level.setBlock(blockPos, state.setValue(STAND, false).setValue(OUTPUT_POWER, redstoneStrength), Block.UPDATE_ALL);
            level.scheduleTick(blockPos, state.getBlock(), RESET_TIME);
            // 原版的声音传播距离由 volume 决定
            // 当声音大于 1 时，距离为 = 16 * volume
            float volume = OtherConfig.TARGET_SOUND_DISTANCE.get() / 16.0f;
            volume = Math.max(volume, 0);
            level.playSound(null, blockPos, ModSounds.TARGET_HIT.get(), SoundSource.BLOCKS, volume, this.level.getRandom().nextFloat() * 0.1F + 0.9F);
        }
    }
}
