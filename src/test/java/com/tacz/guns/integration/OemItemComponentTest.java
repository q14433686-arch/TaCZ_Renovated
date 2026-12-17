package com.tacz.guns.integration;

import com.tacz.guns.api.item.GunTabType;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.crafting.result.GunSmithTableResult;
import com.tacz.guns.crafting.result.RawGunTableResult;
import com.tacz.guns.init.ModItems;
import com.tacz.guns.network.message.ClientMessageInstallVirtualAttachment;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.network.CommonNetworkCache;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.pojo.data.recipe.GunResult;
import com.tacz.guns.util.ItemNbtUtils;
import com.tacz.guns.util.VirtualOemAttachment;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Real NeoForge registries and Minecraft codecs, with a synthetic in-memory gun-pack index. */
class OemItemComponentTest {
    private static final Identifier GUN = Identifier.parse("oemtest:rifle");
    private static final Identifier GUN_DATA = Identifier.parse("oemtest:rifle_data");
    private static final Identifier SCOPE = Identifier.parse("oemtest:virtual_scope");
    private static final Identifier PHYSICAL_SCOPE = Identifier.parse("oemtest:physical_scope");
    private static final Identifier PART_DATA = Identifier.parse("oemtest:scope_data");
    private static final Identifier ALLOW_TAG = Identifier.parse("oemtest:allow_attachments/rifle");
    private final CommonNetworkCache cache = CommonNetworkCache.INSTANCE;
    private boolean ownsFixtureCache;
    private Object suspendedServerCache;

    /** The session-wide ephemeral JUnit server installs a live cache; suspend it per test. */
    private static Field serverCacheField() throws NoSuchFieldException {
        Field field = CommonAssetsManager.class.getDeclaredField("INSTANCE");
        field.setAccessible(true);
        return field;
    }

