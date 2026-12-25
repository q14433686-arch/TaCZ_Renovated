# 更新日志

版本号格式：`1.1.8+neoforge.26.1.2.<标签>`。`+` 之后是 SemVer build metadata，
因此枪包的 `tacz >= 1.1.8` 依赖检查照常通过（**禁止**改用 `-`，那是 pre-release，会静默不满足 `>=1.1.8`）。

## 1.2.0+neoforge.26.1.2.R1 — 2026-12-25 / 2026-12-26 重发（tag `26.1.2的mod文件_1.2.0_R1`）

> **2026-12-26 R1 重发布**：同日旧 1.2.0 R1 / R2 Release 与 tag 由维护者下架后统一以 R1 重新发布。
> 本版累计包含原 1.2.0 R1 基线、原 R2 的 **LRTactical 全量模块** 与 **2026-12-25 渲染修复**，
> 以及 12-25/26 的热修（射击链路、无 PIP 开镜 FOV、目镜边缘绘制优先级、枪口火光辐射与
> 配置界面/语言键补齐、枪口面光源默认值与缺失资源标签等）。版本核心仍为 `1.2.0`。

### 2026-12-25/26 热修（并入 R1）

- **枪械射击链路修复**：修复 26.1.2 线枪械无法射出子弹、无曳光弹、不造成伤害、不扣除弹药的问题；
  补齐 `LivingEntityDrawGun` / `LivingEntityMixin` / `ClientSetupEvent` / `FirstPersonRenderGunEvent` 等发射与客户端接线。
- **瞄准镜开镜 FOV**：`CameraSetupEvent` 修正未开启 PIP 时开镜 FOV 不发生变化、实际没有放大倍率的问题。
- **目镜边缘绘制优先级**：`ScopeRenderTypes` / `GunCrosshair` / `RingBand` 调整深度与绘制顺序，使目镜边缘不再压过镜内准星等绘制特效。
- **枪口火光辐射与火控/热成像**：补齐动态面光源与配置接线；修复火控/热成像镜内 `%rangefinder%` 未解析；
  枪口面光源开关（`MuzzleSurfaceLight` / `LegacyMuzzleLight` / `ExplosionSurfaceLight`）默认开启。
- **游戏内配置项与语言键**：恢复渲染、枪声与警告相关缺失的 Cloth Config 条目；补齐三语（`en_us` / `zh_cn` / `zh_tw`）缺失配置键与游戏内文本。
- **缺失资源与统计修正**：补齐原版附魔/物品标签、蘑菇标签、`tacz:gun_pack_injection` 战利品表、`gui.json` 图集与 Punchy Mixin 注册；
  修正 `lrtactical:advancement/recipes/smith_table.json` 的 `recipes` 键为 `recipe`。

### LRTactical 全量模块（原 R2 合并）

- 从 26.3 线同步 LR 全量：LR Java 109 → **144 类**，新增 `flash_shield` 闪光盾
  （`FlashShieldItem` / `FlashShieldItemRenderer` / `LivingEntityFlashShieldMixin`）、
  `Backstab` 附魔、`BurnedEffect` / `EffectCureProtection`、屏震 `ScreenShake`、
  自定义音效包 `ServerMessageCustomSound`、LR 第三人称 PAL 动画（`LrPalAnimations` /
  `LrPalRotationAdjustment`）、切换使用模式 `ConsumableToggleUse` + `MinecraftToggleUseMixin`、
  盾牌/反馈网络包等。
- 导入原作资源根 `src/lrtactical_assets/resources/`（273 个记录文件）与主资源
  `assets/lrtactical`、`data/lrtactical`（34 文件），`build.gradle` 的
  `sourceSets.main.resources` 增加该资源根，`processResources` 把
  `LICENSES/LRTactical-Assets.NOTICE.md` 与 `LRTACTICAL_ASSETS.tsv` 打进
  `META-INF/licenses`；`mods.toml` 描述改为完整内置 LR 模块与 ARR 声明。
- LR 同步协议升为 **`lr2`**（`LrNetworkHandler.VERSION`）：新增反馈/动画/屏震/自定义音效包
  并改动投掷物生成数据粒子格式，混合 `lr1`/`lr2` 端不能互解。
- tacz 侧接线：`ClientSetupEvent` 注册 LR 客户端重载监听；`PlayerAnimatorCompat` 初始化
  `LrThirdPersonAnimation`；`CreativePackFilters` 识别 `lrtactical` 命名空间与
  `ICustomItem`；`InteractKeyTextOverlay` 接 `LrInteractKey.mainHandHoldsMelee`；补
  `com.tacz.guns.util.BufMapCodec`。
- **移除 9 个内置 LR 测试物品**（`test_medkit` / `test_knife` / `test_c4` / `test_flashbang` /
  `test_gas_grenade` / `test_grenade` / `test_smoke_grenade` / `test_splash_grenade` /
  `test_sticky_grenade` 的 index 与 recipe，共 18 个 `test_*.json`）。旧世界里的这些物品
  不会自动转换，升级前请备份并替换。

### 12-25 渲染修复（与 26.4 `1ec01a65` / 1.21.11 `4a0d50e4` 同源，原 R2 合并）

- **剪枝植物表面受光随机偏移**：`SurfaceProjection.project(...)` 增加模型面投影，
  剪枝植物按 `BlockState#getOffset(pos)` 的模型随机偏移对齐受光副本；`SurfaceLights`
  增加模型受光批次（`ModelDraw`，`QuadInstance.putBakedQuad` + `bias` 抬离）。
- **受光层背面剔除**：`FlashMaterials` 新增 `Layer.SURFACE_MODEL` 与 `surfaceModel(...)`，
  对 `SURFACE_MODEL` 启用 `.withCull(true)` 且不写 `NO_OVERLAY`。
