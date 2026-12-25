# LR2-0 清点冻结 + LR2-1/2 进度记录（2026-08-21/22）

> WP-LR2 工单的执行清单。来源：refab `26.1.2` 分支克隆（本日）。
> **安全阀**：`build.gradle` 已对 `me/xjqsh/**` 设 sourceSets 排除——
> 适配期间本分支构建行为 = R1；LR2-4 接线时摘除。

## 体量定数

- 代码 104 java（copy 完成）；资源 39 个全 json/lua（copy 完成，含
  `lrtactical.mixins.json`）。
- 分类：**85 个 VERBATIM**（零 Fabric/垫片 import，原样平移）+ 19 个 ADAPT。

## ADAPT 处置台账

### ✅ 已完成（本记录时点）

| 文件 | 处置 |
|---|---|
| `init/ModItems` | DeferredRegister.Items 重写（A-1 根治）；消费方需 `.get()`，跟改进行中 |
| `init/ModEffects` | DeferredRegister；DeferredHolder 即 Holder，消费方零改动 |
| `init/ModParticleTypes` | DeferredRegister；`new SimpleParticleType(true)` 直构（B-9） |
| `init/ModEntities` | DeferredRegister.Entities + supplier 包 TYPE（A-3 习语） |
| `init/ModCreativeTabs` | DeferredRegister<CreativeModeTab> 重写；`.get()` 已跟改 |
| `init/ModCapabilities` | PlayerTickEvent.START→NeoForge Pre；AFTER_RESPAWN→PlayerRespawnEvent（无旧玩家引用，remove(new) 按网络 id 等价命中，适配注释在文件内） |
| `EquipmentMod` | 重写为 `register(IEventBus)` 接线：5 个 DR + 载荷事件 + 近战 AttackEntityEvent 适配 + 三索引 reload 监听 + OnDatapackSyncEvent 同步 |
| `network/LrNetworkHandler` | PayloadRegistrar（registrar 版本 `lr1`）；发送复用 tacz NetworkHandler |
| `network/ServerMessageSyncLrPack` | readMap/writeMap 显式 lambda（B-8）；S2C 经 LrClientBridge（dedicated 常量池零客户端类型） |
| `network/ServerMessageCustomCooldown` | 同上桥接 |
| `network/ClientMessagePrepareMeleeAttack` | IPayloadContext + enqueueWork，服务端直处理 |
| （新增）`network/LrClientBridge` | tacz ClientPacketBridge 同模式反射桥 |
| （新增）`client/network/LrClientPacketHandlers` | S2C 客户端落地（memory connection 检查 + 索引应用 + 冷却表） |

### ✅ 第二批完成（2026-08-22）——原 13 文件待适配清单全部关闭

| 文件 | 需要的改动 |
|---|---|
| `entity/ThrowableItemEntity` | IEntityAdditionalSpawnData 垫片 → 原生 `IEntityWithComplexSpawn`（C 表） |
| `client/init/ModEntitiesRender` | EntityRendererRegistry → `EntityRenderersEvent.RegisterRenderers`；ModEntities 消费点 `.get()` |
| `client/event/LrTickAnimationEvent` | RenderTickEvent 垫片 → `RenderFrameEvent`（C 表）；重载方法引用显式 lambda（D-12） |
| `client/input/MeleeAttackKeys` | InputEvent 垫片 → NeoForge `InputEvent`；键位注册 → `RegisterKeyMappingsEvent` |
| `client/overlay/UsingProgressOverlay` | HudElementRegistry → `RegisterGuiLayersEvent` |
| `client/overlay/BlindnessOverlay` | 同上 |
| `client/particle/SmokeCloudParticle` | 粒子提供器注册 → `RegisterParticleProvidersEvent`；SMOKE_CLOUD 消费点 `.get()` |
| `client/resource/LrClientAssetsManager` | IdentifiableResourceReloadListener → `AddClientReloadListenersEvent`（PAL 同款，C 表） |
| `client/renderer/entity/ThrowableEntityRenderer` | @Environment 清除 + 消费点核查 |
| `client/renderer/item/LrDynamicItemModel` | 物品模型注册 → `RegisterItemModelsEvent`（B-5） |
| `client/audio/DeafenState` / `StunRingingSound` | @Environment 清除；SoundEngine 交互核查 |
| `api/animation/BaseAnimationStateContext` | @Environment 清除 |

### ✅ 接线完成（LR2-4，2026-08-22）

