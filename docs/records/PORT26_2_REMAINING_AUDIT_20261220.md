# 26.2 全量补齐 1.2.0：失败尝试与差距复核（2026-12-20）

结论先行：**26.2 尚缺的不是「268 个文件」这么简单**，直接搬 26.3 的类行不通；全量补齐需要按子系统分期做。
本记录替代口头结论，供后续每一期照做。

## 一、直接搬 26.3 的 268 个缺失类：实测 315 条编译错误 / 57 个文件

操作：从 `26.3`（`a7eeefb0`）拷贝 268 个 Neo 26.2 缺失的类（136 个 `client/particle/bedrock` Molang 粒子 + 132 个其它）
和 140 个 `1.2.0` 基线资源（26.3 独有的 157 个资源里，140 个在姊妹 26.2 中存在；
其余 17 个为 26.3 专属 R2 内容：flash_shield、backstab、flammable、附魔标签、`tacz.jei.mixins.json`、4 个许可文件等，不属于 26.2 基线）。

`compileJava` 结果：315 错误，分布在 57 个文件（其余 211 个文件可直接编译）。错误分四类：

1. **26.3 独有渲染 API（最大头，约 200 条）**
   - `com.mojang.renderpearl.api.pipeline.{RenderPipeline,ColorTargetState,DepthStencilState,CompareOp,BlendFunction}`、
     `com.mojang.renderpearl.api.{GpuFormat,buffers.GpuBufferSlice,commands.RenderPass,textures.GpuTexture}`、
     `net.minecraft.client.renderer.oit.OitPipelineSet`、`RenderPipelines.OIT_ENTITY`、`RenderPipelines.ENTITY_SNIPPET` 等 26.3 才有的符号。
   - 涉及新增文件：`FlashMaterials`、`IlluminatedMaterials`、`SnowstormMaterials`、`ScopeThermalMaterial`、`ScopeThermalCapture`、
     `ScopePipResourceProbe`、`ScopeFinalOverlayState`、`DisplayRackHighlight`、`RingBand`、`ScopeLensFrame` 等。
   - 26.2 对应的是 `com.mojang.blaze3d.pipeline.*` + `net.minecraft.client.renderer.rendertype.*`（`RenderSetup` / `RenderType.create`）一代。
2. **26.2 共享类本身落后于姊妹 26.2（约 80 条）**
   - 例：`MuzzleFlash` 缺 `isRenew()/getFirstPersonFlashId()/…`（姊妹 26.2 的该 POJO 比本线多 209 行）；
     `AttachmentData` 缺 `getFlashHider()/getSmokeHider()/…`；`RenderConfig` 缺 `MUZZLE_SURFACE_LIGHT` 等新键（姊妹版多 535 行）；
     `GunItemRendererWrapper` 缺 `muzzleWorldPose()/muzzleWorldScale()/surfaceLocator()`（姊妹版多 509 行）；
     `ScopeMaskRenderer` 缺 `lensLastFrame/lensThisFrame/maskBoundsNdc()`；`ScopePipRenderer` 缺 `frameNumber()/opaqueCameraMedium()`；
     `GunDisplayInstance` 缺 `getHitSurfaceParticles()/omitsMuzzleFlash()`；`AnimationController` 缺粒子事件接口；
     `ScopeBodyRenderTypes`、`IrisCompat.hasActiveIrisPack()`、`OitMaterials`、`ScopePipelinePrewarm` 等本线没有或签名不同。
   - 另有一批纯机械差异：`PoseStack.rotate()`→26.2 的 `mulPose`、`InputConstants.isKeyDown(窗口句柄, 键)`、`Type.KEYSYM`、
     `ClientboundLevelParticlesPacket` 的 getter 名等。
   - 以及 26.3 专属的类/常量直接被新文件引用：`ClientNetworkCompat`、`SyncConfig.GUN_PEGBOARD_*`、`CapabilityRegistry.PERSISTENT_DATA`、
     `ContentPackOrder`、`GunTime` 等 —— 这些在姊妹 26.2 里要么没有，要么是另一种写法。