- **热成像光影深度补偿开关生效并默认开启**：
  `RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION` 默认 `false → true`，
  `ScopeThermalCapture.beginFrame` 的 `shaderPack` 门加入
  `RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION.get()`；关闭后回退
  `NATIVE` 深度。三语 lang 补该配置键及 `.desc`；`scripts/verify_lr_assets.py` 换 26.3 的双资源根版本。

### 26.1.2 专属 API 适配（LR 全量落地时踩到的 26.1.2 差异）

- `minecraft.gui.screen()` → 字段 `minecraft.screen`（`LrPalRotationAdjustment`、`ConsumableToggleUse`）；
- `KeyMapping` 在 26.1.2 没有 `matches(InputConstants.Key)` 重载：`ConsumableToggleUse` 改
  `matches(KeyEvent)` / `matchesMouse(MouseButtonEvent)`，`MeleeAttackKeys` 改
  `key.equals(mapping.getKey())`；
- `EffectCloudGrenadeEntity` 保留 26.1.2 旧拼写 `isInstantenous()` / `applyInstantenousEffect(...)`；
- `LivingEntity#blockUsingItem` 在 26.1.2 为 **2 参** `(ServerLevel, LivingEntity)`，
  `LivingEntityFlashShieldMixin` 按 26.1.2 字节码改 `@Shadow` 与调用；
- 与 26.2 共通的差异：`PoseStack.rotate` → `mulPose`、`InputConstants.isKeyDown(window, key)`、
  `Type.KEYSYM`、`Player.drop` 两参 / `Player.swing` 单参、`JumpSwayUtil.resetTimestamps()`、
  `ClientPacketHandlers.refreshCreativeTabContents()`、`SafeAdjustmentModifier` 类与构造 `public`。

### 1.2.0 基线内容（原 R1）

全量移植姊妹项目 `26.1.2` 线 1.2.0 的行为，并补齐源码级等价审计发现的遗漏：
Bedrock 动画 `particle_effects` 与动画状态机 exiting epoch、Lua 脚本 API 守卫、
`SoundData` 随机音量/音高与 vanilla `SoundEvent` 回退、工作台配方组件与结果序列化、
空手筛选提示与配方选择、内建 OEM 配件元数据/排序/提示、快捷卸弹 Mixin 接线、
多方块结构旋转、PAL 兼容 API、弹壳显示覆盖、弹孔/燃烧命中包与表面粒子路由、
第一人称弹道旋转冻结，以及标靶/雕像主人档案的原生 `ResolvableProfile` 持久化、
旧 `owner_name`/`Owner` 标签迁移、异步身份解析与渲染插值。

验证：原 R2 的 LR 全量与 12-25 渲染修复由 GitHub Actions 在 `arena/2612-lr-full` 头 `13402b2c` 完成
`consistency` / `compile-check` / `build`（含 NeoForge JUnit `:test`）全绿；本次 R1 重发的源码由新 tag 的
GitHub Actions 重新执行 `compile-check` / `build` / `release`（`verify_release.py --artifact` L0 门禁）并产出 jar。
**本轮未重跑游戏内实机测试**；2026-12-20 的客户端冒烟只证明 TaCZ 核心路径，不自动覆盖可选 Mod 矩阵、光影/热成像或完整专服流程。
本线独有的移植坑见 [`docs/records/PITFALLS_26_1_2_20261225.md`](docs/records/PITFALLS_26_1_2_20261225.md)。
有意保留 Renovated 的 Glock 17 draw 音效清理与 XMAG 空仓换弹保护。
## 1.1.8+neoforge.26.1.2.R3-hotfix4 — 未发布