GunMod 构造器调 `EquipmentMod.register(modEventBus)`；GunModClient 客户端注册链；
mods.toml `[[mixins]]` 加 `lrtactical.mixins.json`；AT 补 `Player#canCriticalAttack`
（B-6）；`ModItems.THROWABLE/MELEE/CONSUMABLE/DETONATOR` 全消费点 `.get()` 扫尾
（约 10 处）；摘除 build.gradle 排除项。

## 纪律执行状态

- LR item 类 getName 审查：**待 LR2-2 逐文件过**（ThrowableItem/MeleeItem/
  ConsumableItem 含 getName 相关代码，必须按 `3b19477` common 模式核）；
- 网络消息 EMPTY 审查：三条消息均无 ItemStack 字段 ✅；
- `@Environment` 视为装饰：已在 ModCapabilities 落例，其余待清；
- 版本策略修订：LR-dev bump 从"LR2-1 动工时"**推迟到 LR2-4 摘除排除项时**——
  排除期构建行为 = R1，提前改串反而制造"同串不同物"。工单 §5 以本条为准。

## 第二批执行摘要（2026-08-22）

- 垫片替身：`LrItemRendererRegistry`（原 BuiltinItemRendererRegistry，零加载器依赖直迁）、
  `IMoveDistTracker`（迁入 LR 包；**暂无 mixin 实现方**，BaseAnimationStateContext 走
  无插值回退——LR2-6 观感确认后再决定是否补 mixin）、`ILrItemExtension`
  （getCustomRenderer 惰性安全型 + tacz$onEntitySwing 默认不触发，挥臂抑制暂缺=化妆级）。
- `@Environment` 全树清除；ThrowableItemEntity → 原生 IEntityWithComplexSpawn
  （去 getAddEntityPacket 覆写，buf → RegistryFriendlyByteBuf）。
- MeleeAttackKeys → 原生 InputEvent.MouseButton.Post + NetworkHandler.sendToServer；
  LrTickAnimationEvent → RenderFrameEvent（tacz TickAnimationEvent 同习语）；
  LrClientAssetsManager → AddClientReloadListenersEvent 双参注册（PAL 同款）；
  LrDynamicItemModel/HasCustomDisplayProperty → B-5 事件注册；
  ModEntitiesRender 重写为事件形态；新增 LrClientEvents 订阅类（tick 双通道 +
  渲染帧 + 鼠标输入 + 六个注册事件）。
- `.get()` 扫尾清零（4 实体 getDefaultItem、DETONATOR 三处、SMOKE_CLOUD addParticle）。
- **getName 纪律审查结论**：LR 三个 item 的 getName 走 LrTacticalAPI → LR
  CommonAssetsManager（common 路径 + 网络同步），**非** tacz 旧 client 索引病灶，
  免改；LrTacticalAPI 的 display 查询方法引用 client 类，属惰性安全型
  （服务端只执行 common 方法），备案。
- 接线四处：GunMod ctor（EquipmentMod.register）、GunModClient enqueueWork
  （registerItemRenderers，r29 时序）、mods.toml `[[mixins]]`、AT 补
  canCriticalAttack（B-6）。安全阀已摘除，`mod_version` → **LR-dev**。
- 遗留观察项：ThrowableItemEntity 顶部未用 import（FriendlyByteBuf/Packet 等，
  无害）；LR mixin 两个（GuiGraphicsExtractor/SoundEngine）为 VERBATIM 迁入，
  目标为 vanilla 类，LR2-5 启动时首验。

## LR2-5 首轮编译修复（2026-08-22，用户构建日志驱动）

4 个编译错，两类根因，均已修：

1. **LrItemRendererRegistry 是画蛇添足**（2 错）：WP⑤ 时 tacz 港已收编
   `com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry`，且
   `AnimateGeoItemRenderer` 实现的就是它的 `DynamicItemRenderer`——LR 的
   渲染器包装类继承自后者，与我新造的同形接口不兼容。**删除自造类，
   LR 全树改用 tacz 现有注册表**（顺带消灭了"两套注册表"的分裂风险，
   第一人称渲染管线 ItemInHandRendererMixin 查的也是这一张表）。
2. **getFabricDependencies 覆写**（2 错）：Fabric 专有的 reload 依赖排序，
   我们的 JsonDataManager 无此方法（WP07 C 表明示无等价物）。删除覆写，
   顺序由事件注册顺序弱保证——LR display 监听器注册晚于 tacz 资产监听器，
   语义方向正确；若实测出现偶发的模型引用失败，按 C 表备注升级处理。

19 个 [removal] 警告 = 已知 transfer API 旧账（records/WP05，26.2 前清理项），
非本轮引入，不阻塞。

