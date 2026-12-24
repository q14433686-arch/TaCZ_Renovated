# NeoForge 26.4 API 证据记录（2026-12-22）

本文件记录 26.4 移植中用到的非平凡 API 的来源，按 AGENTS §3 红线 2 要求：指认类、方法、
descriptor 与来源。

## 证据来源分级

- **A 级：NeoForge 源码直接确认**。来源为 NeoForge 26.4.0 标签（commit `762aac73`，
  blobless 克隆于沙箱 `/tmp/nf`，`git show 26.4.0:<path>`）。
- **B 级：仅 sister 26.4 有用法，NeoForge 源码未直接确认**。来源为
  `q14433686-arch/TaCZ_Refabricated_Unofficial` 的 `origin/26.4`（c79fe211）。sister 在其
  CI 中编译通过，但这不等于本仓库的 NeoForge 运行时验证。
- **C 级：推断，未在任何源码中核实**。必须由 CI 编译或游戏内测试确认。

## A 级：NeoForge 26.4.0 源码直接确认

### 客户端延迟注册器 `net.neoforged.neoforge.client.registries.DeferredClientRegister`
文件：`src/client/java/net/neoforged/neoforge/client/registries/DeferredClientRegister.java`

- `DeferredClientRegister.EntityRenderers(String namespace)`，底层注册表 `ClientRegistries.ENTITY_RENDERER`。
  - `<E extends Entity> DeferredHolder<EntityRendererProvider<?>, EntityRendererProvider<E>> registerRenderer(DeferredHolder<EntityType<?>, ? extends EntityType<? extends E>> holder, EntityRendererProvider<E> provider)`
- `DeferredClientRegister.BlockEntityRenderers(String)`，底层 `ClientRegistries.BLOCK_ENTITY_RENDERER`。
  - `<B extends BlockEntity, S extends BlockEntityRenderState> DeferredHolder<BlockEntityRendererProvider<?, ?>, BlockEntityRendererProvider<B, S>> registerRenderer(DeferredHolder<BlockEntityType<?>, ? extends BlockEntityType<? extends B>> holder, BlockEntityRendererProvider<B, S> provider)`
- `DeferredClientRegister.MenuScreen(String)`，底层 `ClientRegistries.MENU_SCREEN`。
  - `<M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> DeferredHolder<..., MenuScreens.ScreenConstructor<M, S>> registerScreen(DeferredHolder<MenuType<?>, MenuType<M>> holder, MenuScreens.ScreenConstructor<M, S> constructor)`
- `DeferredClientRegister.ParticleProviders(String)`，底层 `ClientRegistries.PARTICLE_PROVIDER`。
  - `<O extends ParticleOptions, I extends ParticleProvider<O>> DeferredHolder<..., ParticleProvider<O>> registerProvider(DeferredHolder<ParticleType<?>, ParticleType<O>> holder, Supplier<? extends I> sup)`
  - `<O extends ParticleOptions> DeferredHolder<..., ParticleProvider<O>> registerSpriteRegistration(DeferredHolder<ParticleType<?>, ParticleType<O>> holder, Supplier<? extends ParticleResources.SpriteParticleRegistration<O>> sup)`
- 通用基类 `register(Holder<A> holder, ...)` 对 holder 的 **namespace 必须与注册器 namespace 一致**，否则抛
  `IllegalArgumentException`（`resolveName`）。

### 物品模型类型注册（同一套 DeferredRegister 模式）
文件：`src/client/java/net/neoforged/neoforge/client/ClientNeoForgeMod.java` 第 108–110 行。

- `DeferredRegister.create(ClientRegistries.ITEM_MODEL_TYPE, ns)`，类型 `MapCodec<? extends ItemModel.Unbaked>`。
- 同文件另有 `ClientRegistries.ITEM_TINT_SOURCE_TYPE`、`ClientRegistries.SPRITE_SOURCE_TYPE`。
- 文件中**不存在** `SELECT_ITEM_MODEL_PROPERTY_TYPE` / `CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE` 的 DeferredRegister（见 B 级）。

### 通用 RegisterEvent
文件：`src/main/java/net/neoforged/neoforge/registries/RegisterEvent.java`

- `<T> void register(ResourceKey<? extends Registry<T>> registryKey, Identifier name, Supplier<T> valueSupplier)`
- `<T> void register(ResourceKey<? extends Registry<T>> registryKey, Consumer<RegisterHelper<T>> consumer)`
- `RegisterHelper<T>.register(Identifier name, T value)`；`getRegistry()` 返回 `Registry<?>`。
- 26.4.0 中 `ClientRegistryManager.postRegisterEvents` 在解冻 `BuiltInClientRegistries.REGISTRY` 之后发布 RegisterEvent（沙箱上一轮已读取，见会话记录）。

### 颜色 / 按键 / GUI 层（沿用，签名经核实）
- `RegisterColorHandlersEvent.BlockTintSources.register(List<BlockTintSource> tintSources, Block... blocks)`（`RegisterColorHandlersEvent.java` 第 63 行）。
- `RegisterKeyMappingsEvent.register(KeyMapping)` / `registerCategory(KeyMapping.Category)`。
- `RegisterGuiLayersEvent.registerAboveAll(Identifier id, GuiLayer layer)`（第 81 行）。
- `RegisterPictureInPictureRenderersEvent.register(Class<T>, Supplier<PictureInPictureRenderer<T>>)`（第 37 行，本仓当前未使用）。