    /**
     * 26.x 起，物品的默认数据组件不再随注册就绪，而是等**服务端数据包重载**时由
     * {@code DataComponentInitializers} 绑到 Holder 上（NeoForge 在
     * {@code ReloadableServerResources#updateComponentsAndStaticRegistryTags} 里先
     * {@code apply()} 再发 {@code DefaultDataComponentsBoundEvent}）。纯 JUnit 进程
     * 没有这一步，{@code new ItemStack(item)} 直接抛
     * {@code NullPointerException: Components not bound yet}。
     * <p>
     * 这里不能直接跑 {@code DATA_COMPONENT_INITIALIZERS.build(...)}：原版 initializer 会去
     * 取数据包注册表里的 tag 和元素（例如 {@code minecraft:damage_type/is_fire}），而裸
     * JUnit 里根本没有这些注册表（{@code Missing tag ...}）。这个用例也不依赖任何默认组件
     * ——OEM 虚拟配件走的是 tacz 自己的 {@code custom_data} 组件，构建器会显式写入。所以
     * 按 Fabric 单元测试的同一做法，给物品绑上空默认组件，让 {@code ItemStack} 能正常构造，
     * 组件 codec / 嵌套 codec / 属性写回仍然全部走真实路径。
     */
    @BeforeAll
    static void bindDefaultItemComponents() {
        for (var item : BuiltInRegistries.ITEM) {
            var holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) {
                holder.bindComponents(DataComponentMap.EMPTY);
            }
        }
        assertTrue(ModItems.MODERN_KINETIC_GUN.get().builtInRegistryHolder().areComponentsBound(),
                "registered gun item must be constructible as an ItemStack");
    }

    @BeforeEach
    void loadSyntheticIndex() throws Exception {
        // No world or packet handshake is running: seed the already-bootstrapped
        // common cache directly, without claiming that v1 can transmit this schema.
        // The shared ephemeral JUnit server may already have installed its manager;
        // suspend it for this unit test and restore it afterwards.
        suspendedServerCache = serverCacheField().get(null);
        CommonAssetsManager.clearInstance();
        assertSame(cache, CommonAssetsManager.get(), "this fixture must not replace a live server's resources");
        ownsFixtureCache = true;
        cache.fromNetwork(Map.of(
                DataType.GUN_DATA, Map.of(GUN_DATA, """
                        {"ammo":"oemtest:ammo", "fire_mode":["semi"],
                         "allow_attachment_types":["scope"],
                         "builtin_attachments":{"scope":{"attachments":["oemtest:virtual_scope"],
                         "default_attached":"oemtest:virtual_scope", "show_icon":false}}}
                        """),
                DataType.GUN_INDEX, Map.of(GUN, "{\"type\":\"rifle\",\"data\":\"oemtest:rifle_data\"}"),
                DataType.ATTACHMENT_DATA, Map.of(PART_DATA, "{}"),
                DataType.ATTACHMENT_INDEX, Map.of(
                        SCOPE, "{\"type\":\"scope\",\"data\":\"oemtest:scope_data\"}",
                        PHYSICAL_SCOPE, "{\"type\":\"scope\",\"data\":\"oemtest:scope_data\"}"),
                DataType.ATTACHMENT_TAGS, Map.of(ALLOW_TAG, "[\"oemtest:virtual_scope\",\"oemtest:physical_scope\"]")
        ));
        assertNotNull(cache.getGunIndex(GUN), "synthetic gun index must resolve");
        assertNotNull(cache.getAttachmentIndex(SCOPE), "synthetic virtual attachment index must resolve");
        assertNotNull(cache.getAttachmentIndex(PHYSICAL_SCOPE), "synthetic physical attachment index must resolve");
    }

    @AfterEach
    void clearSyntheticIndex() throws Exception {
        if (ownsFixtureCache) cache.clear();
        if (suspendedServerCache != null) {
            serverCacheField().set(null, suspendedServerCache);
            suspendedServerCache = null;
        }
    }

    private static IGun gun(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        assertNotNull(gun, "registered modern gun must have been constructed");
        return gun;
    }

    private static ItemStack scope(ItemStack stack) {
        return gun(stack).getAttachment(stack, AttachmentType.SCOPE);
    }

    @Test
    void virtualMarkerSurvivesActualNestedItemCodecsAndTagEdits() {
        ItemStack legacy = GunItemBuilder.create().setId(GUN).build();
        assertTrue(scope(legacy).isEmpty(), "ordinary old builder calls stay opt-out");

        ItemStack created = GunItemBuilder.create().setId(GUN).withDefaultAttachments().build();
        ItemStack initial = scope(created);
        assertSame(ModItems.MODERN_KINETIC_GUN.get(), created.getItem(), "gun must be the registered mod item");
        assertSame(ModItems.ATTACHMENT.get(), initial.getItem(), "part must be the registered mod item");
        assertEquals(1, initial.getCount());
        assertEquals(SCOPE, IAttachment.getIAttachmentOrNull(initial).getAttachmentId(initial));
        assertTrue(VirtualOemAttachment.isMarked(initial));

        ItemStack copy = created.copy();
        assertTrue(ItemStack.matches(created, copy));
        CompoundTag encoded = ItemNbtUtils.saveItemStack(copy);
        ItemStack restored = ItemNbtUtils.loadItemStack(encoded);
        assertTrue(ItemStack.matches(created, restored), "the gun and its nested stack must round-trip");
        assertTrue(VirtualOemAttachment.isMarked(scope(restored)), "the nested marker must survive decoding");
        assertTrue(ItemNbtUtils.loadItemStack(ItemNbtUtils.saveItemStack(ItemStack.EMPTY)).isEmpty());
        VirtualOemAttachment.mark(ItemStack.EMPTY);
        assertFalse(VirtualOemAttachment.isMarked(ItemStack.EMPTY));

        IGun restoredGun = gun(restored);
        CompoundTag attachmentTag = restoredGun.getAttachmentTag(restored, AttachmentType.SCOPE);
        assertNotNull(attachmentTag);
        attachmentTag.putInt("ZoomNumber", 2);
        restoredGun.setAttachmentTag(restored, AttachmentType.SCOPE, attachmentTag);
        ItemStack changed = scope(restored);
        assertTrue(VirtualOemAttachment.isMarked(changed), "editing a property must keep ownership metadata");
        assertEquals(2, ItemNbtUtils.getTag(changed).getIntOr("ZoomNumber", 0));
        assertTrue(VirtualOemAttachment.isMarked(scope(ItemNbtUtils.loadItemStack(ItemNbtUtils.saveItemStack(restored)))));

        restoredGun.unloadAttachment(restored, AttachmentType.SCOPE);
        assertTrue(scope(restored).isEmpty());
        assertTrue(VirtualOemAttachment.isMarked(scope(created)), "mutating a decoded gun must not affect the original");
    }

    @Test
    void virtualRefitRequestUsesTheRealNetworkCodec() {
        assertFalse(VirtualOemAttachment.shouldShowIcon(GUN, SCOPE, AttachmentType.SCOPE),
                "a hidden default is installable initially but not a selectable icon");
        var request = new ClientMessageInstallVirtualAttachment(3, GUN, AttachmentType.SCOPE, SCOPE);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ClientMessageInstallVirtualAttachment.STREAM_CODEC.encode(buffer, request);
            assertEquals(request, ClientMessageInstallVirtualAttachment.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes(), "the packet must consume precisely its own fields");
        } finally {
            buffer.release();
        }
    }

    @Test
    void realCreativeAndRecipeBuildersUseDefaultsButPhysicalRecipeWins() {
        var creative = AbstractGunItem.fillItemCategory(GunTabType.RIFLE);
        assertEquals(1, creative.size());
        assertTrue(VirtualOemAttachment.isMarked(scope(creative.get(0))));

        RawGunTableResult raw = new RawGunTableResult(GunSmithTableResult.GUN, GUN, 1);
        assertTrue(VirtualOemAttachment.isMarked(scope(RawGunTableResult.init(raw).getResult())));
        EnumMap<AttachmentType, Identifier> physical = new EnumMap<>(AttachmentType.class);
        physical.put(AttachmentType.SCOPE, PHYSICAL_SCOPE);
        raw.setExtraData(new GunResult(4, physical));
        ItemStack recipe = RawGunTableResult.init(raw).getResult();
        ItemStack installed = scope(recipe);
        assertEquals(PHYSICAL_SCOPE, IAttachment.getIAttachmentOrNull(installed).getAttachmentId(installed));
        assertFalse(VirtualOemAttachment.isMarked(installed));
        assertEquals(4, gun(recipe).getCurrentAmmoCount(recipe));
        ItemStack decodedRecipe = ItemNbtUtils.loadItemStack(ItemNbtUtils.saveItemStack(recipe));
        assertTrue(ItemStack.matches(recipe, decodedRecipe));
        assertFalse(VirtualOemAttachment.isMarked(scope(decodedRecipe)));
    }
}