> 跟进本仓库 `1.21.11` 分支 [PR #64](https://github.com/q14433686-arch/TaCZ_Renovated/pull/64)、
> [PR #66](https://github.com/q14433686-arch/TaCZ_Renovated/pull/66)
> 与姊妹项目 `26.1.2` [PR #119](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/pull/119) /
> `1.21.11` [PR #120](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/pull/120)，
> 版本号仅变更源码标识，保持 `1.1.8` 核心及 NeoForge build metadata；尚未发布。
> 先前方块与标靶同步提交及本次工作台/拾取修复提交的 GitHub Actions 完整构建、编译检查与一致性检查均已通过，分别见
> [同步 CI 记录](docs/records/SISTER_SYNC_2612_CI_20261027.md) 与
> [工作台 CI 记录](docs/records/WORKBENCH_PICKUP_CI_2612_20261027.md)；**本线尚未实机验证**，
> API 证据、加载器差异与待测矩阵分别见 [`docs/records/SISTER_SYNC_2612_20261027.md`](docs/records/SISTER_SYNC_2612_20261027.md)
> 与 [`docs/records/WORKBENCH_PICKUP_2612_20261027.md`](docs/records/WORKBENCH_PICKUP_2612_20261027.md)。

### 修复

- **双格工作台**：移除 `AbstractGunSmithTableBlock` 手工克隆掉落及提前静默清除另一半的 `affectNeighborsAfterRemoval`，
  改由邻接更新移除伴随半边、根半边战利品表统一负责单次掉落与 `BlockId` 拷贝；`GunSmithTableBlockB` 创造模式抑制判据翻正为挖 `HEAD` 时清除 `FOOT`。
  Carry On 仍通过根半边重定向拾取并在放置时重建另一半。
- **雕像**：在服务端 `StatueBlockEntity#preRemoveSideEffects` 按移除前状态方向掉出持有的枪械并清空槽位；
  `StatueBlockEntity` 与 `TargetBlockEntity` 的持久化补齐 NeoForge `BlockEntity` 父类 `super.loadAdditional` / `super.saveAdditional` 调用。
- **标靶与标靶矿车**：用 `TargetOwnerProfiles`（`ResolvableProfile#createUnresolved`）替代在 authlib 7+ 下因 null UUID 抛异常的 `GameProfile`，
  `TargetBlockEntity` 对称读写 `owner_name` 并在缺失键时清空旧值；客户端通过 `TargetOwnerSkins`（`PlayerSkinRenderCache#getOrDefault`）异步获取皮肤、异常回退默认皮肤，
  标靶矿车按自定义名变化刷新档案且仅在 `extractRenderState` 阶段解析贴图。
- **工作台配方校验与同步过滤**：服务端 `TableRecipeManager` 与客户端 `CommonNetworkCache` 均通过 `TableRecipe#validationError` 整条拒绝缺失材料列表、缺失结果或含 `null`/尾逗号空项的配方并记录配方 ID，服务端不再把被拒原始 JSON 写入同步缓存；`GunSmithTableRecipe` 对材料列表作防御性快照，界面、合成菜单、`TimelessAPI`、JEI 与 REI 构造前均做校验，不通过静默删项降低合成成本，显式 `materials: []` 保留原语义。
- **Carry On 双格拾取**：核对 Carry On `2.10.0`（`26.1.2`）`PickupHandler#tryPickUpBlock`，将非根半边到根半边的重定向推迟至点击格完成距离与通用条件检查之后（首个 `CarryOnDataManager#getCarryData` 调用前），并拒绝缺失或朝向不匹配的孤立半边，防止 `pickupAllBlocks` 搬走残缺半边。
- **守卫与离线测试**：新增 `scripts/verify_block_drops.py`、`scripts/verify_block_entity_persistence.py`、`scripts/verify_sister_recipe_sync.py`、
  `tests/test_sister_block_sync.py`、`tests/test_sync_guards.py`，以及接入 Gradle `check`（JDK 25）的
  `targetProfileTest`、`targetBlockEntitiesTest`、`workbenchRecipeValidationTest`、`carryOnPickupTest` 与模拟目标 Mixin 注入测试 `carryOnTransformTest`，并挂入 `.github/workflows/build.yml`（均为离线回归，**未在游戏内或真实 Carry On 环境验证**）。

## 1.1.8+neoforge.26.1.2.R3-hotfix3 — 2026-10-21

> 同步姊妹项目 [TaCZ_Refabricated_Unofficial](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)
> `26.1.2` 分支至 `5bf6352`（含 26.3 线弹孔朝向修复的 26.1.2 回移），并新增 YSM（Yes Steve Model）兼容门面。
> **运行期尚无维护者实机 PASS**，源码与离线校验以 `compile-check` / `verify_bullet_hole_orientation` / `verify_ysm_compat` 为准。
> 与「开光影世界全透明」问题**无关**，后者另行跟进。

### 修复

- **弹孔朝向修复**：同步姊妹 26.1.2 PR #112（来源 26.3 线 `e1f57a2`）的粒子朝向/法线偏移修正。
  将方向旋转应用到 vanilla XY 粒子四边形时补齐局部 +Z→+Y 基变换（`Rx(-90°) * Rz(180°)`），维持现有 UV 角序；
  防 z-fighting 改为沿命中面法线偏移，并显式保持相机相对坐标。新增六面几何与源码静态验证
  `scripts/verify_bullet_hole_orientation.py`（5 项通过）。详细回移范围、暂缓项与基线差异见
  [`docs/YSM_COMPAT.md`](docs/YSM_COMPAT.md) 的同步记录链接与 [`docs/SYNC_26_3_BACKPORT_26_1_2_20261021.md`](docs/SYNC_26_3_BACKPORT_26_1_2_20261021.md) 的姊妹侧原文。
  验证限制：离线四元数模型 + 静态源码检查，不替代客户端六面实机验证。

### 新增

- **YSM（Yes Steve Model）兼容门面**：新增 `com.tacz.guns.compat.ysm.YsmCompat`（9 个 molang 变量
  `tac_hold_gun` / `tac_gun_type` / `tac_gun_id` / `tac_is_fire` / `tac_is_aim` / `tac_is_reload` / `tac_is_melee` / `tac_is_draw` / `tac_fire_mode`），
  语义逐条对齐 YSM 1.20.1 Forge 版 `TacBinding`/`TacAnimHandler`；内部改用 `instanceof IGunOperator`
  而非无检查转型，索引失败/实体未被 mixin 时返回中性值并只记一次 WARN。另提供 `beginSelfFlashPass()/endSelfFlashPass()`
  成对控制 `MuzzleFlashRender.isSelf`/`ShellRender.isSelf`。
  第一人称渲染归属握手：`YsmCompat.setExternalGunRender(true)` 让外部渲染器声明「这一帧的枪我自己画」，
  `ItemInHandRendererMixin` 据此早退，避免与 YSM 在定位点上 `renderStatic` 出的枪重叠；标志由 `ClientTickEvent.Post` 每 tick 复位。
  新增客户端配置 `YsmCompat`（`tacz-client.toml`，默认 `true`）。YSM 侧 compat 仍为 stub（`TacCompat.isLoaded()` 恒 false），
  故装在一起暂无枪械动画，不构成「YSM 已适配完成」。契约见 [`docs/YSM_COMPAT.md`](docs/YSM_COMPAT.md)，
  离线验证 `scripts/verify_ysm_compat.py`（11 项通过）。

## 1.1.8+neoforge.26.1.2.R3-hotfix2 — 2026-09-13

> 以下为**静态修复、待实测**：前三项由姊妹项目 refab 26.2(main) 侧针对玩家日志 `mclo.gs/39JqB2p`
> 的可见 bug 修复移植而来，第四项同步 refab 26.1.2 PR #92 的 mesh 光影修复；第五项同步
> 姊妹 26.1.2 PR #101 的第一人称手部错位修复（`zRot=±0.1`）。同代码、同机制，
> CI 编译门以本分支 compile-check / build 为准；
> **运行期尚无维护者实机 PASS**。与「开光影世界全透明」问题**无关**，后者另行跟进。
> 可见 bug 三项的证据与适用性矩阵见
> [`docs/records/VISIBLE_BUGS_39JqB2p_2612_20260908.md`](docs/records/VISIBLE_BUGS_39JqB2p_2612_20260908.md)；
> 手部错位修复见 [`docs/records/R3_CONFIRMATION_2612_20260907.md`](docs/records/R3_CONFIRMATION_2612_20260907.md) 的补充记录。

### 修复

- **启动期约 250 行 `Recipe tacz:… can't be placed due to empty ingredients` WARN**：
  1.21.11+ `RecipeManager#finalizeRecipeLoading` 对 `!isSpecial() && placementInfo().isImpossibleToPlace()`
  的配方逐条告警，NeoForge 的 `RecipeManager` 补丁不改这条；`GunSmithTableRecipe` 现覆写
  `isSpecial()=true`。工作台与 JEI/REI 均直接取 `TableRecipeManager`，配方列表与合成不变。
- **切到格洛克 17 报 `Missing gun sound resource … p24_pi_golf17_stockskel_raise`**：
  默认枪包 `glock_17.animation.json` 的 raise 段引用了不存在的音效（上游手误），已删该段 `sound_effects`。
- **Iris 下六行 `Found perfect program match for minecraft:pipeline/entity_cutout: HAND_CUTOUT` WARN**：
  移除 `IrisCompat#assignCommonEntityPipelinesToHandIfNeeded()` 及其两处调用点
  （`GunModClient` 启动期 `enqueueWork` / `GunItemRendererWrapper` 手部 pass）与 `ShaderCompat` 门面。
  经 Iris 1.21.11 / 26.1 / 26.2 三分支 `IrisPipelines` 源码核对：vanilla `ENTITY_*`/`ITEM_*` 管线本就
  按「绘制时刻是否在手部 pass」逐 draw 分派，且对已注册管线 `assignPipeline` 直接抛
  `Shader already assigned` 被我们吞掉 —— 该调用从未生效，只刷日志；`assignPipeline` 仍保留给
  `tacz:pipeline/scope_*` 与 mesh 管线。这是**去掉一个 no-op**，不是新增光影兼容。
- **高模枪开光影检视时多数角度偏黑 / 反射异常（Iris setup 的 RenderPass 生命周期）**：
  同步姊妹 refab 26.1.2 PR #92 提交 `9412e08`。Iris 26.1 `MixinGlCommandEncoder#trySetup` 仅在
  `!iris$isSetUp()` 时上传 `iris_NormalMat` / `iris_ModelViewMatInverse` 并通知 albedo/PBR，
  到 `finishRenderPass` 才清除；本线 `PolyMeshGpuRenderer#drawList` 原本让全部骨骼共用一个 pass，
  per-draw MV push/pop 只对第一根骨骼生效。现光影下**每根骨骼独立 pass**（无光影仍单批次），
  保留 MV push/pop、VBO 缓存、pass 外资源准备与 scope mask 配对；不新增 Iris mixin、不翻转法线。
  新增无依赖回归 `./gradlew meshRenderPassTest`（挂入 `check`），是生命周期模型回归而非实机 GL 测试。
  更正 2026-09-01「仅压栈即与 26.2 等价」的旧结论。**性能与外观均未实测**；该症状早于上面三项，
  不归因于删除 `assignCommonEntityPipelinesToHandIfNeeded`。证据见
  [`docs/records/MESH_GPU_IRIS_PASS_LIFETIME_2612_20260908.md`](docs/records/MESH_GPU_IRIS_PASS_LIFETIME_2612_20260908.md)。
- **第一人称手部错位（`zRot=±0.1`）**：同步姊妹 26.1.2 PR #101（来源 1.21.11 线 `61ab4a0`），中和 vanilla 1.21.9+
  `AvatarRenderer#renderHand` 新增的 `leftArm.zRot=-0.1F` / `rightArm.zRot=0.1F`，在 `RenderHelper#renderFirstPersonArm`
  每次 vanilla 手部调用后将两条手臂 `zRot` 清零，精确还原 1.21.1 语义；两条一起清，避免双持时后一次污染前一条。

## 1.1.8+neoforge.26.1.2.R3 — 2026-09-07

> 包含与姊妹项目 [TaCZ_Refabricated_Unofficial](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)
> `26.1.2` 分支提交 [`6a4c21c2`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/commit/6a4c21c2)
> 的语义同步，以及 NeoForge 其他版本线的适用修复。
> **维护者实机测试 PASS（2026-09-07，本轮会话确认）**，不是跨分支继承的结论。
> 本线确认与 R3 构建验证见
> [`docs/records/R3_CONFIRMATION_2612_20260907.md`](docs/records/R3_CONFIRMATION_2612_20260907.md)；
> 未逐项留档的兼容环境与发布流水线运行状态另行说明。

### 修复

- **枪包 Lua 脚本缺少 `string` 标准库**：适配 NeoForge 1.21.11 线
  [`47960aec`](https://github.com/q14433686-arch/TaCZ_Renovated/commit/47960aec11c83baa89a6c6d873c50825dbc00367)。
  经核对，两线修复前 `ScriptManager` 与内置 LuaJ 3.0.1 jar 均相同；在共用脚本工厂补载
  `StringLib`，修复 `string.format` 等访问因缺库报 nil 错误的问题，并恢复字符串方法式调用。
  不引入 Figura fork、不改变本线 Java 25 / NeoForge 26.1.2 配置，也不额外加载 IO / OS 等库。
  本线最小脚本已验证修复前失败、修复后通过；新增独立 Lua 回归，47 个内置 Lua 脚本编译通过
  （未执行游戏逻辑）。**本项随本线 R3 修复由维护者确认实机测试 PASS（2026-09-07）**；
  不据此宣称所有第三方枪包及其版本均已验证。
  来源取舍、API 证据与验收边界见
  [`docs/records/SCRIPT_STRINGLIB_RESTORE_2612_20260906.md`](docs/records/SCRIPT_STRINGLIB_RESTORE_2612_20260906.md)；
  后续本线 CI 补验见
  [`docs/records/RELEASE_WORKFLOW_PORT_2612_20260907.md`](docs/records/RELEASE_WORKFLOW_PORT_2612_20260907.md)。

- **七个事件处理器「静默失效」批量接线**（移植时只带了方法逻辑、漏了 NeoForge 总线注册，
  配置开了也毫无反应；证据与扫描记录见
  [`docs/records/WIRE_DEAD_HANDLERS_2612_20260902.md`](docs/records/WIRE_DEAD_HANDLERS_2612_20260902.md)）：
  - **跨维度服务端枪械状态机不刷新**（陈年 bug：跨维度后客户端演完整套换弹动画、
    服务端因 `reloadStateType` 残留直接早退不加子弹）：接
    `PlayerEvent.PlayerChangedDimensionEvent`（玩家，26.x 跨维度是同一实例被物理移动，
    必须显式重置）＋ `EntityTravelToDimensionEvent`（非玩家生物，防御性；当前版本生物
    跨维度是复制的、mixin 状态本就不随 NBT 走）。
  - **服务端 BURST 连发只打出第一发、Lua `safeAsyncTask` 永不执行**：
    `CycleTaskHelper.tick()` 无人调用，现接 `ServerTickEvent.Post`（本轮扫描新发现）。
  - **服务端配置解析器不跑**：`HeadShotAABBConfigRead`（第三方生物自定义爆头 AABB）与
    `InteractKeyConfigRead`（交互键黑白名单）接 `ModConfigEvent.Loading/.Reloading`
    （mod 总线自动路由），首次加载、热重载与登入同步均触发。
  - **`AutoReloadWhenRespawn` 重生自动装弹无反应**：接 `PlayerEvent.PlayerRespawnEvent`。
  - **子弹射钟不响、`DestroyGlass` 射玻璃不碎**：`BellRing` / `DestroyGlassBlock`
    接 `AmmoHitBlockEvent`（游戏总线）。
  - **工作台/改装台全屏界面下快捷栏穿模**：`PreventsHotbarEvent` 迁至
    `RenderGuiLayerEvent.Pre` + `VanillaGuiLayers.HOTBAR`（26.x GUI 架构的对应钩子）。
  - **主手持枪可以左键挖方块（服务端侧无兜底）**：`PreventGunClick` 接
    `PlayerInteractEvent.LeftClickBlock`（客户端拦截原本就在，本条是服务端权威侧）。

- **收枪（put-away）动画不渲染**：`LocalPlayerDraw#doPutAway` 从来没人调
  `KeepingItemRenderer#keep()`（上游把该调用写成注释，本仓继承），于是第一人称手部渲染
  在切枪当帧就换成新枪、旧枪的 `put_away` 一帧都画不出来，观感是「收枪动画被吞、切枪瞬间完成」。
  现补回 `keep()`（唯一调用点，条件对齐上游 `isInitialized()` 语义，新增
  `AnimateGeoItemRenderer#hasInitializedStateMachine`），并把 `keep()` 的时间窗守卫从
  「窗口未过期一律忽略」改为「最新一次收枪接管」（同物品且请求更短仍忽略，不截断正在
  播放的动画），修快速连切时第二把枪没有收枪动画的问题。
  内置 LRTactical 的近战 / 投掷物 / 消耗品渲染器继承同一基类，一并获得该窗口（**行为扩大**）。
  机制、加固论证与实测清单见
  [`docs/SYNC_PUTAWAY_KEEP_26_1_2_20260902.md`](docs/SYNC_PUTAWAY_KEEP_26_1_2_20260902.md)；
  本项纳入本线 R3 修复的维护者实机 PASS 确认；开镜切枪、光影、与 Viewmodel Changer
  等模组的专项共存矩阵未逐项新增记录，不据此扩大兼容性结论。

- **创造模式搜索栏搜不到物品（防御性修复 / 时序隐患）**：`ClientPacketHandlers#onSyncGunPack`
  收到枪包同步后两次调用静态 `CreativeModeTabs.tryRebuildTabContents(...)` 重建标签页展示列表，
  但没有重建 `SessionSearchTrees`（1.21.x 起搜索栏查的是异步构建的 `FullTextSearchTree`），且把
  vanilla 静态 `CACHED_PARAMETERS` 钉成与屏幕后续相同的参数，导致原版屏幕因「参数未变」跳过搜索树
  重建、搜索栏整体失效。26.2 / 1.21.11 线已实机复现（同源修复：1.21.11 线 PR #41）；**26.1.2 线
  最初移植时未单独确认复现**（同步到达更早、if 块可能整体跳过），但代码缺陷完全一致，现镜像原版
  `CreativeModeInventoryScreen#tryRebuildTabContents` 同款逻辑显式补调
  `updateCreativeTooltips` / `updateCreativeTags`。补丁为惰性（if 块不执行则无任何变化）。
  记录见 [`docs/records/CREATIVE_SEARCH_SYNC_FIX_2612_20260903.md`](docs/records/CREATIVE_SEARCH_SYNC_FIX_2612_20260903.md)。
  **本项随本线 R3 修复由维护者确认实机测试 PASS（2026-09-07）**，不倒改最初复现记录。

### 开发与发布流程

- **新版本发布工作流**：复查 1.21.11 的 `03eb457e` 后，移植其按 tag 构建并创建
  GitHub Release 的流程，按本线 Java 25、精确版本/tag 校验、JarJar/元数据/mixin/AT
  L0 门禁、commit + SHA-256 留痕重写；修正来源的无效 `gh release create --tag-name`
  参数，不选择“第一个 jar”，不覆盖已有 Release，默认创建草稿。
  正式件 [`.github/workflows/release.yml`](.github/workflows/release.yml) **已由维护者上线**，
  与 [`docs/publish/ci/release.yml`](docs/publish/ci/release.yml) 同源；R3 发布正文已同步，
  17 项离线门禁回归通过。工作流上线不等于发布上传或最终 tag 的 L0 检查已经运行。
  上线说明见 [`docs/publish/ci/README.md`](docs/publish/ci/README.md)，
  逐提交取舍与本线验证见
  [`docs/records/RELEASE_WORKFLOW_PORT_2612_20260907.md`](docs/records/RELEASE_WORKFLOW_PORT_2612_20260907.md)。

## 1.1.8+neoforge.26.1.2.R2 — 2026-09-02

> R2 = R1-hotfix 之后回传的 26.2 修复 + 姊妹渲染线（v1–v5：TML Mesh 加载器 / PIP 二次渲染 /
> 镜内裁切与低倍率豁免 / tacz:nbt 材料 / 开镜距离补偿）。**运行期行为已由维护者实机验证**
> （2026-08-31–09-01，高模枪包 + Sodium + Iris/ComplementaryUnbound；本轮各修复项即实机
> 发现）；未逐条留档的复测项与代码级未核验点见
> [`docs/MESH_LOADER.md`](docs/MESH_LOADER.md) §5 与
> [`docs/SCOPE_ARM_CLIP_26_1_2_2026_09_02.md`](docs/SCOPE_ARM_CLIP_26_1_2_2026_09_02.md) §5。

### 新增

- **内置 Mesh 加载器（TML）**：枪包可在 geo.json 骨骼上携带 `poly_mesh` 网格
  （`"model_type": "mesh"`），由本 mod 直接解析渲染；带第一人称 / 世界语境的 GPU
  静态烘焙、按光照档 LRU 缓存 + 每帧烘焙额度、目镜孔径裁剪与低倍镜豁免。移植自
  VellEagle/TacZMeshLoader（GPL-3.0，经姊妹项目中转）；配置见 `tacz-client.toml`
  `[mesh_loader]`（19 项，Cloth「渲染」页同步），说明与复测矩阵见
  [`docs/MESH_LOADER.md`](docs/MESH_LOADER.md)。**运行期未验证**，实机前请按其中 §5 逐条测。
- **镜内画中画（PIP）与镜内裁切**：除经典整屏变焦外，新增 PIP 重投影与 PIP 二次渲染
  两种瞄具模式（`RenderConfig` 的 `ScopePip*` 键，默认关）；镜内文字 / 手臂 / 火光 /
  枪身 / 配件的孔径裁剪，以及低于 `ScopePipMinMagnification`（默认 4×）时不裁的
  低倍镜豁免。机制与验收见
  [`docs/SCOPE_PIP_RERENDER_IRIS_PORT_2612_20260901.md`](docs/SCOPE_PIP_RERENDER_IRIS_PORT_2612_20260901.md)、
  [`docs/SCOPE_ARM_CLIP_26_1_2_2026_09_02.md`](docs/SCOPE_ARM_CLIP_26_1_2_2026_09_02.md)
  与 [`docs/MESH_OCULAR_CLIP_IRIS_ROUTE_20260901.md`](docs/MESH_OCULAR_CLIP_IRIS_ROUTE_20260901.md)。
  **同上，运行期未验证**。
- **tacz:nbt 配方材料**：工作台配方支持 `type: "tacz:nbt"`（`TaCZPackUpgrader` 形态）
  以及无 `type` 的 `{item + nbt}` 隐式写法，统一按本仓 NeoForge 原生
  `tacz:partial_nbt` 自定义材料解析（宽松子集匹配；旧的静默丢弃 nbt 行为已修，
  材料格不再显示裸枪）。

### 修复

- **LR 长按右键的「幽灵使用」**：手雷 / 闪光弹 / 消耗品用完还没松手时，原版输入循环
  会立刻再开一次使用（`Minecraft#startUseItem`），导致进度条空读一遍、姿势与进度
  定格卡住。新增 `UsePressGate`（一次按压只消耗一次使用，右键抬起才解锁）+
  `MinecraftUseRestartMixin`（`startUseItem` HEAD 取消），并新增 `StuckUseRecovery`
  兜底：可预燃投掷物若陷进服务端不存在的使用状态，超过最长预燃 + 20 tick 余量后
  本地 `stopUsingItem()` 自行恢复（不发包、不误触发投掷）。
- **LR 冷却两端分叉**：`ThrowableItem#use` / `ConsumableItem#use` 改为两端都查各自的
  冷却表（服务端 `SERVER_COOL_DOWNS` / 客户端 `CLIENT_COOL_DOWNS`），不再「客户端
  一律乐观放行」——消除「服务端在冷却中、客户端却凭空起一轮使用」的状态分叉；
  服务端仍是投掷/消耗的唯一权威。
- **耳鸣消声注入点**：从 `SoundEngine#calculateVolume(SoundInstance)` 搬到
  `AbstractSoundInstance#getVolume()`。26.x 引擎里 `play()` 不经过外层重载
  （refab 对 26.2 字节码核对），旧注入点只压到「可 tick 音效」与改滑条重算的那批，
  表现为「有时闷有时不闷」；新注入点覆盖新播放 / tick 更新 / 改滑条三条路径，
  耳鸣声以 `instanceof` 豁免，不再依赖 `SoundSource` 类别（保持 `PLAYERS`）。

### 资源

- 新增 `assets/lrtactical/sounds.json`（顶层无 `_comment`，逐字节照抄 refab；顶层
  注释键会让引擎整体反序列化失败，耳鸣声 `NOT_STARTED` 的根因）。
- 新增 `sounds/stun_ringing.ogg`（28566 B）、`textures/mob_effect/deafened.png`（302 B）、
  `textures/mob_effect/blinded.png`（188 B）—— 之前缺文件，效果图标显示为紫黑块、
  耳鸣声无音源。
- 新增 `scripts/verify_lr_assets.py`（`--strict` 校验 sounds.json 结构 / ogg / 效果图标）
  与 `scripts/gen_effect_icons.py`（自绘 18×18 图标，不依赖 Pillow）。
- `DeafenState#tick` 接住 `SoundManager#play` 的返回结果，非 `STARTED` 时 WARN 一次，
  消息内列出三个已知坑（sounds.json 顶层坏键 / ogg 缺失 / 音量滑条为 0），
  避免「耳鸣不响却无日志」的排查盲区。

### 品牌

- 新增本仓库原创 `icon.png` / `logo.png`（青色四段瞄具环 + 铜色 R），并写入
  `neoforge.mods.toml` 的 `logoFile`。未使用官方 TaCZ 图标（CC BY-NC-ND 4.0
  禁止再创作），也与 Fabric 姊妹项目那套官方原图区分开。

### 文档

- 重写 CurseForge、Modrinth 与 MC 百科发布正文：按项目级长期说明与版本级
  Changelog 分层，删除冗长、重复及过度承诺的内容。
- MC 百科文案改为可直接使用的 BBCode，并为本项目 CurseForge 页面（Project ID
  1663324）、原始项目、直接上游、源码、Release、Issues 与许可文件补齐跳转链接。
- `docs/publish/RELEASE.md` 改为覆盖 26.2、26.1.2、1.21.11 的内部更新规范，明确
  活文档 → Release notes → 平台 Changelog 的同步顺序及“测试结论不得跨分支继承”。
- 新增 [`docs/MESH_LOADER.md`](docs/MESH_LOADER.md)（TML 主文档：来源/许可、19 项
  配置、26.1.2 消费点与 v5 修正、复测矩阵、设计不变量、枪包作者 §8）与
  [`docs/SCOPE_ARM_CLIP_26_1_2_2026_09_02.md`](docs/SCOPE_ARM_CLIP_26_1_2_2026_09_02.md)
  （镜内裁手 + 低倍镜豁免 + 验收清单）；`PORT_..._20260901.md` 追加 v5 补丁段。
- README §2/§3/§6/§7 与 [`LICENSES.md`](LICENSES.md) 同步：项目范围补 TML/PIP，
  §3 由「不是 PIP」改写为「三类模式」，§6 补未实机边界，§7 补 TML 的
  VellEagle/GPL-3.0 来源与“不构成授权背书、上游问题回 TML 仓库”声明。

## 1.1.8+neoforge.26.1.2.R1-hotfix — 2026-08-27

> 版本号写法自 `R1.hotfix` 统一为 `R1-hotfix`（连字符风格，与 refab 来源分支的
> `R2-hotfix2` 一致；`-` 位于 `+` 之后的 build metadata 内部，不构成 pre-release）。

R1 后从 26.2 分支回传的修复与功能跟进（Iris 高倍镜裁剪 / ADS bob-scale 尝试
已在 26.2 上游实证失败后回退，本版本不含）。

### 修复

- **LR 投掷物**：站立不动时每 tick 向所有 LR 动画状态机广播 `INPUT_IDLE`，与官方手雷脚本里
  用作取消拔销的字面量 `"idle"` 撞名，导致静止拉栓反复抖动、走动反而正常。移动输入
  现只发给近战，匹配官方 LR `ClientEventsHandler#tickAnimation` 语义。
- **LR 投掷物**：可烹饪手雷（cookable）在满引信（remaining = 0）时实体首 tick 因
  `life > 0` 判断跳过 `onDeath` 导致不爆炸；条件改为 `life >= 0`，C4 等
  `life_time = -1` 的遥控物仍然永生。
- **LR 投掷物**：使用进度条（`UsingProgressOverlay`）分母按 90% 引信长度算，导致满烹饪
  时进度条永远到不了头；改为完整 `lifeTime`，匹配手中即引爆的行为。
- **LR 近战**：`MeleeDisplay` record 缺失 `display_offset` 字段声明，而 `create()`
  已读取 `pojo.displayOffset`，从源码构建会直接 `compileJava` 失败。
- **Punchy 兼容**：Punchy 在第一人称独立叠加手臂骨骼与行走/冲刺/视角滞后矩阵，
  覆盖了 TaCZ/LR 已烘焙好的枪+手动画。新增 5 个 `@Pseudo` mixin + `PunchyCompatMixinPlugin`
  （仅当 Punchy 在加载列表时启用），让 TaCZ 手持模型走 Punchy 支持的物品黑名单/
  让步路径，普通物品仍由 Punchy 接管。
- **烟雾粒子**：烟雾弹粒子硬编码全亮 `0xF000F0`，夜战时烟幕自身发光不自然；改按官方
  0.4.3 采环境光（天光/块光最低各 2，两者都 ≤2 时再扫六邻格取较大值）。

### 新增

- **LR 0.4.3 跟进**：display JSON 新增 `display_offset` 与 `entity_transform` 字段，
  近战/投掷物第一人称及飞行实体姿态按内容包定义应用变换；投掷物实体无 display 时
  沿用旧占位姿态。
- **LR 消耗品**：新增 `ConsumableItemRenderer`、`ConsumableDisplayInstance`、
  `ConsumableDisplayManager`、`ConsumableAnimationStateContext`，消耗品物品在内容包
  提供 display JSON 时走 Bedrock/Lua 第一人称渲染（服务端效果与 R1 一致）；
  `HasCustomDisplayProperty`、`LrClientAssetsManager`、`LrTacticalAPI` 同步扩展。

## 1.1.8+neoforge.26.1.2.R1 — 2026-08-22

首个发布版。三条战线在同一版本收口，全部经用户实机验收
（LAN 双轮 + 专用服务器 L2/L3 + 枪包专项 + LR 单机/专服专项，
records/SERVER_TEST_*、records/LR2_INVENTORY.md 全程台账）。

### 更名

- **项目更名：TaCZ: Renovated**（原"TaCZ NeoForge 26.1.2（非官方移植）"）。
  只改显示名，**modId 仍为 `tacz`**，枪包兼容不受影响。
  决策记录：`docs/records/NAMING_DECISION.md`。

### 新增：LRTactical 内置层（WP-LR2）

- throwable/melee/detonator/consumable 四类基础物品、五类投掷行为
  （explode/sticky/smoke/stun/effect-cloud）、数据装载与网络同步
  （独立载荷通道 `lr1`）、反馈层（三类 tooltip / 使用进度 HUD / 分类冷却遮罩）。
- 依赖 `lrtactical` 的内容包**完整可用**。
- 范围界定：flash_shield 未含（独立子系统 + ARR 美术，与姊妹项目同边界）；
  原作美术零打包，道具模型/贴图由内容包提供；无内容包时显示原版占位模型。
- 实现要点：LR init 包全量 DeferredRegister 重写（根治 WP07 A 类注册时序坑，
  当年 r30 的未定位启动崩溃未复现——E-13 闭案）；本仓补齐 NeoForge 路径必需的
  `items/*.json` 与 `particles/smoke_cloud.json`（本仓实现所需，非上游缺陷）。

### 修复（联机战役，Beta-1 → R1）

- **专服致命**：四个物品类（枪/弹药/配件/工作台）的 `getName` 覆写调用 client 索引，
  `/give` 等服务端路径触发即 `NoClassDefFoundError` 崩服（26.1 起 NeoForge 不再按
  `@OnlyIn` 剥离成员，上游祖传写法失效）。改走 common 索引。
- **联机致命**：`ServerMessageGunDraw` 空 ItemStack 编码崩溃——加入/空手切枪把视野内
  所有玩家踢下线。改 `ItemStack.OPTIONAL_STREAM_CODEC`（上游 1.21.1 与 refab 同款）。
- **联机功能**：RECIPE_FILTER 与 ATTACHMENT_TAGS 漏出网络同步包——联机客户端方块索引
  全部解析失败（工作台不可用）、配件允装判断静默失效。接回 `registerNetwork`。
- **Iris**：Iris 1.11.3 已自动分类 entity 管线时不再误报 WARN，保留 Iris 分类。
- **构建**：mods.toml 模板注释中的字面量 dollar-brace 炸毁 `generateModMetadata`。

### 文档

- 文档体系对齐姊妹项目规范：README 重写、`AGENTS.md`、一致性自检脚本、
  专用服务器测试预案（`docs/DEDICATED_SERVER_TEST.md`，L0-L4 + L2.5 枪包专项）。
- 联机枪包指引：双端安装职责、服务端 `/tacz reload`、客户端新增包按 F3+T 重载。

### 已知事项

- Fabric 姊妹项目的 getName 模式待其作者顺手核查（NeoForge 侧已实证，Fabric 未实测）。
- 面板服/代理网络/混合服未测试（L4 矩阵在案，非阻塞项）。

## 1.1.8+neoforge.26.1.2.Beta-1 — 2026-08-21

首个稳定基线。此前的 r0–r30 为开发迭代，历史见 git log，各阶段验收证据见 `docs/records/`。

### 包含

- 完整枪械玩法：物品/方块/配方注册、网络同步、弹道、枪包装载
  （默认枪包：枪械 54、弹药 24、配件 99、方块 4、配方 182）
- 渲染：depth-aperture 瞄具、第一人称 Feature Rendering、工作台 BER
- 可选 Iris 光影兼容（无 Iris 时不加载任何相关代码）
- 可选 mod 兼容：Cloth Config、Player Animation Library、Controllable、
  Shoulder Surfing Reloaded、JEI / REI、Carry On、FirstPerson Model
  （矩阵见 `docs/COMPATIBILITY.md`）

### 相对 r30 的变更

- **移除**：LRTactical 内置框架（r26 立项，三轮修复后仍有未定位的启动崩溃，撤回；
  决策与踩坑记录见 `docs/records/WP07_LRTACTICAL_PLAN.md`）。
  枪包依赖检查对 `lrtactical` 的软放行保留。

### 已知问题

- 依赖 `lrtactical` 的枪包：枪械可用，LR 道具（近战/投掷/引爆器/消耗品）不可用。
- 启动日志中原版 `RecipeManager` 对工作台配方有 `empty ingredients` 警告——无害，
  实际合成走 mod 内部管线。