3. **集成点没接线（不报错，但功能不会生效）**
   - `ModBlocks`（6 个方块 + 4 个方块实体类型）、`ModItems`（6 个 BlockItem）、`ModRecipe.AMMO_STORAGE_UPGRADE`、
     `ModCreativeTabs`、`ModContainer.AMMO_STORAGE_MENU`、`ModEntitiesRender`、`ClientPacketHandlers`、`NetworkHandler`、
     `CapabilityRegistry`、`SyncConfig`、`ClientGameEvents`、`LoadingConfigEvent`、`ModContainerScreen`、`GunMod` 等
     在 26.2 上从未合入 26.3 的增量（合计约 +260 行），即使编译通过，方块/展示柜/挂板/弹药库也不会注册。
4. **3 个新方块类缺 `codec()`**（26.2 的 `BaseEntityBlock` 要求，写 `simpleCodec(X::new)` 即可，唯一容易的一类）。

## 二、Neo 26.2 与姊妹 26.2 的实际差距（git 复核）

- 共同 java 文件 851 个：351 个完全相同，**500 个不同**；按姊妹 26.2 方向统计约 **+15834 / −12392 行**。
  差距最大：`ScopeMaskRenderer`(821)、`ScopePipRenderer`(778)、`RenderConfig`(642)、`GunItemRendererWrapper`(583)、
  `IrisCompat`(405)、`AmmoSourceRegistry`(387)、`CommonAssetsManager`(376)、`FirstPersonRenderGunEvent`(371)、
  `GunSmithTableIngredient`(334)、`GunDisplayInstance`(323)、`BedrockAttachmentModel`(313)、`NetworkHandler`(280)、
  `MuzzleFlash`(+209) 等。
- 仅在姊妹 26.2 的 java 文件 437 个，其中 268 个在 26.3 存在（见 `gap268`），余下约 170 个为 Fabric/KubeJS/Optifine 等可选集成或 26.3 也没有的类。

## 三、关键发现：补齐 26.2 的移植源应当是**姊妹 26.2**，不是 26.3

- 姊妹 26.2 与 Neo 26.2 面向**同一个 Minecraft 26.2**，渲染/网络/方块 API 同一代：
  例：姊妹版 `FlashMaterials` 用的是 `com.mojang.blaze3d.pipeline.*`、`com.mojang.blaze3d.platform.BlendFactor/CompareOp`、
  `net.minecraft.client.renderer.rendertype.RenderSetup/RenderType.create` —— 这些正是 26.2 的 API，可直译。
- 268 个缺失类在姊妹 26.2 源码里，loader 专属 import 只有约 40 行（`net.fabricmc.*`、`ClientPlayNetworking/ServerPlayNetworking`、
  `transfer.v1.*`、`ExtendedMenuProvider` 等），需要换成 Neo 26.2 里已有的对应物（`NetworkHandler`、`ResourceHandler`/`ItemStackHandler` 等）。
- 已把 268 个姊妹 26.2 版本抽到本机 `D:\AGENT\_work\fab262_extract\`（未入库，路径结构同 `src/main/java/...`）供下一期直接取用。

## 四、建议分期（每期都可独立编译 + 实机冒烟 + 开 PR）

1. **共享核心**：按姊妹 26.2 合入 POJO/配置/显示实例/渲染器的增量（`MuzzleFlash`、`AttachmentData`、`RenderConfig`、
   `GunDisplayInstance`、`GunItemRendererWrapper`、`ScopeMaskRenderer`、`ScopePipRenderer`、`ScopeBodyRenderTypes`、`IrisCompat`…），
   并同步所有调用点；此期不改任何新文件也能先消除 ~80 条「缺符号」。
2. **方块子系统**：块/实体/菜单/网络 33 个类（取姊妹 26.2 版本）+ 140 个资源 + 第 3 类集成点接线；实机放方块、开界面、验证 5 条默认包数据错消失。
3. **粒子系统**：138 个 `client/particle/bedrock` 类 + `HitSurfaceParticleSpawner`/`NativeMuzzleEffects`/`MuzzleEffectParameters` 等接入；实机开火看枪口焰/烟。
4. **调优 UI / 准星 / 镜内渲染 / 光照**：`ViewTuningScreen`、`HudAssignments`、`GunCrosshair`、`Scope*`、`client/render/light/*`、thermal。
5. 全量 `gradlew build` + 本记录所述实机脚本（专服 + quickplay 客户端）复测，确认 5 条数据错清零。

> 注：`26.3` 分支的 `GunPackInvalidPathTest` 本机确定性失败 1 例已记在 `docs/records/SMOKE_262_263_20261220.md`。