## LR2-5 第二轮（2026-08-22，首次 runClient 实测）

**里程碑：E-13 正式死亡。** 客户端进主菜单、进存档、创造栏可见 LR 物品——
当年 r30 的未定位启动崩溃在 DeferredRegister 重写下未复现，WP-LR2 最大不确定性消除。

实测暴露两问题，均已修：

1. **悬停任意 LR 物品即崩**（`Unknown TooltipComponent` @ ClientTooltipComponent.create，
   crash log 实证）：LR 三类 tooltip 只注册了数据组件、漏了客户端工厂——refab 走
   Fabric TooltipComponentCallback，我接线时漏了 NeoForge 侧的
   RegisterClientTooltipComponentFactoriesEvent。已在 LrClientEvents 补注册三件套。
2. **图标紫黑块**：上游 refab 仓库根本没带 `assets/lrtactical/items/*.json`
   （MeleeItem javadoc 描述了 condition 分流设计但未落盘——上游遗漏，紫黑在
   Fabric 侧同样存在，可回哺）。本仓补齐四个 items json：
   throwable/melee 用 `minecraft:condition` + `lrtactical:has_custom_display`
   分流（有内容包 display → lrtactical:dynamic_item；无 → 原版占位模型
   snowball/iron_sword）；consumable/detonator 无动态渲染器，直接原版占位
   （glass_bottle/repeater）。零美术资产打包，仅引用原版模型。
   **预期效果**：无内容包 = 原版占位图标（不再紫黑）；装 LR 内容包且有
   display 数据 = 基岩模型渲染。

## LR2-6 单机验收进展（2026-08-22 第三轮）

- **功能完整（用户实测）**：手雷/近战/消耗品全链路可用，LR 内容包道具工作。
- 唯一崩溃：**烟雾弹** —— `NPE: this.sprites is null`
  @ ParticleResources$MutableSpriteSet.first（crash log 实证）。
  根因：`assets/lrtactical/particles/smoke_cloud.json` **上游即缺失**
  （原作烟雾贴图为 ARR 美术，refab 剥离美术时连粒子定义一并剥掉，
  留下"类型已注册、精灵表为空"的潜伏崩溃——Fabric 侧同病，回哺项 #3）。
  修复：补粒子定义，引用原版篝火大烟精灵 `minecraft:big_smoke_0..11`
  （12 帧，SmokeCloudParticle 的 setSpriteFromAge 按龄取帧正好适配；
  零美术打包）。

### 回哺 refab 的 LR 侧清单（累计三项）

1. getName 专服崩溃（已在 REFAB_BACKPORT_PLAN，四处 common 化）；
2. `assets/lrtactical/items/*.json` 未落盘（javadoc 有设计、文件缺失）——
   Fabric 侧图标紫黑同病；本仓四个 json 可直接平移；
3. `assets/lrtactical/particles/smoke_cloud.json` 缺失——Fabric 侧烟雾弹
   崩溃同病；本仓 json 可直接平移。

## LR2-6/7 验收 PASS + 回哺推断撤回（2026-08-22）

- **烟雾弹修复复测 PASS**；**专用服务器 LR 专项用户实测 PASS（"没任何问题"）**。
  LR2-5/6/7 三关全过，WP-LR2 进入收版（R2）。
- **回哺推断修正（AGENTS §2）**：作者（refab 维护者本人）实测反馈
  **refab 侧并无这些 bug，系实现不同**。撤回"Fabric 同病"推断：
  - items json / particles json 缺失 → 仅在**本仓 NeoForge 注册路径**下成为必需
    资源，不构成上游缺陷，回哺项 #2/#3 **作废**；
  - getName 条目维持原口径（NeoForge 已实证 / Fabric 未实测、不预设结论），
    降级为低优先核查项。
  教训归档：跨加载器的"同构代码"不等于"同构行为"——资源解析与回退路径
  两边加载器差异大，"同病"必须实测后才可声称。

## 版本标签勘定（2026-08-22，发起人决定）

LR 层**并入 R1**（非 R2）：R 序列尚未发布过任何版本，不为未发布物递增标签，
R1 = 首发全量（联机修复 + 更名 + LR 内置）。上文各处 "R2" 均指本决定前的临时称谓。

## 26.3 R2 全量对齐（2026-12-25，1.21.11 线）