### DeferredRegister 工厂与实体
文件：`src/main/java/net/neoforged/neoforge/registries/DeferredRegister.java`

- `create(Registry<T>, String)`、`create(ResourceKey<? extends Registry<T>>, String)`。
- `static Entities createEntities(String modid)`；嵌套 `public static class Entities extends DeferredRegister<EntityType<?>>`。
- 26.4.0 中 `Entities.registerEntityType` 的第四参数有两个重载：`UnaryOperator<Builder>` 与 `BiFunction<EntityFactory, MobCategory, Builder>`。本仓库**未调用** `registerEntityType`，因此不存在重载歧义。
- 本仓库实际用法（`ModEntities`、`ModBlocks`、`ModContainer`、`ModParticleTypes`）为 `register(String, Supplier)`，均通过。

### 已移除（26.3 有，26.4.0 无）
据 `/tmp/ref/nf263_java.txt` 与 `/tmp/ref/nf264_java.txt` 文件清单对比：
`RegisterItemModelsEvent`、`RegisterSelectItemModelPropertyEvent`、`RegisterConditionalItemModelPropertyEvent`、
`RegisterMenuScreensEvent`、`RegisterParticleProvidersEvent`、`server/command/EnumArgument`、
`EntityRenderersEvent.RegisterRenderers`。
`InitializeClientRegistriesEvent` 无公开方法，仅作生命周期钩子。

### 已确认但**未用**的 26.4 事实
- `ParticleDescriptionProvider` 的 Javadoc 仍引用已移除的 `RegisterParticleProvidersEvent.registerSpriteSet`（陈旧注释，不影响编译）。

## B 级：仅 sister 26.4 有用法（NeoForge 源码未直接确认）

- `net.minecraft.client.core.registries.BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE`、
  `CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE`、`ITEM_MODEL_TYPE`，配合 `Registry.register(...)`。
  本仓库据此在 `RegisterEvent` 的 `getRegistry() == ...` 分支内注册（`ClientItemModelTypes`）。
- `applyItemBlocking` 返回 `Optional<Float>`（sister `LivingEntityFlashShieldMixin`，注释称 26.4 由 `float` 改为 `Optional<Float>`）。
  NeoForge 26.4.0 源码中**无调用点**，无法直接核对。
- `RenderPipeline` 包路径 `com.mojang.blaze3d.pipeline.RenderPipeline`（取代 `com.mojang.renderpearl.api.pipeline.RenderPipeline`）。
- `net.minecraft.client.renderer.pipeline.RenderPipelines`（取代 `net.minecraft.client.renderer.RenderPipelines`）。
- `RenderPipelines.ENTITY_SNIPPET` 在 sister 26.4 全部替换为 `OitMaterials.ENTITY`（sister 自建 wrapper）；
  单管线 `RenderSetup` 使用 `RenderSetup.nonOitBuilder(pipeline)`，`RenderSetup.builder(Function)` 仅用于 OIT 分阶段。
- `Mth.clamp` 在 sister 26.4 全部替换为 `Math.clamp`。注意 `Math.clamp` 在 `min > max` 时抛异常，本仓库
  `ForgeSlider` 允许反向范围，因此保留了与原版 `Mth.clamp` 同式的本地实现（`clampAllowReversed`）。
- `net.minecraft.commands.arguments.StringArgument` / `BooleanArgument` / `IntegerArgument`，
  `net.minecraft.commands.suggestions.SuggestionProviders`（sister 26.4 import 增补；Brigadier 原 `BoolArgumentType` 等被替换）。
- `TextureHandle`（取代 `AbstractTexture`），`TextureHandle.textureView()`（取代 `getTextureView()`）。
- `RenderSetup.nonOitBuilder` 与 `OitMaterials.setup`；`Stages` 为 `OitMaterials` 内部 record。

## C 级：推断，必须由 CI 编译或游戏内测试确认

- `ParticleResources.SpriteParticleRegistration<O>` 的函数式形状 `ParticleProvider<O> create(SpriteSet)`。
  本仓库以 `() -> SmokeCloudParticle.Provider::new` 提供，`Provider` 是 `record Provider(SpriteSet)`。
  NeoForge 源码仅在 `accesstransformer.cfg` 中提及该类，未见接口体。
- `LrDynamicItemModel` / `TaczDynamicItemModel` 的 `MAP_CODEC` 与 `TYPE_ID` 在 `RegisterEvent` 窗口内注册，
  其在客户端物品 JSON 解码前完成这一时序，依据是 sister 注释与 `ClientNeoForgeMod` 的同类做法，未在运行时验证。
- 仓库 `ScopeMaskTextureHandle` 等实现 `TextureHandle` 的接口方法集合（`textureView()`、`sampler()`）仅依据 sister B 实现。

## 本地不可核实的构件
- Gradle 构建：沙箱无 JDK，且 `services.gradle.org` 不在允许域名内，无法编译或解析依赖。
- Maven 构件（`jei 31.8.0.48`、`rei 26.3.823`、`architectury 22.0.3`、`cloth 26.3.159`、`PAL 1.2.7`、
  `shoulder_surfing 26.3-5.2.0+neoforge`）：`maven.neoforged.net` 可读取元数据，但其余仓库不可直接访问。
  均为 sister 26.4 或本仓库既有 pin，未逐个验证 NeoForge 26.4 构件存在。