- **范围**：以姊妹仓 `d5627102`（26.3 R2：HUD3 + LRTactical 全量 + flash_shield + PAL）为基线，完成 LR 类/资源全量移植，并对该提交的非 LR 改动逐文件审计。
- **LR 移植**：新增/合并 `me.xjqsh.lrtactical.*`（含 `FlashShieldItem`、`BurnedEffect`、`Backstab`、`AnvilMenuMixin`、`PlayerFlammableMixin`/`LivingEntityFlammableMixin`、`LrNetworkHandler` 四个 S2C 包、`ScreenShakeState`、`LrInteractKey` 等），NeoForge 网络层改为 `RegisterPayloadHandlersEvent`；`src/lrtactical_assets/resources` 274 个文件通过 `build.gradle` `srcDir` 加入主资源集，创造栏重写为三页签，补齐 LR 语言键与数据标签，删除旧 `test_*` 索引/配方，`verify_lr_assets_target.py` 报告 `problems: 0`（19 index / 19 recipe）。
- **非 LR 审计结论**：
  - 真缺口并已补：`GunSmithTableScreen`（空手持筛选提示 + 取消按钮 + 面板空态 + LR 物品跳转/枪包信息）、`InteractKey`/`InteractKeyTextOverlay`（LR 近战手持走交互键与提示）、`PlayerModelMixin`（LR 物品手臂归零）、`PalAnimationManager`/`PlayerAnimatorCompat`/`InnerThirdPersonManager`（按 tick 去重 update、客户端 tick 驱动、仅客户端玩家 Avatar、趴姿停 lower 动画）。
  - 已有等价实现：`DisplayCaseLockHint`（目标经 `ClientGameEvents` 点击/渲染/tick 接线）、`CommonBlockIndex.allowsRecipe/recipeTabs`（目标工作台经 `TimelessAPI` + `RecipeFilter` 等价过滤）、`ViewTuningScreen`/`ViewTuningConfig`/`GunCrosshair`/`RingBand`（仅 Fabric→NeoForge API 名差异）、`ForeignCrosshairs` 与 `tuning/foreign/*`（已存在）、`SafeAdjustmentModifier`（仅注释差异）。
  - 平台差异无需移植：参考仓 `cn/sh1rocu/**` Fabric 兼容层、Fabric 测试与网络 API 直接调用；其余参考独有类逐一核对为平台件或已有等价实现——`GunInputHandler`（目标由 `ClientGameEvents`/各按键类分发）、`IndigoRackPreviewCollector`（Fabric Indigo 网格专用）、`ZoomifyCompatInner`（Zoomify 仅发布 Fabric/Quilt，目标为 `ZoomifyCompat` 占位）、`ConfigPersist`/`ForgeConfigSpecAccessor`（FCAP 落盘缺陷，NeoForge 原生配置无需）、`HandshakeNetworking`/`IHandshakeMessage`/`AcknowledgeC2SPacket`/`SyncedEntityDataMappingS2CPacket`（目标用 NeoForge Configuration phase 的 `Acknowledge`/`ServerMessageSyncedEntityDataMapping`）、`AttachmentScriptManager`（目标位于 `resource/modifier/AttachmentScriptManager`）。
- **编译与静态验证**：`gradle build` 成功（`build/tmp-env/build-lr-final.log`）；LR 资源校验 0 问题。
- **实机验证（install PAL 1.1.9 到 run/mods 的 dev client，单人存档 smoke1）**：
  - PAL 加载 4 个 `player_animator` 资产并成功进入世界，第三人称持枪截图正常，无 PAL/LR 异常；
  - 工作台空手持筛选：手持无配方枪械打开工作台显示“没有匹配配方 / 手持物品筛选已开启”与“取消手持筛选”按钮，点击后恢复完整配方列表；
  - LR 近战交互：持爪刀对准工作台显示 `[O] 交互`，按 O 成功打开工作台（验证 `InteractKey` LR 分支与覆盖层）；
  - 背刺附魔：`lrtactical:backstab` 附魔成功写入爪刀；对同类猪背面一击掉血 8.75（10→1.25），正面一击掉血 7.0（10→3.0），背刺倍率生效；
  - 易燃：`/effect give @s lrtactical:flammable` 成功挂上并显示火焰效果图标；燃烧瓶投掷生成燃烧云与火焰粒子；
  - 铁砧拦截：爪刀 + 棒球棍放入铁砧输入槽，结果槽为空且显示红叉（不同 LR 物品不可合修/合附魔）。
  - 未单独做交互断言项：盾受击/破防的屏幕震动、自定义音效、`ServerMessageMeleeAnimation` 的 PAL 第三人称挥砍（需联机/第三人称观察），代码路径与网络注册已核对，日志无异常。
