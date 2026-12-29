# 更新日志

版本号格式：`<mod-semver>+neoforge.<mc>.<标签>`。`+` 后是 SemVer build metadata，
不参与排序；不要把它改成 `-neoforge...` pre-release。

## 1.2.0+neoforge.26.4.1.R1-hotfix — 2026-12-27 热修；2026-12-29 BURST 第二轮同版本重发

> **2026-12-29 同版本修复重发（BURST 第二轮）**：保持版本号与 tag 不变，撤回并重新发布 2026-12-29 凌晨的首轮同版本 `R1-hotfix`，补入完整的 BURST 连发/点射排程修复：
> - **手动 BURST 改由渲染帧识别触发**（`ShootKey.pollBurstFrame`）：逐帧排空 `consumeClick()` 并配合鼠标/手柄上升沿双保险，跨 tick 的短促点射不再被 50ms tick 吞掉；蓄力（`chargeData`）BURST 与 AUTO/SEMI 保持原 tick 路径；打开 GUI 时只排空不触发，避免关界面幽灵枪。
> - **单组在途守卫**：`LocalPlayerShoot.shoot()` 对 BURST 检查 `hasPendingShoot()`，上一组尚有排程拍未打完时直接返回冷却，杜绝两组任务重叠进 `data.shots` 导致 `pollSingleShot()` 因 `active.size() != 1` 罢工与时间戳互相覆盖。
> - **每帧推进恢复 + 定时器间隔对齐**：`LocalPlayerDataHolder.pollPendingShot()` 去掉 `if (!isShootRecorded)` 门控，每渲染帧推进排程；BURST 定时器轮询间隔统一为 `min(period, 16ms)`，主线程忙导致 `wake` 被合并时也有每帧兜底。
> - **有界相位回吸 + 组间边界下限**：拍推进改为 `due = max(due + period, now + max(16ms, 0.75 * period))`，大卡顿既不跳拍也不贴脸叠音；开新组时若距上一组最后一发不足 `max(16ms, period)`，只后延首拍不提前发射，保证组间留白不小于组内一拍。
> - **验证范围**：本地构建/回归测试通过，真实 `ShootKey.java` 10 场景测试通过，维护者实机复测 BURST 连发/点射节奏未发现问题；本轮未新做游戏内完整回归、专服、GPU 或光影实机。详见 GitHub Release 与 [docs/README.md](docs/README.md)。


- **配置界面**：修复未安装 Cloth Config 时打开配置页触发 `Can only blur once per frame` 崩溃（Issue #93：移除 `ClothConfigScreen#extractRenderState` 中多余的 `this.extractBackground(gui)` 调用，并补充防回归注释）。
- **射击调度**：同步 PR #91 的低帧率连射修复（`RenderFrameEvent.Pre` 轮询单发待执行任务并加防重入保护，附独立测试 `ClientActionTasksTest`）。

- **安全**：同步官方 TACZ 1.2.0-hotfix2 的脚本沙箱修复。枪包脚本不能再通过 `require` 加载 Java 类；移除 `load`、`loadfile`、`dofile` 与 `package`。单个脚本出错不再影响其余脚本加载。
- **默认枪包**：补齐官方 1.2.0-hotfix2 中本线缺少的 FMP13 热成像瞄具、PSG 枪托（现为 HM50B 原厂枪托）与手枪中增高架；配件排序、标签与西班牙语文本同步官方。
- **配置界面**：适配 Cloth Config 26.4 变更后的控件方法签名；准星下拉框文字改用不透明颜色。
- **启动警告**：移除已无作用的 `@OnlyIn` 注解；`logoFile` 改为 `bannerFile` / `iconFile`。
- **构建**：JEI、REI、Architectury、Cloth Config 的可选编译依赖改为 Modrinth 上的 26.4 版本。
- API 证据与验证范围见 [`docs/records/HOTFIX2_SYNC_26_4_1_20261226.md`](docs/records/HOTFIX2_SYNC_26_4_1_20261226.md)。

## 1.2.0+neoforge.26.4.1.R1（已发布，2026-12-25 / 2026-12-26 重发；tag `26.4.1的mod文件_1.2.0_R1`）

> **2026-12-26 R1 重发**：维护者下架旧 R1 Release 与 tag 后，26.4.1 线并入主仓 TaCZ_Renovated 的 26.4.1 分支并以同一版本号重发（R1，无 hotfix）；源码/资源与 12-25 R1 相同，仅仓库归属与文案同步更新。

从 26.4 R1 升级到 Minecraft **26.4.1** 的小版本线首发（主仓 [TaCZ_Renovated](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4.1) 的 `26.4.1` 分支）：
- **依赖与元数据**：`minecraft_version=26.4.1`、`minecraft_version_range=[26.4.1]`、`neo_version=26.4.1.5-beta`、`neo_version_range=[26.4.1.5-beta,)`、`mod_version=1.2.0+neoforge.26.4.1.R1`。
- **枪包转换与默认包**：对照姊妹 Fabric `up/26.4` → `up/26.4.1`（`60eb0626`）全量 diff 核对：改 `UniversalPackConverter.TARGET = "26.4.1"` 与 `gunpack_conversion_rules.json` `target_minecraft = "26.4.1"`（`PackConversionRules` 强校验二者相等），默认枪包 `gunpack.meta.json` `minecraft` 改 `[26.4.1]`；`OVERLAY` 保持 `"compat_26_4"` 不变（与姊妹一致）。姊妹其余文件差异均逐项核实：本仓无 `fabric.mod.json`、`ScopeLensSmoke.java`、`DEFAULT_PACK_120.tsv`；`GunPackOverlayTest` 无 `"26.4"` 硬编码断言；`LivingEntityFlashShieldMixin` 仅注释差异且 `Optional<Float>` 契约两版一致；提示字符串中的 "26.4" 姊妹未改故保留。
- **CI 与发布工作流**：`build.yml` / `compile-check.yml` `push.branches` 增加 `'26.4.1'`（26.4 分支保留），artifact 名改 `TaCZ-Renovated-26.4.1-...`；`release.yml`（及 `docs/publish/release.yml`）标签过滤与正则改为 `26.4.1` 专属（`26.4.1的mod文件_1.2.0_R*` / `26.4.1_R*`）。
- **游戏代码与资源**：除上述 `UniversalPackConverter.TARGET`、`gunpack_conversion_rules.json`、`gunpack.meta.json` 外**零改动**——完整继承 26.4 R1 玩家实机验证过的渲染/瞄具/热成像/火光/模型受光/命令权限修复与 LRTactical 内置内容。
- **验证口径**：本地与 GitHub Actions 构建、JUnit、隔离契约与静态门禁验证；**26.4.1 NeoForge 客户端与专服尚未做玩家实机测试**（维护者本机 26.4.1 实例均为 Fabric）。发布说明见 [`docs/publish/RELEASE_NOTES.md`](docs/publish/RELEASE_NOTES.md)，升级核对与本线坑记录见 [`docs/records/PITFALLS_26_4_1_20261225.md`](docs/records/PITFALLS_26_4_1_20261225.md)。

---

## 1.2.0+neoforge.26.4.R1（已发布，2026-12-25；tag `26.4的mod文件_1.2.0_R1`）

正式发版信息（相对最初 2026-12-22 候选说明的状态更新；下列第 1–5 轮开发记录保留备查）：
- 源码仓库：主仓 [TaCZ_Renovated](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4) 的 `26.4` 分支；Release 由 `release.yml` 在推 tag 时自动构建并发布（非草稿）。
- 验证更新：正式 JUnit **144/144**、隔离套件（光照 35 项）与 jar 审计在基线提交 CI 全部通过；玩家实机（26.4 + NeoForge 26.4.0.34-beta + Complementary Shaders）已确认命令树崩溃修复、光影瞄具/热成像、枪口火光及草/树苗受光最终版对齐（“还好”）。
- 26.4 完整移植坑与发版门禁说明归档于 [`docs/records/PITFALLS_26_4_20261225.md`](docs/records/PITFALLS_26_4_20261225.md)；Release 正文见 [`docs/publish/RELEASE_NOTES.md`](docs/publish/RELEASE_NOTES.md)（其中“验证范围”如实列出仍未测的专服矩阵与可选模组）。

- 目标改为 Minecraft **26.4**，NeoForge **26.4.0.34-beta**（beta 通道）；`mod_version` 为
  `1.2.0+neoforge.26.4.R1`。26.4.1（NeoForge 26.4.1.5-beta）未纳入，另立候选。
- 客户端注册迁移到 NeoForge 26.4 方式：实体/方块实体渲染器、菜单界面、粒子工厂使用
  `DeferredClientRegister`；物品模型类型、选择属性、条件属性在 `RegisterEvent` 窗口内注册，
  早于客户端物品 JSON 解码。原 `RegisterRenderers`、`RegisterMenuScreensEvent`、
  `RegisterParticleProvidersEvent`、`RegisterItemModelsEvent` 及两个属性事件已移除，不再引用。
- Fabric 残留清理：`Environment`/`EnvType`、`FabricLoader` 全部替换为 NeoForge 等价物；
  `/tacz convert universal` 与 `/tacz config` 的参数类型改为 26.4 写法（枚举改为字面量子命令）。
- 渲染 API 跟进 26.4：`RenderPipeline` 包路径、`RenderPipelines` 包路径、`ENTITY_SNIPPET` →
  `OitMaterials.ENTITY`、单管线 `RenderSetup.nonOitBuilder`、`TextureHandle`、`Math.clamp`。
- 闪光盾格挡 mixin 改用 `Optional<Float>` 返回签名（sister 26.4 证据，待运行时验证）。
- 同步自姊妹 26.4：`ScopeTextureManagerMixin` 迁入 `com.tacz.guns.mixin.client`；
  `SkyRendererMixin` 移除；`tacz_default_gun` 资源与语言文件合并。
- `ClientRendererRegistration` 为姊妹线的 Fabric 包装，本仓库不带入。
- 依赖 pin：`jei_neoforge_version` 改为 `31.8.0.48`（sister 26.4 线）。其余 REI、Architectury、
  Cloth、PAL、Shoulder Surfing 暂保留 26.3 pin，**NeoForge 26.4 构件是否可解析未验证**。
- **本地验证（2026-12-25）**：JDK 25 + Gradle 9.2.1 `clean build` 通过，正式 JUnit
  **143/143**（0 跳过）；隔离套件全部通过（含新增的 26.4 `RenderPipeline`/`RenderPassLayouts`/
  `TextureHandle`/OIT 契约夹具）；生成 jar 元数据、mixin、默认枪包 4,176 文件、LR 资产与
  嵌入依赖审计通过。Windows 本地 `GunPackInvalidPathTest` 的大小写敏感目录用例与
  LR 资产账本路径已做跨平台修正。上述不等于游戏内、专服、GPU 或光影验收。
- Iris/瞄具保留本线 26.3 的 `IrisWorldPhase` 动态 phase 适配及 `hand || clipped` 共享键，
  删除合并残留的未使用 world 管线字段；未照搬姊妹 26.4 的 `PinnedPass`，两条线策略不同，
  真实 Iris 1.11/1.12 渲染需实机核验。
- **实机启动崩溃修复（2026-12-25 第二轮）**：26.4 打开世界时 `Commands` 构建命令树会调用
  `CommandBox.convertNodePermissionCheck`，拒绝 `RootCommand` 里的任意 lambda 谓词
  （`UnsupportedOperationException: Unsupported predicate ... use PermissionProviderCheck instead`）。
  改用 26.4 的 `Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_MODERATOR))`，
  新增 `RootCommandRequirementTest`（含 `SuggestionBox.fromFullTree` 崩溃回归），本地正式 JUnit
  增至 **144/144**。同时把 Iris 1.12.5+mc26.4 的 `IrisPipelines.getPipeline` 描述符从
  `renderpearl.api.pipeline.RenderPipeline` 更新为 blaze3d `RenderPipeline`，修正三处 26.4
  world hook 被签名闸门整体跳过的问题；真实 Iris jar 的签名匹配检查已返回 true。
- **实机反馈修复（2026-12-25 第三轮）**：补移 1.21.11 线 `5c75d775` 的剪枝植物表面受光：
  `SurfaceProjection` 对非实心、`RenderShape.MODEL` 的方块（草、树苗、花等，排除空气/方块实体/
  自发光）抓取真实 atlas 四边形，`SurfaceLights` 在原有地形贴花之外以同一辐射包络做全亮加色
  叠加；26.4 使用 `BlockStateModelSet`/`BlockStateModelPart`/`BakedQuad` 与手工顶点提交。隔离
  光照套件新增 1 项覆盖（35 项）。
- **实机反馈修复（2026-12-25 第四轮）**：剪枝植物重绘叠加之前漏了原版模型渲染的随机偏移，
  导致亮部与原植物错位；现在按 `BlockState.getOffset(pos)` 取同一位置派生的 `Vec3` 偏移
  （草、花等 `OffsetType.XZ/XYZ` 方块），用于抓取时的中心/裁剪和 `SurfaceLights` 平移，光影与
  非光影路径一致。`ScopeThermalExperimentalDepthCompensation` 默认值改为 `true`（配置界面
  同步，旧配置需改 `tacz-client.toml` 或删线），热成像鸡/史莱姆与光影下白片闪烁默认走深度补偿。
- **实机反馈修复（2026-12-25 第五轮）**：剪枝植物叠加层此前复用无剔除的 `SURFACE` 管线，
  cross 模型同一平面带有正反两个四边形，关闭背面剔除后会把镜像的背面纹理叠到正面，形成
  「前后调换」的双曝光；新增启用背面剔除的 `FlashMaterials.surfaceModel`（OIT 同步），
  普通地形贴花仍保持双面，植物模型与 26.4 原版 cutout 块体一致只画朝相机的一面。
  隔离光照套件 35 项（断言模型走 `surface_model` 管线），正式 JUnit 144 项、完整构建通过。
  同步修正 `scripts/test_thermal_compensation_ui.py`：其仍断言热像深度补偿默认关闭，导致
  `isolated-contracts` CI 在 1ec01a65 上失败；现改为断言默认开启，README/COMPATIBILITY 同步。
- **验证边界（发版时如实保留）**：客户端 GPU/光影、瞄具与植物受光已实机验证；专服 L0–L3 完整矩阵、多人多客户端联机、闪光盾箭矢格挡专项、选择/条件物品模型时序专项、
  Cloth `tacz-pre.toml` 保存及部分可选模组运行时仍**未做专项验证**。
  详见 [26.4 移植计划](docs/investigations/WP264_0_PORT_PLAN_20261222.md) §6。
- CI 工作流已适配 26.4：`build.yml`/`compile-check.yml` 触发分支加入 `26.4`，构建产物名改为
  `TaCZ-Renovated-26.4-<sha>`；`consistency.yml` 的 26.3+ 守卫对 26.4 生效；`release.yml`
  接受 `26.4_R...` 与 `26.4的mod文件_...` 标签。

## 1.2.0+neoforge.26.3.R1 — 2026-12-03（未发布 · 姊妹线 1.2.0 同步）

- 移除 9 个内置 LRTactical 测试物品的索引、工作台配方、创造栏后备项及中英名称；
  正式 LR 内容和第三方数据包的加载逻辑不变。已有旧测试物品不会自动转换：若没有其他
  数据包提供相同索引，它们无法按原测试定义解析，名称、外观和功能可能退化或失效。
  **升级前请备份世界，并在旧版本中将这些物品换成正式装备。** 若玩家自行加载同 ID
  的数据包，测试内容仍可能重新出现。已增加资源与合成 jar 防回归检查；游戏内待验。
- 选择性跟进姊妹 `1e7d2fa5`：17 个展示柜玻璃模型声明半透明材质；PAL 动画工厂
  只对客户端玩家创建控制器。均有静态或替身回归，实际光影、展示人偶和 PAL 未验。
- 移入 HUD3、四段弧、独立描边/外线和 CS2/CS:GO/无畏契约准星码的近似转换，保留
  HUD1/HUD2 读取及 NeoForge GUI 接口；修正主透明度为零时外线/描边被隐藏。旧版
  不认识 HUD3，无个人档案时的旧 TOML 描边透明度差异见[审计记录](docs/records/SISTER_263_UPDATE_1E7D2FA_20261203.md)。
- 近战配置的显式索引按段循环，越界不再返回 null；后续源码候选接入连击、缓冲、
  闪光盾、燃烧效果、声音、震屏、粒子及输入适配，仍须逐项测试，不能视为完整功能验收。
  LR 网络版本改为 `lr2`，不与 `lr1` 混用；服务端继续权威索敌与结算。
- 已导入原作资源并接入打包配置，保留 All Rights Reserved、署名及非正式意见的非商业和
  撤回条件；不代表取得所有美术作者正式授权，见 [NOTICE](LICENSES/LRTactical-Assets.NOTICE.md)。
- 安装资源及撤回资源的副本各有 637 项隔离 JUnit 通过、另有 5 项既有 XFAIL；撤回版另有
  1 项资源检查跳过。替身不代表真实集成；[细节及未解决边界](docs/records/SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md)。
  本地 Gradle 在下载分发包时 SSL EOF，尚无当前候选的正式构建、jar、游戏、GPU、PAL、
  专服或双客户端验收；旧提交 CI 不覆盖本次改动。

- 修正 mesh 资源重载后纹理预触碰缓存未清理的缺口，并恢复可选 Controllable
  `0.26.2+26.3` NeoForge 源码桥；后者需另装 Controllable 和 Framework。真实资源
  重载、手柄输入与绑定冲突待验证。
- 调整 LR 客户端重载依赖、索引同步后创造栏刷新和连接来源校验；同步表改按实体身份
  区分同网络 ID 的新旧对象，并清理离开或替换的 LR 玩家状态。REI 工作台展示使用
  配方 ID。事件时序、真实多人和 REI 界面仍待验。
- 为第三方 `saveToFile()` 同步键接入 NeoForge 实体 attachment，并尝试导入姊妹线的
  `ForgeData.DataHolder`；未知键可能丢失，这不是完整跨加载器存档迁移，操作前请备份。
  修正待同步标记覆盖、玩家 Clone 共用条目及待发送队列，并兼容实体基类同步键；按
  class/data ID 查找注册键，拒绝同一 class ID 指向不同实体类；入世界的初始自同步
  过滤 `TRACKING_ONLY`，与 tick 更新的模式约定一致；比较同步值时容忍 null。调用方
  必须使用已注册的 data-key 实例，不能只凭相等 ID 构造替身；null 的持久化和联网仍
  取决于具体 serializer。值对象仍可能浅共享，真实存档、重生及多人仍待验。
- 同步键握手不再让网络线程等待主线程；映射成功后再应答，未知或重复键及处理异常时断开。
  排队任务检查来源连接状态，映射完整校验后整体发布，并拒绝不可能的载荷条目数。
  实体数据、基准时间戳与弹药库存快照的客户端处理也检查来源连接，避免旧包作用于新会话；真实客户端/专服时序仍待验。
- 将原先没有调用点的枪包战利品注入接入 NeoForge global loot modifier；枪包目标表按 ID
  查找，子表通过原版堆叠分割输出。真实奖励箱、数据包重载及与其他 modifier 的顺序待验。
- 转换枪包时保守拒绝无法迁移的 Fabric 根条件；无法扫描的未知数据仍原样保留并告警，
  因此转换报告的 complete 不保证这些文件条件安全。当前主要为替身测试，详见
  [审计跟进](docs/records/SISTER_263_AUDIT_FOLLOWUP_20261203.md)。

- 增加**默认关闭**的姊妹线热像深度补偿实验开关，经典与 PIP 共用；可能改善光影下的
  缺面，但也可能让遮挡物后的热源透出。仅做合成测试，真实游戏/GPU 未验；关闭后仍保留
  原有 OpenGL 偏移路径。配置与已知风险见[记录](docs/records/THERMAL_EXPERIMENT_OPT_IN_20261203.md)。

后续跟进姊妹 `31ebae52`：适配 Iris 新旧 hand singleton，给 thermal 的裸 GL 加
后端/上下文门禁，并提前处理 scope target 重建和纹理登记。新增 Iris 1.12 WorldShader
掩码桥、按实际 pass 选择自有 HAND phase 的候选，以及已知材质的提前登记与失败退避；
注入前检查目标字节码形状。隔离测试 **270 项通过，另有 5 项已知合成 XFAIL**。
**这不是 NeoForge/Iris 实机或 GPU 验收**：开镜、开火、粒子和重载仍可能崩溃或裁切失效；
热成像问题未修复。范围和限制见[跟进记录](docs/records/SISTER_IRIS_112_FOLLOWUP_20261203.md)。

以 NeoForge 26.3 R1-hotfix3 源码为基础，同步 Refabricated 26.3 `820a1065` 的
1.2.0 游戏功能与默认枪包；保留 NeoForge 注册、事件、配置、渲染和网络入口。
这是未发布源码候选；[`1cdf554` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47155627278)
的历史完整构建和正式 JUnit 116/116、jar 内容核对通过，但不包含本轮后续修改。
本轮代码提交 `47e96ec` 的[构建（含隔离任务）](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48877542619)、编译和一致性 CI 通过；
**游戏、GPU、可选 Mod 与专服验收仍未完成**。

- 导入 1.2.0 默认枪包和 overlay 支持、枪包转换/版本谓词、工作台/展示柜、弹药库、
  可扩展弹药来源和快速卸弹、输入及粒子/模型/瞄具功能。当前默认包的 4,176 文件中
  4,172 与姊妹快照相同、四个换弹 Lua 经本线修改；默认包许可标注和脚本分发授权须人工核验。
- 枪包枚举遇到非法资源路径或 namespace 时告警并跳过，避免异常中断旧配方等数据包加载；
  不改名或覆盖原文件，跳过的资源仍不可用。目录/ZIP、overlay 和配方代理回归测试 8/8
  在 CI 通过，游戏内仍待验证，见[排查记录](docs/records/GUNPACK_INVALID_PATH_20261203.md)。
- 保留旧 NeoForge 枪包同步通道的 NBT 字符串 key；大包与 1.2 格式走协商后的分块通道。
  旧客户端互操作与通道缺失处理尚待实测。
- 保留本线第一人称 camera-basis 补偿为默认，提供姊妹线模式 0–3 对照；保留原有
  slope-space scope hull，同时接入新版镜片与 PIP。Iris/vanilla 多 pass 待 GPU 验证。
- 配方查看器加入 JEI 生命周期桥和 REI 定向刷新；CI 已解析固定坐标并编译，双查看器、
  资源重载与服务器数据同步仍待实测。
- quick-unload 对 Transfer handler 的弹药箱副本使用事务回写，非玩家查询实体物品
  capability（NeoForge 装备 fallback 的插入规则与姊妹线不同）。扩容弹匣更换仍不退
  枪膛、不经自定义弹源；未返还弹药暂留枪内，可能超过新弹匣容量，零装填不会截断。
  配件改装先在副本验证，返回物品事务性入包；满背包时检查 toss/实体加入结果并在拒绝时
  回滚枪状态。异常大堆无法完整放入背包时拒绝操作；第三方 IGun、事件与相关流程尚待实测。
  本轮对 M870、Taurus 和 xmag 的换弹脚本及 Java 收尾增加容量、已占枪膛、实际扣弹、
  调用重绑与 timing 防护；已扣弹溢出优先留在原枪。普通换弹无限备弹不扣弹，而生存重生
  保留姊妹线仍扣备弹的行为。客户端循环动画的备弹查询也检查 infinite。上述均只做替身/
  Lua 合成回归；五项自定义弹源重入或绕过入口的反例仍未解决，见[测试说明](tests/isolated/README.md)。
- 补全新增 `IGunOperator.unloadAmmo()` 的 `NoOp` 实现；YSM 状态门面与显式渲染握手
  已接入，但已核对的 ModernYSM 源码使用自身反射，并未证明调用本握手。GUI atlas 别名
  和 SimpleBedrockModel 来源许可随资源同步；MAE 1.1.4 改为真实依赖声明。CI 已核对
  jar 内的 MAE 元数据和类，实际启动、运行时 ABI 与跨模组兼容仍待验证。
- Iris 阶段开关默认保留本线原有按物品透明性选择阶段的策略，而非强制实心遍；关闭可
  A/B 对照。世界闪光及展示柜有提取快照候选，但 PIP 先消费节点和粒子/烟雾晚期读取等
  时序仍未解决；GPU、Iris 与 PIP 均未实测。热成像史莱姆暗面问题也未修复。
- 沙箱 `./gradlew test` 因 Gradle 9.2.1 分发下载 SSL EOF 失败。移除 26.3 禁用的
  `additionalRuntimeClasspath` 后，GitHub 编译进入 `compileJava` 并报告 41 个错误；
  已按日志修正 NeoForge 能力/GUI、配置、注册 holder 及配件脚本等接线，后续
  `compileJava` 通过；后续 `3f98706` 完整 build 的 `:test` 在 NeoForge 启动时因
  `target_hit` 注册表已冻结而失败。现将两个进度触发器移至 NeoForge 注册事件，保留
  现有共享实例并增加真实注册表 JUnit 测试；`596596b` CI 中两项注册表测试及接入
  官方临时测试服务器的 15 项 ItemStack 测试通过，正式 JUnit 107 项中仍有 4 项 Molang
  构造器查找失败。其症状与 NeoForge 类加载保护器拦截受保护包中的动态类一致；将
  生成类移至没有静态类的保留包后，`6174b1f` CI 的正式 JUnit 与完整 build 通过。
  旧运行的日志管道曾错误掩盖 Gradle 退出码并上传 jar，**不要使用该旧 artifact**；
  管道已修正并增加失败码测试，失败时不再上传。`df0f1df` CI 核对了 jar 版本、mixin、
  默认包、许可证及嵌入依赖；内容核对不代表许可证合规审核或实际启动通过。
  前一轮可复现隔离测试中真实 JUnit 通过 190 项，另有 5 个合成重入问题以预期失败单独报告；
  默认退出 0 不表示这五项已修复。隔离结果不代表完整 Gradle/NeoForge 测试或实机验证。见[测试说明](tests/isolated/README.md)和
  [本轮同步记录](docs/records/SISTER_SYNC_120_263_20261203.md)。

## 1.1.8+neoforge.26.3.R1-hotfix3 — 2026-10-27（未发布 · 26.3 工作台与标靶修复）

> **状态红线**：这是活动 26.3 NeoForge 线的未发布源码候选，不是已发布版本。
> 本轮尚未本地运行 Gradle（环境无 Java / Gradle 缓存）；静态检查结果见下方，
> 工作台、Carry On、雕像掉落与皮肤效果仍需 CI 和实机验收。
> 版本号对齐当前 Refabricated 26.3 姊妹线的 `R1-hotfix3` 标记；未照搬 1.21.11
> NeoForge 的 `R3-hotfix4`，也不表示两线已发布。

### 修复与移植

- **多方块枪匠台掉落**：移除拆方块后提前静默清理伴随半边的自定义逻辑，依赖邻接更新移除 companion，让唯一根半边 loot entry 正常处理掉落及 `BlockId`。创造模式挖 B 型 `HEAD` 时，无掉落移除唯一会掉物品的 `FOOT` 根半边。
- **枪匠台异常配方**：缺少/为空的材料列表、空材料项或空结果均拒绝整条配方，不删项、不降低成本；显式 `materials: []` 保持有效。服务端只同步已验证条目，客户端网络接收端及工作台、TimelessAPI、JEI/REI 消费路径也重复校验；构造 recipe 时快照并拒绝 null 成员。
- **Carry On 拾取顺序**：将非根半边重定向移至 Carry On 距离和通用条件检查之后，保持实际点击位置参与距离校验；仅在根/伴随半边状态完全匹配时重定向，并拒绝孤立半边被 `pickupAllBlocks` 当作独立方块拾取。完整放置空间预检保留。
- **雕像持枪移除**：在 `StatueBlockEntity#preRemoveSideEffects` 使用传入的旧 `BlockState` 计算掉落方向，服务器侧掉落一次并清空持有栈；在 NeoForge `loadAdditional` / `saveAdditional` 保留父类调用。
- **标靶主人迁移**：用 `ResolvableProfile` 读取/写入当前档案，兼容旧 `owner_uuid`、`owner_name` 与 `Owner` 复合标签；名字/UUID 在线程池异步解析，generation、世界、方块实体和 owner identity 守卫过期回调。标靶放置使用名字档案，不再构造空 UUID 的 `GameProfile`。
- **标靶皮肤**：方块标靶及标靶矿车在渲染状态提取阶段使用 26.3 `PlayerSkinRenderCache`；submit 阶段不再同步阻塞查询 SkinManager。保留 Carry On 的根半边重定向、完整放置空间预检适配，仍需和 Carry On 26.3 实机验证。
- **回归门禁**：新增 loot schema / 多方块创造模式、方块实体持久化/档案皮肤、工作台配方与 Carry On 顺序静态检查，累计 15 个变异回归用例（另有基线自检）接入 CI。

### 验证状态

- 上游证据、移植取舍与验证边界记录：[`SISTER_SYNC_263_20261027.md`](docs/records/SISTER_SYNC_263_20261027.md) 与 [`SISTER_SYNC_12111_FOLLOWUP_20261027.md`](docs/records/SISTER_SYNC_12111_FOLLOWUP_20261027.md)。
- 三个 Python 静态门禁、`scripts/test_block_guards.py` 的 16 项测试（基线自检 + 15 个变异用例）、脚本 `py_compile`、版本严格一致性、`git diff --check` 与 Markdown 相对链接检查：**PASS**（静态检查，不代表 Java 编译或运行时验收）。
- 本轮未运行 Gradle / CI；环境无 Java 和 Gradle 缓存。游戏内工作台掉落/异常配方、旧档迁移、雕像掉落、标靶皮肤及 Carry On reach/权限/孤立半边流程：**未验证**。

## 1.1.8+neoforge.26.3.R1 — 2026-09-21（未发布 · 编译级移植）

> **状态红线**：本轮为 **26.2（R3-hotfix2 源码基线）→ 26.3 全量端口**，对照姊妹仓
> 26.3 分支的《26.3 移植指南》逐项等价移植。**当前仅到「CI 编译绿」这一级**，
> 以下所有条目在实机上的效果均**未实测**（维护者验收前的统一口径，AGENTS.md §2）。
> NeoForge 26.3 当前仅有 **beta 通道**，本线钉选 `26.3.0.51-beta`（维护者已批准；
> 2026-10-05 自 `26.3.0.7-beta` 重钉 —— 上游 FML 破坏性变更，见下方运行时兼容修复；
> 稳定版发布后再重钉，不另起版本号）。

### Mojang 侧（加载器无关）

- **包迁移**：`com.mojang.blaze3d.*` 渲染类型迁移到 `com.mojang.renderpearl.api.*`
  （GpuBufferSlice / GpuTextureView / RenderPass / CommandEncoder / pipeline.* 等）。
- **Render pass 归属倒置**：`FeatureRenderDispatcher#renderAllFeatures` 拆成
  `prepareFrame(storage)` + 静态 `renderAllFeatures(RenderPass, PreparedFrame)`；
  `RenderSystem.output{Color,Depth}TextureOverride` 删除，输出目标改由自开
  RenderPass 显式携带。瞄具掩码 / PIP 合成 / 遮光环最终覆盖 / 高模 GPU 绘制
  全部改道（`FeatureRenderDispatcherMixin` 注入点移至 `prepareFrame` RETURN；
  `PreparedFrameSolidMixin` 删除，世界高模改挂
  `LevelRenderer#executeSolid(...)` RETURN 复用其 RenderPass）。
- **第一人称拆分**：`ItemInHandRenderer` 拆为 `FirstPersonHandsAndItems`（状态）
  + `FirstPersonHandsAndItemsRenderer`（渲染），mixin 同步改名；
  `KeepingItemRenderer` 新增 `getCurrentRenderItem()` 空安全取值。
- **着色器方言**：shaderc + SPIR-V —— `#moj_import` → `#include`、varying 显式
  `layout(location = N)`、`#extension GL_ARB_separate_shader_objects`；
  掩码 UV 分母改 `textureSize(ScopeMaskSampler, 0)`（与 Iris 注入片段同款）。
- **管线编译按需 + 异步**：新增 `ScopePipelinePrewarm`（客户端 tick 触及
  自定义管线的 vanilla 编译缓存，配 Iris `ImmediateState.bypass` 反射旁路）。
  动机是姊妹仓 2026-09-20 的首次开镜崩溃日志；固定 Iris 1.12 源码已有 null 检查，
  不能以旧日志证明该版本同样空指针，也不能把 vanilla 缓存命中视为 Iris/GPU 预热成功。
- **掩码颜色被雾污染**（姊妹仓 26.3 实机发现，vanilla 也受影响）：掩码 pass 显式
  绑 `FogMode.NONE` 空雾 UBO（`bindEmptyFog`，经新 `GameRendererProjectionAccessor`
  取 `fogRenderer`）。本仓未实测。
- **战利品表 schema 重写**：`condition`/`function` → `type`、`conditions[]` → 单
  `condition`（多条 `all_of`+`terms`）、`block_state_property` → `match_block`、
  补 `random_sequence`；六份方块战利品表重写，`LootTableInjection` 新增
  `LegacyLootCompat.migrateSchema` 运行期迁移让第三方旧枪包不炸。
- **方块掉落双份**：`AbstractGunSmithTableBlock#playerWillDestroy` 对非根半边的
  手工 `popResource` 移除（与根半边战利品表叠加会爆两个工作台；姊妹仓
  2026-09-20 实测，本仓未实测），掉落全部交给战利品表。
- **配方 codec 延迟解析**：`GunSmithTableSerializer` 材料字段改
  `ExtraCodecs.JSON` 原样读入 + `GunSmithTableIngredient` 延迟解析
  （`getRawItem()`），防旧语法枪包材料在 26.3 动态注册表加载时炸整个存档
  （姊妹仓实机日志；本仓未实测）。
- 其余 §2 小改名全套（swing 返回值、受伤冷却拆分 `DamageCooldownUtil`、
  `KeyEvent#keycode`、输入常量、`openUri`、`PushReaction.POPPED`、
  `BufMapCodec` 手写 map 读写等）。

### Iris 26.3 侧

- **mode 判别改道**：26.3 删了 `GlRenderPipeline#info()` 且后端 pass 不再有按名
  采样器表 —— 新增 `IrisFrontendRenderPassMixin`（前后端 pass 配对登记）+
  标记采样器 `ScopeMaskMode2Sampler`（挂准星 / 镜内文字一族管线），
  `IrisScopeMaskState#resolveMode` 按 draw 的前端管线声明 / 采样器集合判别。
- `IrisGlCommandEncoderMixin`：hook 点 `trySetup` → `setupDraw(GlRenderPass)`
  （返回值没了，无条件应用）；`IrisExtendedShaderMixin#iris$setupState` 改空形参
  注入（Iris 26.3 签名变更，旧签名 APPLY 阶段直接抛 InvalidInjectionException）。
- **高模法线**：GPU poly 逐骨骼绘制期间强制管线重绑
  （`isForcingPipelineRebind` → mixin 清 `lastPipeline`），防同管线连续绘制时
  Iris 只给第一根骨骼算 `iris_NormalMat`（姊妹仓实机「开枪瞬间才正确」一案；
  本仓未实测）。

### 枪包 lang 文件保底（同步自姊妹仓 26.3 线 `f52dab8e`，2026-09-29）

- **症状**（姊妹仓玩家实机反馈）：装 Enlisted Gun Pack v1.2.1.3 后整局游戏变英文、
  所有文本显示为 `item.xxx` 原始键。根因：该包 `assets/ww/lang/en_us.json` 少一个
  逗号；**26.3 的 `ClientLanguage#loadFrom` 删掉了逐命名空间的 catch**，Gson 的
  `JsonSyntaxException` 一路抛到 `LanguageManager`，后者只记一条
  `WARN Unable to load languages` 就跳过 `Language.inject` —— 本仓把所有枪包合并成
  一个 `tacz_resources` 资源包，任何一个第三方枪包的坏 lang 文件都能让全局翻译
  失效（26.2 只会 "Skipped language file" 跳过该文件）。
- **处理（绕过，非根治；枪包文件本身不改）**：新增
  `cn.sh1rocu.tacz.util.GunPackLangCompat` —— lang 文件合法则原字节放行；不合法则
  容错扫描救回 `"key": "value"` 条目、重序列化为严格 JSON，并以 `[GunPackLang]`
  WARN 指明枪包（title 改为 zip/目录名便于定位）、文件、原始错误、保留/丢弃条目数。
  `DelegatingPackResources#getResource / listResources` 对 `lang/*.json` 套用该保底。
- **验证状态**：姊妹仓 CI 编译绿 + 单文件 ECJ/Gson 桩测（Enlisted 的 6 条全部
  救回）；本仓 **实机 PASS**（维护者 2026-09-30 验收，dc9e4b0，Enlisted zip 按文档
  步骤实测通过）。

### 弹孔朝向修复（2026-09-30，待实机验证）

- **症状**（维护者实机反馈，姊妹仓 26.3 线同样存在）：打出的弹孔只朝固定方向
  （正北），与命中的方块面无关。
- **根因**：1.21.1 原实现自行排布四角，四边形躺在 **XZ 平面**（局部 +Y 为法线），
  `Direction#getRotation()` 的约定正是"把局部 +Y 转到命中面法线"（1.21.11 与
  26.3 该方法逐字相同）。26.2 移植改用 `SingleQuadParticle#extractRotatedQuad`
  后，vanilla 顶点管线固定从 **XY 平面**四角 (±1,±1,0) 出发（局部 +Z 为法线），
  同一四元数喂进去法线全错：墙面命中→水平朝下、地面命中→竖直朝南、天花板命中→
  竖直朝北。26.2 与 26.3 的该管线逐字相同，非 26.3 回归。
- **修复**（`BulletHoleParticle#extract`）：四元数改为
  `getRotation(d)·Rx(-90°)·Rz(180°)` —— 先做 +Z→+Y 基变换再套 `getRotation()`，
  末尾 Rz(180°) 对齐 1.21.1 原版 UV 走向（已按 JOML 哈密顿乘法对六面逐一数值
  验证，四角世界坐标与 UV 分配均与原版吻合）；原版"四角局部 Y 抬高 0.01 防
  z-fighting"等价转化为沿命中面法线的位置偏移。位置改由本方法显式计算后走
  6 参重载（与带 Camera 重载的算法一致，仅多法向偏移）。
- **验证状态**：本仓 CI 编译绿；**实机未验**（修复写法已数值验证，待维护者
  进游戏确认六面朝向）。

### NeoForge 26.3.0.51-beta 运行时兼容修复（2026-10-05，维护者实机日志 RawOutput.log）

> 维护者启动器把 NeoForge 自动升到 `26.3.0.51-beta`（FML 12.0.8）：本仓按
> `26.3.0.7-beta` 编译的 jar 在其上**进游戏即崩**。逐项修复并把编译钉选重钉到
> `.51`（维护者实机运行版本）。

- **致命：`ModConfig.Type.COMMON/SERVER` 被上游移除** —— FML（FancyModLoader，
  2026-10-04 main）把配置枚举改为 `LOCAL / CLIENT / SYNCED / STARTUP`，
  旧 jar 在 `GunMod` 构造期直接 `NoSuchFieldError: ModConfig$Type ... COMMON` →
  tacz 加载失败 → 游戏崩溃。修复：`COMMON→LOCAL`、`SERVER→SYNCED`（语义一一
  对应），并**显式保留旧文件名** `tacz-common.toml` / `tacz-server.toml`
  （新枚举默认名会变成 `tacz-local.toml` / `tacz-synced.toml`，老用户的现有
  配置会被无视；`LoadingConfigEvent` 的文件名匹配也依赖它）。
- **mixin 准备期 NPE**：`VoxyCompatMixinPlugin` 裸调 `ModList.get()`，而 FML
  12.0.8 下 mixin 准备期 `ModList` 尚未初始化 → `InvalidMixinException`
  ×3 刷日志（本仓 Iris/Punchy 插件注释早有记录，Voxy 这个漏网）。修复：改用
  `FMLLoader.getCurrent().getLoadingModList().getModFileById("voxy")` 同款探测。
- **新增 neoforge 依赖门槛**（`neoforge.mods.toml` 此前只有 minecraft/iris/punchy
  依赖项）：`[26.3.0.51-beta,)` —— 新 jar 需要 FML 12.0.8+ 的配置枚举，旧 beta
  （.0–.7）加载会得到镜像的 `NoSuchFieldError`，加门槛让它被干净拒绝而不是硬崩。
- **钉选重钉**：`neo_version` `26.3.0.7-beta → 26.3.0.51-beta`（维护者的实机
  运行版本；beta 通道政策不变，稳定版发布后再重钉）。
- **验证状态**：CI 编译绿（针对 .51 编译 = 兼容面由编译器背书）；**实机待验**
  （进游戏、`tacz-common.toml`/`tacz-server.toml` 老文件被继续读取、
  voxy 不在场时无 mixin ERROR）。

### 姊妹仓 26.3 线增量同步（2026-09-30，待实机验证）

> 源：`c7160480`（recipe_sync 断连修复）、`abfaeffd`（REI 恢复）、`146aa42e`（SSR
> 恢复 + 依赖更新）。跳过项：`2478a0cb`（其仓 hotfix 版本记账，不适用本仓未发布 R1）、
> `48cc7778`（其仓文档措辞，本仓 lang 条目已为实机 PASS）、`7401e72c`/`716744d6`/
> `047fe172`（误提交文件清理/新增，本仓从未提交过这些文件）。

- **多枪包进档配方同步断连修复（c7160480，本线为 NeoForge 原生
  `RecipeContentPayload` 路径）**：此前 `OnDatapackSyncEvent#sendRecipes` 触发
  `GunSmithTableSerializer.STREAM_CODEC.encode` 时，任一材料延迟解析失败
  （`getIngredient() == null`）或空标签（`items()` 为空）都会在编码期抛异常、
  NeoForge 包装为 `EncoderException` 直接踢出进档玩家。修复：encode 只编码
  已解析且非空的材料（`!isEmpty() && items().findAny().isPresent()`），并对
  `id`/`result`/`group` 做非空兜底；`recipe.init()` 包裹 try/catch 防单条坏
  结果数据断连。姊妹仓同时修复的 `StrictNBTIngredient`（Fabric 自定义材料）
  与 `sanitizeSyncedRecipes`（Fabric API `RecipeMapMixin.bySyncedSerializer`
  反射清理）在本线无对应物 —— 本线 `PartialNbtIngredient` 本就是 NeoForge 原生
  `items`+`nbt` codec 形态，原生配方同步路径也不同，不适用。
- **`RecipeCompat#normalizeLegacyIngredient` 数组内嵌 `#tag` 展开（c7160480）**：
  26.3 物品列表 codec 不允许数组里写 `"#tag"`（数组分支走 `Holder.CODEC.listOf()`
  直接抛异常），旧枪包 `["#forge:ingots/steel", "minecraft:iron_ingot"]` 这类写法
  此前整条材料解析失败；现展开为已绑定物品 ID 并过滤未安装联动模组的物品 ID。
  注意本方法亦在 `recipes→recipe` 改写期（标签绑定前）被调用：彼时标签条目剔除、
  保留已知物品，仍严格优于旧行为（整条报错）。
- **REI 兼容恢复（abfaeffd/146aa42e）**：REI 26.3 线已发布 NeoForge 构件
  （上游 26.3 分支 `platforms=fabric,neoforge`），钉 `RoughlyEnoughItems-neoforge:
  26.3.823` + `architectury-neoforge:22.0.3`（与姊妹线同版本），撤销
  `compat/rei/**` 的 sourceSets 排除。同步姊妹的 `REIPlugin` 补注册
  `GUN_SMITH_TABLE` 的 table subtype 与 `REIClientPlugin` 的
  `Component.translatable → item.getName(icon)`（26.3 API 变化）；本线自有的
  延迟解析/空材料兜底展示逻辑保留（优于姊妹的过滤式实现）。运行时仍为可选
  依赖（玩家装了才生效）。
- **Shoulder Surfing Reloaded 兼容恢复（146aa42e）**：上游 tag `26.3-5.2.0`
  发布 NeoForge 构建（`neoForgeCompatibleMinecraftVersions=26.3`），经 Modrinth
  maven 钉 `26.3-5.2.0+neoforge`，撤销 IMPL 排除、还原
  `shouldersurfing_plugin.json`，门面从"恒 false 禁用态"恢复为按
  `ModList` 探测的真实实现（准星干预、双手枪 adaptive aim 插件同 26.2 行）。
- **依赖**：Cloth Config `26.3.158 → 26.3.159`（REI 26.3 分支与姊妹线同引用）。
  JEI 维持 `31.0.0.5`（姊妹实机验证版）：更新的稳定 tag `v31.7.0` 与 beta
  `31.8.0.48` 已存在，但其精确 maven 构件坐标无法在本沙箱解析，待下次钉版
  复查再动。Zoomify `2.16.3+26.3` / ModMenu `21.0.0` 为 Fabric 生态依赖，
  与本 NeoForge 线无关，不同步。
- **验证状态**：以上全部为 CI 编译绿 + 静态核对（上游构件经 GitHub 源仓核实；
  maven 直连在本沙箱不可达，依赖解析由 CI 编译工作流兜底验证）；**实机未验**
  （重点：多枪包进档不断连、REI 类别/配方/查询显示、SSR 准星与持枪 adaptive aim）。

### 配方同步与 JEI

- `OnDatapackSyncEvent#sendRecipes(RecipeType)` 请求本 Mod 配方类型的
  RecipeContentPayload（26.3 服务端不再全量同步配方）。
- 新增 `RecipeViewerReloadBridge`：枪包缓存同步后合并重启 JEI
  （首选 `mezz.jei.common.Internal#restartJei()`，不用 Fabric 生命周期事件 ——
  那会丢服务端同步的配方表），兜底一次资源重载；REI 分支全反射保留。

### 兼容层（**禁用**，非修复）

- REI（+Architectury）、Controllable、Shoulder Surfing Reloaded：**上游无 26.3
  构件，集成整体禁用**（门面保留，IMPL 源码按 sourceSets 排除，
  `shouldersurfing_plugin.json` 摘至 `docs/patch/` 存档）；上游发布后回补。
- Zoomify：NeoForge 侧本就无构建（26.2 起即如此），门面维持 no-op。
- JEI 钉选 `31.0.0.5`（姊妹仓 26.3 线实机验证过的构建，含 `restartJei` 反射路径）。

### 构建与工具链

- NeoForge `26.3.0.51-beta`（beta 钉选，见 `gradle.properties` 注释；2026-10-05 重钉）；MC 版本区间
  收紧为 `[26.3]`；JEI / Cloth Config / PAL 钉 26.3 构建。
- 基线：`26.2` 分支 R3-hotfix2 源码（未发布的 26.2 热修含在本次移植内 ——
  第一人称手臂 `zRot` 清零等，见下一条目）。

## 1.1.8+neoforge.26.2.R3-hotfix2 — 2026-09-13（未发布）

### 修复：第一人称手部错位（全枪械）——中和 vanilla 1.21.9+ 手臂 `zRot=±0.1`

同步自 Fabric 1.21.11 线 `61ab4a0`（货源分支
`q14433686-arch/TaCZ_Refabricated_Unofficial@arena/01a09a6c`，尖端 `469f646`），
与 Fabric 26.1.2 线 `44bb362a` 同形。

- **症状**：第一人称下所有手枪整体偏左、手没握住枪；双管换弹时手部绑定/动画错位、
  弹药悬浮在手上方。错位量恒定、非常规律。1.21.1 上游无此问题，
  26.2 / 26.1.2 / 1.21.11 三线全复现。
- **根因**：vanilla 在 1.21.1 → 1.21.9 的渲染重构里给 `AvatarRenderer#renderHand`
  新增了 `model.leftArm.zRot = -0.1F` / `model.rightArm.zRot = 0.1F`（约 ±5.7°；
  货源 commit 已对 1.21.11 反编译源码逐行确认，1.21.9 / 1.21.10 / 26.1.2 同样存在，
  1.21.1 的 `PlayerRenderer#renderArm` 没有这两行）。而 TACZ 全部枪模的
  `righthand_pos` / `lefthand_pos` 都是按 1.21.1 的 `zRot=0` 姿态 authored 的，
  手臂绕肩 pivot 凭空多转 ±5.7° ⇒ 手相对枪恒定偏转。
- **修法**：`RenderHelper#renderFirstPersonArm`（collector 重载）在每次 vanilla
  手部调用之后、flush 之前把**两条**手臂的 `zRot` 清零
  （新增 `resetFirstPersonArmLean`）。依据是 26.2 的提交语义：`submitModelPart`
  只拷贝矩阵、`ModelPart` 是活引用，旋转要到 `renderAllFeatures` 才被读取；
  两条必须一起清，因为 vanilla 每次调用同时污染左右两条。只动 `zRot`，
  不碰 vanilla 整备好的 `visible`/pose（后者一旦还原会重现「手臂残缺」，
  见 `RenderHelper` 与 `ItemInHandRendererMixin` 的既有注释）。
- **不影响 vanilla 物品**：本方法只在 TACZ 接管 viewmodel 时被调用，
  TACZ 接管的 flush 里不存在 vanilla 手臂提交。
- **证据级别**：同形移植，货源那条已过 1.21.11 线 CI 编译门；**本线编译门待 CI 回写、
  实机未验**（沙箱无 JDK）。验收清单与逐项对照见
  `docs/records/REFAB_SYNC_HAND_ZROT_20260913.md`。

### 登记未做：Hold My Items 5.x 兼容旁路

货源 `3164deb` + `0768131` + `7daac62`（维护者 2026-09-12 已在 1.21.11 实机通过）。
沿用货源 `docs/HOLD_MY_ITEMS_COMPAT.md` §6.1 的判断，26.2 线**不预先移植**：
探针健康时该代码零收益，代价却是多一个打进库类（`org.luaj.vm2.lib.jse.JavaMethod`）
的 mixin 与整轮重跑验证矩阵。触发条件与前提核对写在
`docs/records/REFAB_SYNC_HAND_ZROT_20260913.md` §3。

### 版本号

`1.1.8+neoforge.26.2.R3-hotfix` → `1.1.8+neoforge.26.2.R3-hotfix2`。命名沿用 R2 那一轮
的格式（`R<n>` → `R<n>-hotfix` → `R<n>-hotfix2`，小写、序号直接接在 `hotfix` 后面，
中间不放 `.` / `-` / `_`）；该规矩本轮补进 `gradle.properties` 注释与 README。
同步位置：`gradle.properties`、README（版本句 / 支持表 / SemVer 段 / 文档表）、
本文件当前条目、`docs/PORTING_STATUS.md`、`AGENTS.md`。

## 1.1.8+neoforge.26.2.R3-hotfix — 2026-09-09

### 同步 Fabric 26.2(main) `1b4af9f`：Iris scope-mask Fix-A（2026-09-09）

- 将 Iris 26.2 scope-mask 注入从旧的「link 参数 / 全程序」路径改为在
  `ShaderCreator#link` 内直接截取 fragment `createShader(name, ShaderType, source)`：默认
  `HAND_ONLY` 只处理 `hand_cutout` / `gbuffers_hand` 等名称含 `hand` 的 HAND 程序，世界程序
  保持不注入；`ALL` 与 `OFF` 留作明确的诊断/因果对照。旧的跨方法 ThreadLocal 中间桥已被
  排除，不能复活。
- 为每个被注入 program 扫描 active sampler 后选取空闲 texture unit；无 unit 时 fail-closed
  为 mode 0；绑定恢复 active unit 并清 sampler object。加入 pipeline-rebuild cache reset、
  HAND/world fragment 计数、零 HAND 告警和 `ScopeMaskDebug` sampler/`glValidateProgram`
  诊断，避免版本 skew 静默失效。
- 新增 NeoForge `IrisScopeMaskInjection=HAND_ONLY|ALL|OFF` 配置、Cloth Config Render
  selector 与中英文说明。改档必须重载 shader pack。
- Fabric `dee2578d..1b4af9f` 的 57 commits / 58 paths（含先前已等价的 mesh、put-away、
  visible-bug 集以及所有 docs/CI/artifact 的不适用理由）逐项记录于
  `docs/records/REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md`。本地沙箱尚无 JDK，但该代码 commit
  的 GitHub Actions `compileJava` 与完整 build 已通过；**不把 Fabric 的 CI 或实机结果写成
  NeoForge 运行期 PASS**。Iris 三档和 recipe-viewer 单人/远程专服非回退矩阵均列在该记录中。

### 修复：JEI / REI 枪匠台弹药配方与 Ammo Query 全部消失（2026-09-08）

- **症状**：进世界 / 进远程专服后，JEI、REI 查不到任何枪匠台弹药配方，内置 TaCZ
  Ammo Query 一并消失；服务端枪包同步日志 `recipes=758` 正常，默认包 24 条
  `data/tacz/recipe/ammo/*.json`（`tacz:gun_smith_table_crafting`）本身有效。单人
  与远程专服客户端同受影响，单机成功不能替代专服验收。
- **根因**（两条独立且相互叠加的故障链）：①REI 侧
  `GunSmithTableIngredient#getIngredient()` 对尚未按 level `RegistryAccess` 解析的
  raw tag 材料允许返回 `null`，旧 `GunSmithTableDisplay` 构造器把它直接交给
  `EntryIngredients.ofIngredients(...)` 抛异常，一次失败即中断
  `REIClientPlugin#registerDisplays`，后续 attachment 与 Ammo Query display 全部未
  登记；②自定义 `ServerMessageSyncGunPack` 只安装 cache/client indexes，并不会触发
  JEI 重建——JEI 30.24 的 NeoForge `StartEventObserver` 以 `RecipesReceivedEvent` 为
  启动屏障（已启动且有同步配方时用同一事件 restart），cache payload 到达 ≠ JEI 已
  刷新。叠加 26.2 port 差异：`CommonAssetsManager#onTagsUpdated` 的 `recipe.init()`
  早到 item Holder components 绑定之前（`Components not bound yet`），且
  `GunSmithTableResult#init()` 在 `finally` 置 `initialized=true`，首次失败把配方永久
  钉成 EMPTY；旧 REI bridge 还反射调用 REI 内部 `reloadPlugins`，与 REI 自己由
  recipe-update 启动的异步重载嵌套竞争（日志「found 1 existing reload task」），不能
  作为完成判据。
- **修法**：枪包同步内在排好权威 cache 之后，经 `OnDatapackSyncEvent#sendRecipes`
  请求原生枪匠台配方内容，使 JEI 走受支持的 `RecipesReceivedEvent` 启动/重启
  生命周期、REI 走正常原版 recipe-update 生命周期；原生配方序列化前先完成 lazy
  枪匠台产出初始化，lazy 材料/tag 配料先按客户端 `RegistryAccess` 解析再注册进
  JEI/REI；REI 对未解析/null 输入按空槽容忍，并隔离单个坏 recipe/display 使其不能
  阻断后续 Ammo Query 注册；删除反射 REI reload bridge；移除上述过早 `init()`。
  修复保留 cache 为权威数据，仅在安全网络边界补 native content 与正式 viewer
  lifecycle，不假定 loader 有缺陷。
- 证据、NeoForge 26.2 API/时序核对表、26.1.2 与 Fabric 反证对照以及 JEI-only /
  REI-only / 双装验收矩阵见 `docs/records/RECIPE_VIEWER_SYNC_262_20260908.md`。
  `compileJava` 与完整 build CI 通过；**游戏内验收未执行，不宣称运行期 PASS**。

### 修复：移交单可见 bug 四项——配方书 WARN 刷屏 / Glock 幻影音效 / Iris 日志噪音 / 镜外 WARN 误报（2026-09-08）

- **来源**：玩家日志 `mclo.gs/39JqB2p` 可见 bug 移交单（PR #51）。本线适用
  A / C / D / E 四项；B（boat 白名单）经 grep 确认本线无对应代码路径，不适用。
  与「光影使世界透明」问题无关。
- **A · 配方书 WARN 刷屏**：`GunSmithTableRecipe#isSpecial()` 返回 `true`。枪匠台
  配方由 `TableRecipeManager` 消费、不走原版配方书，`placementInfo() = NOT_PLACEABLE`
  是有意为之；此前 vanilla `RecipeManager#finalizeRecipeLoading` 据此逐条 WARN
  `can't be placed due to empty ingredients`（玩家日志约 250 行）。`isSpecial=true`
  的另一效果（`unpackRecipeInfo` 跳过布置）只遍历 `recipe.display()`（本模组为空），
  故为 no-op。
- **C · glock_17 draw 动画幻影音效**：删 `glock_17.animation.json` 中 `draw` 动画
  尾部的 `sound_effects` 块——被引用的音效资源 `p24_pi_golf17_stockskel_raise`
  不存在；其他动画音效均以 `tacz:glock_17/...` 形式正确引用。JSON 经解析校验，
  其余动画键不受影响。
- **D · Iris「Shader already assigned」日志噪音**：删
  `IrisCompat#assignCommonEntityPipelinesToHandIfNeeded`（方法本体、失效
  `RenderPipelines` import + `ShaderCompat` 门面 + `GunModClient#enqueueWork`、
  `GunItemRendererWrapper` 第一人称渲染路径、`PolyMeshGpuRenderer` 三处调用点）。
  Iris 26.2 初始化时已自动把 `entity_cutout` / `entity_translucent` 归类进 HAND
  程序，手动 `assignPipeline` 冗余且刷日志。scope / mesh 管线机制
  （`assignPipelineToIris(Any)`、`ASSIGNED_SCOPE_PIPELINES`）保留不动；移除方法全仓
  零残留引用。
- **E · scope mask 空几何 WARN 误报收窄**：该 WARN 原本只要 mask 启用且未收集到
  ocular 几何就触发——空手、持剑、持机瞄枪也误报。新增 `isMainHandGunWithScope()`
  门：仅在主手持有带瞄具枪械、本应收集到几何却失败时才告警
  （`ScopeMaskRenderer`）。
- 编译门 CI（`compileJava`）通过；四项均为静态修复，**实机待测**。

## 1.1.8+neoforge.26.2.R3 — 2026-09-07

R3 为 R2（2026-09-01 发布）之后的三类修复热修：①枪包脚本环境缺 Lua `string`
库（第三方包 `string.*` 即崩服）；②创造模式搜索栏搜不到任何物品；③开镜
mesh 枪身裁剪判据时序 + 7 个「静默失效」事件处理器补接线；另含两笔姊妹线/
权威线同步（mesh/PIP/镜内文字等）。四批修复均经**维护者实机测试 PASS
（2026-09-07）**；编译门走 CI。

### 修复：第三方枪包脚本一用 `string.*` 就崩服 —— Lua `string` 库缺失（2026-09-06）

- **症状**（第三方枪包，如 [TACZ] Phoenix Gunpack，用户报告）：`Ticking player` →
  `org.luaj.vm2.LuaError: ra1k_gun_logic:216 attempt to index ? (a nil value)`，持枪即
  崩、再进世界秒崩循环；同一枪包在官方 TaCZ 1.1.8 上正常。自带默认枪包脚本
  （tacz_default 与 lrtactical 全部）经 `grep "string\."` 核对**零命中**，故
  R1/R2 枪包实测从未暴露。
- **根因**：移植 `ScriptManager` 时丢了官方同位的 Lua `string` 库加载行 —— 官方在该位
  加载 Figura fork luaj（`3.0.8-figura`）的 `JseStringLib`；本线（与 1.21.11 姊妹线同）
  因 NeoForge jarJar 不能照搬 Fabric `include`，改 vendor 本地上游
  `libs/luaj-jse-3.0.1.jar`，上游 3.0.1 **没有** `jse.JseStringLib`（`unzip -l` 核对），
  照抄官方那行编译不过、连行带库一起删 ⇒ Lua 全局根本没 `string` 表，脚本一访问
  `string.xxx` / `("…"):format()` 即崩（报错签名即「索引型访问 nil」，非「调用 nil」）。
- **修法**：`ScriptManager#secureStandardGlobals` 在官方同位补
  `globals.load(new StringLib())`（上游 3.0.1 的等价类，上游
  `JsePlatform#standardGlobals` 同位同惯用法；`libs/luaj-jse-3.0.1.jar` 已含
  `org/luaj/vm2/lib/StringLib` 及 `format/sub/find/gmatch/gsub` 等内部类）；import 增
  `org.luaj.vm2.lib.StringLib`。`string` 表与字符串元表一并恢复。安全边界不变
  （仍无 Coroutine/Io/Os/Luajava）。本修自 1.21.11 姊妹线回传（其 commit `47960ae`，
  分支 `arena/01a07887`），本线与该姊妹线共用的 vendor jar / `ScriptManager`
  逐字节同源，改动逐字等价。
- 证据、姊妹三线对照与验收清单见
  `docs/records/SCRIPT_STRINGLIB_RESTORE_262_20260906.md`。
  **维护者实机测试 PASS（2026-09-07）**（Phoenix 枪包崩溃场景本线复测通过；
  姊妹 1.21.11 线同字节修复亦已 PASS）。

### 修复：创造模式搜索栏搜不到任何物品（含 tacz / lrtactical 全部条目）（2026-09-03）

- **症状**：创造栏各页物品齐全、无异常无日志，但搜索页任何关键词（连原版物品在内）
  都返回空结果。
- **根因**：`ClientPacketHandlers#onSyncGunPack` 在枪包同步后重建标签内容，却把
  `CreativeModeTabs` 的记忆化参数（`CACHED_PARAMETERS`）钉成与创造界面稍后所呈参数相同
  的值。26.2 的搜索栏不再按 `getHoverName()` 过滤，而是查 `SessionSearchTrees` 的异步树；
  该树唯一的写入点在 `CreativeModeInventoryScreen#tryRebuildTabContents` 内，且位于
  「参数未变 ⇒ 提前 `return false`」之后 ⇒ 索引一次都没建，查询落到
  `CreativeModeTabSearchRegistry` 的静默兜底 `SearchTree.empty()`（所以不报错、只是恒空）。
  附带同源缺陷：`hasPermissions` 取 `player.isCreative()`，而 26.2 界面侧的门是
  `canUseGameMasterBlocks() && options.operatorItemsTab()`（前者自 1.21.11 起读权限集，
  不再等价于 `Abilities#instabuild`）⇒「创造但非 op」的玩家会拿到按 op 门构建的
  操作员页内容，且因记忆化命中界面不会自行纠正。
- **修法**（均在 `ClientPacketHandlers`，非绕过、非空实现）：①`hasPermissions` 改用界面
  同款门，使本处构建内容与界面将构建的内容一致；②两次 `tryRebuildTabContents` 之后新增
  `refreshCreativeSearchTrees(...)`，逐字镜像 NeoForge 26.2 界面里的索引循环
  （`allTabs().filter(hasSearchBar)` + 按页 key 调 `updateCreativeTooltips` /
  `updateCreativeTags`），因此不依赖记忆化是否命中、也不依赖玩家之后是否重开界面；
  ③新增 AT `public net.minecraft.client.multiplayer.ClientPacketListener searchTrees`
  （字段名取自 NeoForge 26.2.x patch 中的原版被删行，非猜测）。
- 26.2 逐 API 指认表、被排除的 6 类假设（`accept` vs `acceptAll`、`TabVisibility`、
  后台 tooltip 线程安全、`LanguageMixin`、`TooltipEvent`、日志）、与 1.21.11 姊妹线的
  有意差异及运行期验收清单见
  `docs/records/CREATIVE_SEARCH_SYNC_FIX_262_20260903.md`。
  **维护者实机测试 PASS（2026-09-07）**（本线创造搜索场景复测通过；同根因同
  修法在 1.21.11 线亦已 PASS）。

### 修复：7 个「静默失效」事件处理器补接线 —— 方法体在、事件总线从未注册（2026-09-02）

- **症状**（26.1.2 线工单通报，本线独立扫描确认同一缺陷集合）：编译过、
  启动无报错，但下述功能整块失效——①跨维度后服务端换弹「动画连贯、子弹
  不变」（`reloadStateType` 残留）；②BURST 连发只出第一发、Lua
  `safeAsyncTask` 永不执行（`CycleTaskHelper` 无人 tick，**最严重**）；
  ③爆头 AABB 与交互键黑白名单两缓存永远为空；④重生不自动补弹；
  ⑤子弹不敲钟、不碎玻璃；⑦主手持枪仍可左键挖掘（服务端兜底缺失）。
- **根因**：移植时只搬了方法体，未挂任何 `@EventBusSubscriber`/`addListener`。
- **修法**（全部为补接线，方法体语义不动）：
  `TravelToDimensionEvent`→生物接 `EntityTravelToDimensionEvent`（传送前，
  过滤同维度、排除玩家）+ 玩家接 `PlayerEvent.PlayerChangedDimensionEvent`
  （传送后）；`ServerTickEvent`→`event.tick.ServerTickEvent.Post` 驱动
  `CycleTaskHelper.tick()`；`LoadingConfigEvent`→`ModConfigEvent.Loading/.Reloading`
  （mod 总线，按 `tacz-server.toml` 过滤）；`PlayerRespawnEvent`→
  `PlayerEvent.PlayerRespawnEvent`（不过滤 `isEndConquered()`，对齐官方）；
  `BellRing`/`DestroyGlassBlock`→补 `AmmoHitBlockEvent` 注解订阅（发布点
  `EntityKineticBullet#onHitBlock` 原本就在）；`PreventGunClick`→
  `PlayerInteractEvent.LeftClickBlock`（服务端兜底；客户端
  `ClientPreventGunClick` 原本已接线）。
- **明确不修**：`CommonLoadPack`（全谱系有意空壳）、`GunFinishReloadEvent`
  （官方 1.20.1 也从未 post，不补发射点）、`ChangeGunPropertyEvent`（本线
  经 `AttachmentPropertyManager` 在役，非孤儿）。工单第 6 项
  `PreventsHotbarEvent` 本线**已在役**（`ClientGameEvents#onRenderGuiLayer`
  真实转发，非 26.1.2 线的幻影调用点），且全层取消语义与官方 1.20.1
  （无 overlay 过滤）及 refab 26.2（GuiMixin 取消整个 HUD 提取）两个权威
  一致，不收窄为 HOTBAR-only——与 26.1.2 线修法有意分歧，论证见 records。
- 逐 API 的 NeoForge 26.2 源码指认（`类#方法(签名)` @ 26.2.x 分支文件:行）、
  四类扫描命令与结果、验收清单见
  `docs/records/WIRE_DEAD_HANDLERS_262_20260902.md`。
  **维护者实机测试 PASS（2026-09-07）**。

### 修复：开镜 mesh 枪身裁剪判据时序 —— 高模枪身/配件从未被孔径裁掉（2026-09-02）

- **症状**（用户实机，26.2 两线独有）：高模枪枪身（配件未知）仅开启二次
  渲染时「看起来」被高倍镜裁切。方向经用户澄清：**裁切是正确行为**（与
  cube 枪身、26.1.2 基线一致），不裁切才是 bug。
- **根因**：R5 移植的 mesh 裁剪判据（`maskReadyForViewmodel`）在
  executeSolid **之后**的手部绘制点查活几何，而阶段边界的掩码绘制
  （executeSolid 之前）finally 已把 `ScopeMaskGeometry` 清空 ⇒ 判定
  **恒 false** ⇒ 裁剪从未生效；二次渲染的镜内画面恰好是不含视模的整幅
  世界渲染，才「看起来裁了」。cube 枪身在 submit 时判定（几何在场）
  一直正常，故只有 mesh 缺裁。
- **修法**：`ScopeMaskRenderer` 加「本帧画过允许裁视模的掩码」帧快照
  （画掩码时、清空前记下）；`ScopeBodyRenderTypes` 加绘制时变体
  `maskReadyForViewmodelAtDraw` / `clipForViewmodelAtDraw`（与 cube 同开
  同关）；`PolyMeshGpuRenderer` 两处绘制时判据（自定义 pass + Iris
  RenderType 路）换用之；裁剪首次生效打一行 log-once。
- 排查全记录（含第一轮误判与回滚）见
  `docs/records/BUG_MESHGUNBODY_SCOPE_CLIP_RERENDER_20260902.md`；
  实机判据见 `docs/MESH_LOADER.md` §5.2 第 18 条。
  **维护者实机测试 PASS（2026-09-07）**（开镜高模枪身按孔径正确裁切）。

### 同步 Fabric 26.2 线 `arena/01a05e3e`（tip `dee2578d`，2026-09-02 对账，R5）

> 游戏语义权威线（AGENTS §0）自 R4 取货点 `bf5bc5a` 又前进 6 笔实质提交
> （+ 探针/文档），逐 commit 核对本线基线后等价移植 5 件、判 4 项不适用；
> 完整对照与回执见 `docs/records/REFAB_SYNC_0105E3E_R5_20260902.md`，
> 验证判据见 `docs/MESH_LOADER.md` §2.8 / §5.2 第 13-17 条 / §5.4 第 7 条。
> **证据级别：静态闭环 + 逐字节基线比对 + NeoForge 源码联网核对；本线 CI 编译门
> 与实机均未跑，不宣称已修。**

- **mesh 枪身开镜目镜裁剪**（她 `7227ff99`，26.1.2 线 `ee77059` 同款缺口）：
  collector 枪身走 `clipForViewmodel` 的 SCOPE_MASK 管线，GPU 手部表画的 mesh
  枪身却从不经过那次替换 ⇒ 枪管穿进镜内画面。新 `LIT_CLIPPED_PIPELINE`
  （无光影裸 pass）+ 光影侧手部表过 `clipForViewmodel`（与立方体枪身同一份
  替换），两路共用 `maskReadyForViewmodel(true)` 判据、与立方体裁剪同开同关；
  世界表不裁。
- **PIP 二次渲染：镜内那遍世界表「各自登记、各自画、画完即清」**（她
  `3151adcd`→`dc24a2b7`，与 1.21.11 `237dc153` / 26.1.2 `db360639` 同因同修）：
  26.2 每遍 `LevelRenderer#render` 都会把本帧提交节点重画一次 ⇒ 镜内那遍
  **确实重新提交**世界 mesh 枪（她自己的哨兵日志被用户实机 latest.log 推翻
  了第一轮的「不适用」裁定）。删 `shouldSubmitGpuWorld` 的镜内拒收、
  `renderWorldAfterSolid` 镜内画完即清表，修掉「二次渲染镜头里高模枪退化成
  立方体、退镜/关二次渲染就正常」；两条 log-once 常驻供回报对表。
- **开镜距离补偿**（她 `08869095`）：两道 poly 距离闸门（48 / 16 格）原按裸眼
  距离判定，4x 镜下观感只剩 12 / 4 格 ⇒ 举镜看到的掉落物/第三人称 mesh 枪
  几乎必然是立方体。闸门阈值乘 `ScopePipRenderer.currentDetailZoom()`
  （`1+(zoom-1)·progress`，收镜回 1），`Throwable` 守卫不连坐。
- **纹理 render pass 外预解析**（她 `99b15b28`，26.1.2 线 `2ae4c29` 踩坑）：
  懒加载的贴图在 pass 内上传被拒 ⇒ 全 GPU 提交的枪贴图永远加载不上、每帧报错
  + 紫黑。`drawList` 改在 `createRenderPass` 之前预解析 `viewsByTexture`，
  失败按纹理去重打日志。
- **预热窗口挡 `allChanged`**（她 `99b15b28`，26.1.2 线 `d3f0fdc` 实机崩溃链）：
  `LevelExtractorScopePassMixin` 的取消闸扩到 `isBuildingScopePipeline()`
  预热构建窗口，防 Voxy 主栈改绑瞄具管线 ⇒ 主画面远景永久错乱。
- 交叉印证（上轮已搬，本轮补证）：跨包合成 `tacz:nbt` 的肇事材料样本
  （`{"type":"tacz:nbt",…,"items":"tacz:attachment"}`）与上轮 `RecipeCompat`
  改写覆盖的形状逐字吻合；`PartialNbtIngredient` 与她的 `TaczNbtIngredient`
  已逐语义对读等价。

**明确不搬**（理由见 records 文档 §2）：FCAP 保存断桥桥接（本线原生
NeoForge `ModConfigSpec.save()` 落盘链路已接好并经 R2 实机，FCAP 断层不存在；
已联网核 NeoForge 源码）、`tacz:nbt` 注册一等 ingredient（改写路径全覆盖，
`PartialNbtIngredient` 语义等价）、空闲释放拒释放熔断（本线从未引入空闲释放
实验入口）、日志级别（保留与 1.21.11 姊妹线一致的 `warn`）。**遗留另案**：
世界语境贴图与第一人称不同源（少 `/uv/` ⇒ missing-texture 兜底，她侧同样
未修）。版本号**未动**（仍 `1.1.8+neoforge.26.2.R2`）⇒ README 无需跟改。

### 同步姊妹 1.21.11 线 `arena/01a05e43`（tip `5fa0963`，2026-09-01 对账）

> 姊妹线 `41319d7`（其自 Fabric 线 `01a05db2` 的同步）逐 commit 核对本线现状后等价移植；
> 完整对照与「不搬清单」见 `docs/records/SYNC_SIBLING_0105E43_20260901.md`。
> **证据级别：源码级静态闭环（含动画三文件逐字节比对）；本线 CI 编译门与实机均未跑，不宣称已修。**

- **tooltip 纯查表**（姊妹 `c9b8ba1`，对齐本线 `ec51f556`）：
  `ClientAttachmentItemTooltip` / `ClientBlockItemTooltip` 不再走 `I18n.get`
  （「查表 + `String.format`」的格式化接口，枪包把 `tooltipKey` 写成含 `%` 的内联串时
  返回 `"Format error: ..."`），改用 `Language.getInstance().getOrDefault(...)` 纯查表。
  `PapiManager` 本线早已同修（`ec51f556`），与姊妹 tip 逐字等价，未动。
- **`tacz:nbt` 跨包材料**（Fabric 线 `e1aad10` 第 1 件，经姊妹线等价改写）：
  枪包升级工具产出的 `tacz:nbt`（`items` 常为单字符串、`partial` 布尔）本线此前不认、
  整条配方解析失败。`RecipeCompat.normalizeCustomIngredient` 现在把 `tacz:nbt` 改写为
  已注册的 `neoforge:ingredient_type=tacz:partial_nbt`（`strict = !partial`，缺省 strict，
  与本线 `PartialNbtIngredient.CODEC` 的 `optionalFieldOf("strict", false)` 吻合），
  `items` 字符串→数组；旧的无 type `{item+nbt}` 写法不再**静默丢弃 nbt**，
  改写为 partial 宽松子集语义并 INFO 记一笔；`GunSmithTableIngredient` 解析失败的 WARN
  带上规范化形态 + 原文，catch 面加 `LinkageError`。（改写逻辑 13 组 JSON 用例独立模拟
  全 PASS，Java 编译待 CI。）
- **`/tacz overwrite` 落盘**（等价姊妹 `cd14a2a` 第 4 项）：命令行开关绕过了 Cloth 面板
  的 savingRunnable，改完重启回默认；现在 `PreLoadConfig.spec.save()` 显式落盘
  （本线原生 NeoForge `ModConfigSpec#save` = `loadedConfig.save()`，无需 FCAP 那套
  ConfigPersist）。
- **lang 补 2 键**（en/zh，取值与姊妹线逐字一致）：`attribute.name.tacz.bullet_resistance`
  （被 `ModAttributes` 实际引用，此前属性名显示原始键）与 `commands.tacz.arguments.enum.invalid`
  （本线暂无 Java 引用，按三线键表对齐防缺键）。

**明确不搬**（对照姊妹 `41319d7`，理由见 records 文档）：P0-a functionalTasks 手动 flush
（本线 `super.submit` → `BedrockModel#submit` 自带无条件 `submitFunctionalTasks`，
姊妹线系其自回放架构特有病）、P1 镜内文字掩码裁剪全套（本线已有更完整独立实现：
`ScopeTextSubmitter`/`ScopeTextRenderTypes`/`scope_text_final.fsh`/`ScopeFinalRingOverlay`
延迟路径 + Iris 桥）、动画两修（本线三文件与姊妹 tip 逐字节相同，无差异可搬）、
LR「幽灵使用」/耳鸣资源（姊妹 `81dfb50`/PR #24 的全部内容本线已逐件在位，无差异可搬）、
姊妹 CI workflow `.yml`（按仓库所有者流程由人手动跟进）。版本号**未动**（仍 `1.1.8+neoforge.26.2.R2`）⇒ README 无需跟改。

## 1.1.8+neoforge.26.2.R2 — 2026-09-01

### 目标环境

- Minecraft 26.2
- NeoForge 26.2.0.64 release
- Java 25
- Gradle 9.2.1 / ModDevGradle 2.0.144

### 品牌

- 接入 26.1.2 定稿的原创品牌标：`icon.png`（512² 方形头像）与 `logo.png`
  （1280×360 Mods 横幅），青色四段瞄具环 + 铜色 R。`neoforge.mods.toml` 写入
  `logoFile="logo.png"` 与 `logoBlur=false`；用 `scripts/generate_branding.py`
  重新生成，逐字节与 26.1.2 一致。不使用官方 TaCZ 图标（CC BY-NC-ND 4.0
  禁止再创作），决策快照见 `docs/records/BRANDING.md`。

### 修复

- 同步姊妹分支 `arena/01a04e96` 的检视动画两连修（`4aa8d7b` + `12d6f3c`）：
  `stopAnimation` 原先只停轨道上的当前 runner，而带过渡时长启动的动画在过渡完成前
  是挂在旧 runner 的 `transitionTo` 上的 —— 开镜时检视（脚本 `inspect.transition`
  的打断分支必然落在 0.2 秒过渡窗口内）停的是早已停止的旧残骸，检视动画成了无主
  僵尸，状态机已回 idle、挂在 inspect 态上的打断手段全部失联，只有切枪/丢枪能救。
  改法分两步且必须一起拿：先让 stop 连坐 `transitionTo`；再引入 runner 出生序号与
  `AnimationStateMachine#trigger` 的转移前快照，豁免「本次 trigger 刚启动的后继
  动画」—— 否则检视中换弹的换弹动画会被 exit 的 stop 当场误杀。
  三文件基线已与姊妹侧逐字比对确认为其修复前状态。**源码级同步，未实机。**

- 修复枪包内联占位符被 `String.format` 解析成 `Format error: …`（`c1b687b`）：
  display json 的 `text_show` 走 `PapiManager#getTextShow`。上游 1.20.1 是
  `I18n.language.getOrDefault(textKey)` —— 纯查表，查不到原样返回键。26.2 的
  `I18n.language` 字段没了，移植时误换成 `I18n.get(textKey)`，而它**不等价**
  （26.2 `I18n` 字节码实读）：查表之后还要 `String.format`，抛
  `IllegalFormatException` 时返回 `"Format error: " + s`。对「把显示串直接内联进
  `text_key`」的枪包是致命的（MK5HD 的 `"%ammo_count%"` 不是语言键）：查表落空
  原样返回 → `%a...` 被当格式说明符 → 抛异常 → 垃圾串在前，而下面 PAPI 的占位符
  循环照常把 `%ammo_count%` 换成弹药数，真数字缀在最后。改回纯查表语义：
  `Language.getInstance().getOrDefault(textKey)`。**未实机。**

- 修复三处 26.2 编译错误：`PapiManager` 的 `Language` 类名（26.2 是
  `net.minecraft.locale.Language`，不是 `net.minecraft.client.resources.language.Language`）
  与 `GameRendererMixin` 漏 import（`bf2a16f`）；`ScopeFinalRingOverlay` 的方法名
  （26.2 是 `getModelViewMatrixCopy`，`ce24ef8`）；`Ordered` 与 `SubmitNodeCollector`
  在 26.2 是**平级类型**、`instanceof` 恒假（`30966ea`，修 `475ea40` 的编译错误）。

- 修复开光影后镜内裁切整体失效（含低倍镜准星溢出目镜）—— **draw 时的 uniform /
  采样器状态被覆盖**。Iris 的 `MixinGlCommandEncoder` 也在 `GlCommandEncoder#trySetup`
  的 RETURN 注入，并在那里调用 `ExtendedShader#iris$setupState`
  （`_glUseProgram` + `ProgramSamplers#update()` + `ProgramUniforms#update()`），
  而本仓写 `tacz_ScopeMaskMode` 的 hook 挂在**同一个 RETURN 点**、
  `IrisExtendedShaderMixin` 又在 `iris$setupState` 的 RETURN 把它无脑写回 0。
  两个处理器的先后由 mixin config 应用顺序决定，一旦本仓排在 Iris 之前，
  mode 就被写回 0 且本 pass 内无人再写 —— 镜身与准星一起不裁。
  改为**两个写入点**（`trySetup` RETURN + `iris$setupState` RETURN，
  pass 在 `trySetup` HEAD 记录），谁最后跑都得到正确值，与 mixin 顺序无关；
  并修掉「拿 A 程序的 uniform location 去 `glUniform1i` 当前程序」的静默无效写入。
  取证（含 Iris 钉死 commit `8f3a7a3` 的 `MixinGlCommandEncoder` 原文）与复测清单见
  `docs/records/SCOPE_MASK_HULL_SLOPESPACE_20260827.md`。**未实机。**

- 修复开光影后镜内裁切整体失效（含低倍镜准星溢出目镜）：`ScopeMaskRenderer` 的
  凸包孔径填充原先要把投影 UBO 读回 CPU，开光影后该读回必抛
  `IllegalStateException: Buffer is not readable`（本仓 `latest.log` 实录，Iris
  `1.11.2+mc26.2`），于是凸包每帧回退逐立方体描摹，板条目镜的孔径没被填上。
  改为在**光线斜率空间**求凸包（`NDC = (P00·x/-z, P11·y/-z)` 是保凸包的正系数
  轴向缩放），写回时整片扇面共用一个视深度 —— 不再需要投影矩阵与其逆，
  也去掉每帧 64B 的 GPU 读回；并补上姊妹仓已有、本仓缺失的近平面炸包保护
  （`SLOPE_SANITY_LIMIT`）。`ScopeMaskHullFill=false` 仍是即时回退开关。
  取证与复测清单见 `docs/records/SCOPE_MASK_HULL_SLOPESPACE_20260827.md`。
  **源码级修复，沙箱无 JDK 无法编译，未实机。**

- 修复 LRTactical 长按使用状态分叉，并补齐耳鸣音效与药效图标资源。

- 修复 26.2 首次生产编译暴露的 FOV event、HUD tick、AvatarRenderer descriptor 与三个
  transformed member AT 问题。
- 回流 26.1.2 R1 多人修复：`ServerMessageGunDraw` 的可空栈改 optional stream codec，
  防止首次/空手切枪的 tracking 广播踢出玩家。
- 将 `AttachmentsTagManager` 与 `RecipeFilterManager` 接入 network-cache listener，恢复
  RECIPE_FILTER / ATTACHMENT_TAGS 的联机同步。
- 四个双端 `Item#getName(ItemStack)` 改用 common index，避免 dedicated `/give` 路径加载
  client 类并崩服。
- Iris 已自动分类 pipeline 时，将 `Shader already assigned` 视为成功而不是兼容失败。
- 修复 `neoforge.mods.toml` 注释中的未知 dollar-brace 被 Groovy template engine 求值的问题。
- 低倍 sight 的 reticle containment 与 full-viewmodel clipping 拆分：低倍使用
  reticle-only mask，高倍使用完整镜身/枪身/配件/火光 mask。
- 安装 Punchy! 时右手脱离枪身、枪+手臂整体摆幅过大：按姊妹项目语义接入可选 mixin，
  持枪期间让 Punchy 的独立手臂与位移矩阵让出给 TACZ 第一人称状态机。
- Punchy! 开镜灵敏度过高：改走客户端 aiming 进度与 KeepingItem，并挡住 Punchy
  自己的 look/FOV 补偿。光影目镜裁切（BUG1）的尝试已撤回。未实机。
- 投掷物静止拉栓反复抖动：官方手雷脚本用字面量 `idle` 表示取消拔销，移植层却把近战
  专用的 `INPUT_IDLE` 每 tick 打给投掷物，两者撞名。位移 tick 改回只驱动近战。
- 跟官方 0.4.3 能跟的契约：烟雾粒子改采环境光（邻格回退、最低 2，不再全亮
  `0xF000F0`）；可预燃投掷物在手上炸改为 `prepare + 完整 lifeTime`（26.2 仍先
  `stopUsingItem` 再 `onThrow`）；display 增加 `display_offset` /
  `entity_transform`；消耗品补 `ConsumableItemRenderer` 与 display 通道。
  tooltip 自定义描述本仓已有，未改。未实机。
- 可预燃满进度后 `life` 被夹到 0：实体 tick 改为 `life >= 0` 才超时引爆，
  `0` 当帧炸，C4 `-1` 仍不超时。未再被用户打回。
- `5f6b9e7` 曾给开镜 `xBob` 乘 `1/zoom`、并加宽 Iris HAND 片元注入。用户复测
  高倍目镜仍不裁、开镜滞后仍在。相关代码已回退到 `305bed1`。审计与下一任
  提示词：`docs/records/SCOPE_IRIS_VIEWLAG_AUDIT_20260826.md`（§0 清点本分支已落地
  的 Punchy / 0.4.3 / fuse / display，禁止当下任空白仓）。不得标 PASS。

### 新增：LRTactical 内置层

- 从 26.1.2 R1 稳定尖端前滚 throwable / melee / detonator / consumable 四类基础物品、
  explode / sticky / smoke / stun / effect-cloud 五类投掷行为、LR 数据/配方/Lua 装载与
  `lr1` payload 同步。
- 接入三类 tooltip、使用进度 HUD、id-keyed 分类冷却遮罩、耳鸣压音量、实体渲染与
  26.2 item-model 分流；无内容包时使用 vanilla 占位资源。
- 26.2 专项修正：受保护 `SimpleParticleType` 构造、即时药效方法拼写、Java 25 mixin、
  `GuiGraphicsExtractor` / `SoundEngine` 注入点复核与 `Player#canCriticalAttack` AT。
- 不含 flash_shield，不打包 LRTactical 原作 ARR 美术。26.1.2 源基线已有单机/专服 PASS，
  但 26.2 LR 实机矩阵仍待执行。

### 新增：镜内画中画（Scope PIP，默认关闭）

- 从姊妹分支 `TaCZ_Refabricated_Unofficial` 的 `26.2(main)`（尖端 `fcaa2b8`，上一同步点
  `7f6d1bf`）按本仓 NeoForge 表面重写接入：重投影模式（默认）+ 实验性二次渲染模式
  （`ScopePipRerender`），以及 Iris / Voxy / Sodium / PhysicsMod 四条兼容层。
  仅 `client.*` 包、不引入 Fabric 注解；`FabricLoader` → `ModList`，ForgeConfigAPIPort →
  `ModConfigSpec`，管线走 `RegisterRenderPipelinesEvent`。
- 新增 12 个 `ScopePip*` 选项，默认值与值域**逐项跟随姊妹分支**（`ScopePipEnable=false`、
  `ScopePipAllowShaderPacks=false`），便于两边 A/B 对照。关闭时运行路径与合入前逐位等价；
  运行期任何异常自我停用并退回整屏变焦。
- 同步姊妹分支 `5a96423` + `c74b34b`：新增倍率下限闸门 `ScopePipMinMagnification`
  （默认 4.0，1.0~100.0）—— 当前档位倍率低于该值时 PIP 让位、回经典整屏变焦。
  低倍镜（2×/3×）下整屏变焦观感本就自然，而 PIP 每帧要付一次全屏拷贝（二次渲染
  模式下是整遍世界重画）。组合镜按当前档位判定，切档自动跟随；`inactiveReason()`
  与 `wantsIrisComposite()` 两处加闸门即可覆盖四个时机（已逐行核对调用点）。
   已接入游戏内菜单与中英文文案。**未编译、未实机。**
- 同步姊妹分支 `9df8718`：新增 `ScopePipRerenderInterval`（1~4，默认 1）—— 二次渲染
  模式下镜内那一遍世界每 N 帧才真跑一次，其余帧复用离屏纹理里的上一帧成品。
  这是**光影下唯一砍得到大头的杠杆**：光影 + 二次渲染的帧率对半，根因是整条 Iris
  管线每帧跑两遍，N=2 直接把那份额外开销减半；代价是转视角时镜内内容滞后 N-1 帧，
  镜外主画面永远满帧率。复用有两道守卫：target 重建代数必须一致（否则新纹理内容
  未定义），帧差必须 < N（帧序号只在 `GameRenderer#extract` HEAD 递增，每帧恰一次，
  不受 Iris 一帧两趟手部 pass 影响）。
  同时把 `ScopePipResolutionScale` 的**真实作用域**写进配置注释与 tooltip，并在两条
  不消费它的路径（重投影模式、光影下）各打一条一次性日志 —— 免得玩家调了没反应
  当成 bug 报。该旋钮只在「二次渲染 + 无光影」下生效。
- 镜内合成的边界**只有着色器里的软掩码约束**（掩码为假即 discard），与姊妹分支一致。
- 含姊妹分支 `052e600` 的修复：只有主画面的 `LevelRenderer.submitNodeStorage` 需要保留
  提交节点，Iris `ShadowRenderer` 那份专用存储每帧照常清空；此前无差别拦截会让
  Iris 阴影队列永不释放（每开镜帧沉积 ~3.7 个 Submit/DrawCommand，地板 ~7 FPS）。
  取证与复测协议：`docs/records/REFAB_SCOPE_PIP_FPS_DECAY_20260829.md`。
- 按裁决**不同步**那批实验装置（`ScopePipResourceProbe`、`ScopePipDebugGpuMem`、
  `ScopePipReleaseIdlePipeline`）；它们的调查记录随同步存档。完整取舍与未验证清单：
  `docs/records/REFAB_SCOPE_PIP_SYNC_20260830.md`。
- 实机两轮后**移除**移植时自加的「目镜包围盒 → 硬件剪裁（scissor）」：
  它要拿手持那一遍的投影把斜率包围盒换算成屏幕 NDC，而 26.2 上 CPU 侧拿不到它 ——
  ① `renderItemInHand` 第三参数实测是**视图矩阵**（`m00 ∝ cos(yaw)`，随朝向胀缩
  且在两半球变号，于是朝南那半边被切成随朝向变化的矩形）；
  ② 改用 `CameraRenderState#projectionMatrix` 后变成**恒矩形**，说明它是世界投影、
  比手持那一遍更宽（手持用的是更窄的 FOV）；
  ③ `RenderSystem#getProjectionMatrix()` 在 26.2 已不存在，投影 UBO 读回在有光影时
  必抛 `Buffer is not readable`。既然无法被正确计算，就不再保留：相关字段、换算、
  scissor 调用与矩阵采集全部删除。完整的两轮取证与「想加回来唯一正确的做法
  （在着色器里用环境 Projection uniform 做斜率空间判定）」见
  `docs/records/REFAB_SCOPE_PIP_SYNC_20260830.md` §5.5。
- **源码级移植，未经本仓编译；上面这条移除同样未经实机复验**（沙箱无 JDK / Maven 源
  与游戏）。禁止写 PASS。

### 新增：镜内裁手（同步姊妹 `94179d4`，她侧已 PASS）

- 高倍镜掩码就绪时，第一人称手臂改走「镜内 discard」管线：手臂的 RenderType 是
  `AvatarRenderer#renderHand` 内部自己挑的 `entityTranslucent(skin)`（字节码实读），
  调用点无法直接换 —— 用 collector 动态代理在提交穿过时把那个 RenderType 原地替换。
  判据是 identity 比较：`RenderTypes.entityTranslucent` 按贴图 memoize，同皮肤恒同实例。
- 管线复用火光那条 `FLASH_TRANSLUCENT_CLIPPED_PIPELINE`（同 blend / snippet / define），
  但 RenderSetup **不能**复用 `create(...)` 助手 —— vanilla `entityTranslucent` 的 setup
  比 `entityCutout` 多 `affectsCrumbling()` + `sortOnUpload()`，少了会出现二层袖压一层臂
  的错序。
- 掩码未就绪（低倍镜 / 光影 / 配置关闭）时原样返回真 collector：最坏回到「镜内见手臂」
  的既有行为，绝不画错模型。
- **源码级同步，未经本仓实机验证。**

### 新增：镜内文字（同步姊妹 `9d03659`，她侧已 PASS）

- 瞄具上的文字（MK5HD 弹药计数 / "AMMO" 标签一类）此前走 vanilla 字体管线 ——
  `TextFeatureRenderer` 内部从 `GlyphRenderTypes` 三件套里挑 RenderType，
  调用方无任何注入点，只能靠「开镜到 0.35 才显示」的门禁治标。
- 改为徒手走 `Font#prepareText → visit` 后门拿字形几何，塞进新的 `scope_text`
  裁剪管线（vanilla TEXT 配方 + `SCOPE_MASK`，语义同准星：只保留镜内）。
  多页字体图集按页分组，每页复用 `ScopeMaskTextureHandle` 的空壳纹理思路。
- 任一环不可用（总开关关 / 光影 / 掩码 target 失败）即回退 vanilla `submitText`，
  行为退回「开镜才显示」的已验证现状，**绝不丢字**。枪身上的文字不受影响
  （`clipToScopeMask=false`）。
- 已知边界：第三方 ttf / unihex 灰度字体走回退路径（不裁但也不裂）。
- **源码级同步，未经本仓实机验证。**

### 新增：内置 TacZ Mesh Loader（TML，`model_type=mesh` 枪包）

来源：VellEagle/TacZMeshLoader `1.21.1_fabric` v0.1.7（GPL-3.0，已登记
`LICENSES.md`），经姊妹分支 `arena/01a04e96` 的 `8c6ad27` 落地，按她的
`SYNC_GUIDE_RENOV_262` §3 二段式推进。维护者确认本仓用户确有 `model_type=mesh`
枪包后，由「暂不移植」翻为立项。

- **第 0 步（安全子集）**：纯 collector 路径、无 GPU 烘焙。四个模型
  （枪 / 配件 / 弹药 / 方块）+ 四个装载 mixin（`GunDisplayInstance` /
  `ClientAttachmentIndex` / `ClientAmmoIndex` / `ClientBlockIndex` —— 目标全是本仓
  自有类，不是第三方表面，故 mixin 配置沿用 `required=true` + `defaultRequire=1`：
  装载点改名就 fail-fast，而不是静默丢功能）+ 独立 mixin 配置
  `tacz.mesh.mixins.json`。枪的弹匣走双通道：主遍历 exclude
  `additional_magazine` 子树，立方体弹匣交给本仓 26.2 原生的 `IMirrorGeometry`，
  poly 弹匣按该节点变换补画。
- **近距全模豁免**（`2ee701d`）：无 LOD 低模的高模（36 万顶点级）在玩家眼前的
  第三人称 / 掉落物 / 展示台会被世界顶点预算整层拦掉、只剩立方体。改为在
  `MeshWorldFullDetailDistance`（默认 16 格）内免顶点预算，预算只保护远处与密集
  场景。FIXED / HEAD 是双面语境（既在枪匠桌 GUI 预览、又在世界展示台雕像 / 展示框
  / 背枪），只有非 GUI 那一侧允许豁免，否则 36 万顶点会被全量画进图标。
- **第 1 步：第一人称手部 GPU 静态烘焙**（`728ca3c` —— 取姊妹四笔的**最终形态**，
  不逐笔照搬，因为后三笔全是对第一笔的修正）：骨骼本地顶点一次烘进常驻 VBO
  （ENTITY 格式、light 烘进 UV2），每帧只写 O(骨骼) 次 `DynamicTransforms` ——
  成本从 O(顶点) 降到 O(骨骼)。关掉的四个上游 PR（#33 / #69 / #70 / #71-72）的
  教训逐条落地：HAND 表只收 `ScopeMaskRenderer.isInHandPass()` 期间的提交
  （不是 `transformType.firstPerson()`，世界 / GUI / 掉落物才不会漏进世界 pass）；
  绘制挂在 `executeSolid` 之后（不在任何 render pass 内，此时立方体深度已就绪）；
  换弹 `additional_magazine` 恒走 collector（`mirrorRoot` 矩阵语义不同）；
  translucent 骨骼留在 collector 走排序混合；任何异常即本会话停用并回退 collector。
  光影下默认走 vanilla `RenderType.prepare()` + `PreparedRenderType.drawFromBuffer`
  + `ENTITY_CUTOUT`，让 Iris 按 HAND 程序接管 —— 裸 GPU pass 会绕过光影拦截；
  `MeshGpuUnderShaders` 是诊断用强开。绘制时自乘 `getModelViewMatrixCopy()`
  （collector 路径是 MV_draw × pose_submit 两层，GPU 路径原先只写了后者，
  表现为「朝向恒北」）；光影开关翻转立即失效重烘（旧 VBO 在新布局下属性错位会
  拉伸，一帧都不能再画）。
- **手部路径六连修**（`2a408c7`，同步她 08-31）。**第 1 条是本仓已带病发船的真
  bug**：法线弹栈时序 —— `drawListViaRenderType` 在 `prepare()` 之后、
  `drawFromBuffer` 之前就弹了 MV 栈，而光影包的 `gl_NormalMatrix` 是 Iris 在
  **绘制执行那一刻**从 RenderSystem MV 栈顶取的逆转置（Iris 26.2
  `ExtendedShader.iris$setupState` 源码实读），**不走 `prepare()` 快照**；弹早了
  ⇒ 栈顶只剩 MV_draw，`pose_bone` 旋转层丢失 ⇒ 顶点法线（骨骼本地系）转到错误
  方向 ⇒ 光影下反光的光源关系错乱。位置不受影响（`ModelViewMat` 走 `prepare()`
  快照），所以肉眼容易漏。弹栈移到 `drawFromBuffer` 之后。另五条：两处 catch 补接
  `LinkageError`（Iris / Sodium 升级后签名变了抛的是 `NoSuchMethodError`，
  Error 不是 Exception，漏接 = 崩游戏而不是回退 collector）；GPU 失败不再回写
  `MeshyConfig`（渲染线程写配置文件既不安全，也会把一次瞬时故障固化成用户看不懂的
  持久设置，只置会话标志）；逐帧比对 `ENTITY.getVertexSize()`，stride 变即整代失效
  （原来只认光影开关翻转，可别的 mod 改顶点格式同样会让旧 VBO 被按新 stride 解读）；
  手部消费点带 `RenderSystem.outputColorTextureOverride` 时跳过并清表；
  `PolyMesh` 退化面（零面积）不再写。
- **第 2 步：世界语境 GPU 烘焙**（`ba59ff5` + 修正 `f5fa1a1`，`MeshGpuWorld`
  **默认开**）：第三人称（别人手里的枪）/ 掉落物 / 展示框 / 展示台共用同一套常驻
  骨骼 VBO，每把枪每帧往 `WORLD_DRAWS` 登记 O(骨骼) 个矩阵，在世界帧图的
  `PreparedFrame.executeSolid` RETURN 处统一绘制。
  * 消费点不是 `renderAllFeatures`：26.2 的世界实体 pass 根本不经过它
    （`LevelRenderer.render` 的帧图 lambda **直调** `executeSolid`，偏移 177）；
    而 `renderLevel` 偏移 560 那次 `renderAllFeatures` 在 MV 栈 pop 之后 ——
    在那里画 = 丢掉相机旋转整层 = 枪固定在视角空间（她实测复现；与第 1 步当年
    丢 MV_draw 层是同一个病，这次是丢在栈已空的地方）。
  * NeoForge 表皮差异只此一处：她的 `ScreenRenderTracker` 用 Fabric 的
    `ScreenEvents.beforeExtract/afterExtract` 精确框住 Screen 提取窗口（不能用
    「有菜单开着」或时间戳窗口 —— 那会一开背包全场景跌回 collector，上游 TML
    记载过同款事故）。NeoForge 没有等价事件，改挂 vanilla 的
    `Screen#extractRenderState`（挂点存在性由本仓 `GunRefitScreen extends Screen`
    覆写该方法并调 `super` 编译通过**自证**），并用**深度计数**而不是布尔 ——
    子类覆写里调 `super` 时，super 那次的 RETURN 会把布尔清掉。
  * 光照档 LRU（`MeshGpuLightCacheSize` 默认 4，逐出的 VBO 延迟一帧释放，本帧
    绘制表可能还引用它）与每帧烘焙额度（`MeshGpuBakeBudgetPerFrame` 默认 4，
    病理场景回退 collector 而不是逐帧「逐出—重烘」打摆；额度与缓存容量解耦：
    缓存是显存开销、额度是每帧 CPU / 上传开销）；世界 GPU 失败不再拖垮已实测过的
    手部路径，两者各有独立会话标志。
- 适配（仅三处，其余逐字相同）：去掉 Fabric 的 `@Environment(EnvType.CLIENT)`；
  `ForgeConfigSpec` → `ModConfigSpec`；缓存失效监听器从 Fabric 的
  `ResourceManagerHelper` 改为 NeoForge 的 `AddClientReloadListenersEvent`
  （与 `PlayerAnimatorCompat` 同一范式）。配置面按维护者硬性惯例**同时接 TOML 与
  Cloth**（比姊妹侧多一整个 mesh 分区与中英文文案）。
- 验证：第 1 步由维护者 2026-08-31 实机复测 `docs/MESH_LOADER.md` §5.2 第 8–12 条
  全通过；第 2 步由维护者 2026-09-01 报告**实机 PASS**。
- 仍未量化：GPU 烘焙的**帧率收益数字一个都没有**，只有「成本从 O(顶点) 降到
  O(骨骼)」这个机制性结论。多人满屏高模枪的 fps 对比是最该出数字的地方。

### 变更

- 从包含多人修复与 LRTactical 的完整 NeoForge 26.1.2 R1 稳定基线前滚到 26.2；不是重写。
- 将已 removal 的 `IItemHandler` 路径迁到事务式 `ResourceHandler<ItemResource>`。
- 当前 screen 访问迁到 `Minecraft.gui`；HUD、文本颜色、PiP、shape outline、hand API 与
  Feature Rendering 对齐 26.2。
- 用 refab 26.2 已验证的阶段边界离屏 ocular mask 取代临时 OpenGL raw-depth 方案：
  convex-hull fill、sight/scope 分组、`ocular_ring` 普通重画、反向准星裁切、视模与火光裁切。
- 普通 mask 只使用 `TextureTarget` / `RenderPass` backend 抽象，可进入 OpenGL/Vulkan。
- Iris 改用 HAND pipeline 分类、linked-fragment dormant branch 与逐 draw uniform/texture binding。
- 版本 metadata 定名为 `1.1.8+neoforge.26.2.R1`。

### 工程

- 新增编译验证配方 `docs/ci/compile-check.yml`（**暂存在 docs/ci/，需项目成员移入
  `.github/workflows/` 才生效** —— 沙箱凭据无 `workflows` 权限，直接推会被拒）：
  编译在 GitHub Actions 上跑，日志经
  Contents API 写回分支的 `build-reports/compile-java.log`，供网络受限的环境用
  `gh api contents` 读回 —— 配方随姊妹分支 `arena/01a04e96` 同步（她的 v3，
  v2 的 commit 回推曾因 push 竞争多次失败）。只在本仓 `arena/**` 分支触发，
  `paths-ignore: build-reports/**` 防死循环；`.gitignore` 把该目录排除在提交之外。
- 编译验证配方已从 `docs/ci/` 暂存区**落进 `.github/workflows/compile-check.yml`
  并生效**：编译在 GitHub Actions 上跑，日志经 Contents API 写回分支的
  `build-reports/compile-java.log`，供网络受限的环境用 `gh api contents` 读回。
  只在本仓 `arena/**` 分支触发，`paths-ignore: build-reports/**` 防死循环。
- 新增**收尾用 changelog 流程**（`scripts/generate_changelog.sh` +
  `.github/workflows/changelog.yml`，手工触发）：按 conventional-commit 前缀
  从 `git log` 生成条目草稿（自动剔除 `ci-log` 回推提交），可下载为 artifact
  或回推到 `docs/records/`。**本版条目是人工对照 40 笔提交写的**，脚本从下一版起
  作为收尾骨架使用。
- 版本号一致性门禁（`consistency.yml`）已含**全仓 markdown 相对链接核验**，
  文档搬移不会再留下断链。

- 记录姊妹分支 `arena/01a04e96` 的同步取舍：内置 Mesh Loader（`8c6ad27`，第三方
  `VellEagle/TacZMeshLoader` 的 poly_mesh 渲染，GPL-3.0）**已由维护者确认需求后立项**——
  本仓用户确用 `model_type=mesh` 枪包，此前「暂不移植」的裁定作废。按姊妹
  `SYNC_GUIDE_RENOV_262` §3 的二段式推进：第 1 段（安全子集：纯 collector 路径、无 GPU
  烘焙）分三批，已落地第一批（8 个与加载器无关的核心文件，896 行，**只编译不生效**）；
  第 2 段（GPU 静态烘焙）等第 1 段实机 PASS 再动。许可已登记进 `LICENSES.md`。
  见 `docs/records/REFAB_SYNC_01A04E96_R2_20260830.md` §4.3。

### 修复

- **光影下镜内文字完全不裁（穿出目镜）**：光影下裁剪的执行者不是我们的着色器 ——
  管线被 `assignPipeline` 归入 Iris 的 HAND 程序后，光影包的手部着色器整条替换
  `scope_text.fsh`，真正干活的是注入进光影着色器的 `tacz_ScopeMaskMode` 分支，
  而它的开关值由 `IrisScopeMaskState#resolveMode` **按管线 location 查表**给出。
  那张表只登记了镜身/火光（mode 1）与准星（mode 2），`scope_text_clipped`
  漏登 —— 镜内文字是后来才加的管线，当时注释还写着「光影下掩码整体禁用、
  走不到这里」，而那是 Iris 桥落地**之前**的旧政策。现在 `scope_text_clipped`
  登记为 mode 2（与准星同侧：discard 镜外），并修正那两处过时注释。
- **光影下镜内文字被画成黑块**：与上面同一条管线、同一处 assign 的第二个后果。
  注入分支只做 `discard`、不接管着色，而文字用的是 **TEXT 顶点格式**
  （`POSITION_TEX_LIGHTMAP_COLOR`，没有 Normal），光影包按实体格式取法线与
  lightmap，语义对不上；我们 fsh 里那句 `color.a < 0.1 → discard` 也不执行，
  于是每个字形是一整块实心方块。修法：光影下文字**根本不进 Iris 管线**，
  延后到 `LevelRenderer#render` 之后、与遮光环共用最终覆盖层重画，并改用
  `pipeline/scope_text_final`（配方相同，但**不 assign 给 Iris**，因此由我们
  自己的着色器执行）。无光影路径逐字不变。
- **开镜渐开超过目镜（MARK5 / `scope_mk5hd` 等）**：掩码凸包的离群阈值在
  2026-08-27 改用斜率空间时**量级换算错了**。`NDC = P × slope`，70° FOV / 16:9
  下 `P00≈0.80`、`P11≈1.43`，屏幕边缘的斜率只有 0.7~1.25，而阈值取了 16.0，
  等价 `|NDC| ≈ 13~23` —— 比姊妹仓 26.2 的 `NDC_SANITY_LIMIT = 2.0` 松 6~11 倍
  （变焦会放大 P，差得更多）。这一段多出来的点撑大凸包，掩码于是大于真实通光
  孔径，开镜渐开长满的那一下就越过目镜 —— 且只有本仓有。现在：绝对阈值
  16.0 → 3.0（屏幕内的目镜顶点 NDC ≤ 1，永远到不了这个上限，只挡伪影不伤孔径），
  并新增与投影无关的自适应剔除（相对中位数半径 ×5、相对中位数深度 ×0.25）；
  剔除到不足 3 点则回退逐立方体描摹。
- **光影下开镜，目镜遮光环被镜内画中画的合成整片盖掉（对着光时表现为「遮光环变
  半透明」）**：光影路径的合成跑在 `LevelRenderer#render` 之后 —— Iris 把整个手部
  pass 搬进了那里 —— 也就是**画在手持之后**，于是把案例⑨ 救回来的物理目镜框
  （`ocular_ring`）重新盖掉；无光影时合成在阶段边界、画在手持之前，所以只有光影
  路径有这个问题。机制随 1.21.11 邻链 `2710c7c` 移植（排队 → 合成之后用「无掩码
  + 无雾」的原版 entity 管线重画），并按 26.2 改了三处（不自建
  `FeatureRenderDispatcher`、不调 `SubmitNodeStorage#endFrame`、刷新点不是 Iris 的
  `finalizeLevelRendering`）。**本机编译 + 实机 PASS（用户 2026-08-30 复测）** —— 对着光源开镜，遮光环恢复为不透明黑环，位置与大小均正确。见
  `docs/records/SCOPE_RING_IRIS_OVERLAY_20260830.md`。

### 可选兼容

- 重钉 Cloth Config、PAL、Controllable、Shoulder Surfing、JEI、REI、Architectury 的 26.2
  artifact。
- Carry On 对齐 2.11 的 `ItemStackTemplate#create()` 渲染路径。
- First-person Model / Not Enough Animations 只有反射 handoff 预留；核验日没有 NeoForge
  26.2 发布文件，不作为可安装兼容宣传。
- Punchy!：持有带模型的 TACZ/LR viewmodel 时走其官方 blacklist 让出路径，取消独立手臂
  与 walk/sprint/camera-lag 叠层；普通物品仍由 Punchy 控制。未实机。
- ImmediatelyFast hook 为明确 no-op；Accelerated Rendering 强制关闭；Aperture 未硬依赖接入。

### 移除

- 删除无引用的 `GunPackProgressScreen`。
- 删除旧 `IItemHandler` family 使用。
- 删除 raw-depth scope 状态机、GL encoder mixin、旧 shader 与 private `RenderType` 构造器 AT。

### 验证

- 用户对 **LR 合入前** 的 26.2 核心候选报告 JDK 25 build 与专服/多人 L0-L3 PASS；
  冻结记录：`docs/records/SERVER_TEST_20260821_262_R1.md`。
- 26.1.2 R1 的 LR 层已有用户单机与专服 PASS；该结果只作为源基线，不外推到 26.2。
- NeoForge Vulkan 需在 `config/fml.toml` 设置 `earlyWindowControl=false` 绕过仍开放的
  NeoForge#3230 ELS 问题；关闭后用户报告 Vulkan 启动 PASS。
- 当前 LR-integrated R1 只完成源码/API 静态前滚，尚无 JDK 25 生产构建或实机 PASS。
- 内置 Mesh Loader 第 1 步（第一人称手部 GPU 烘焙）：维护者 2026-08-31 实机复测
  `docs/MESH_LOADER.md` §5.2 第 8–12 条**全部通过**。
- 内置 Mesh Loader 第 2 步（世界语境 GPU 烘焙）：维护者 2026-09-01 报告**实机
  PASS**（未逐条回报 §5.4 九项矩阵 —— 若要作为发版依据需补齐逐条结果）。
- 镜内画中画（Scope PIP）**全条线仍只有源码级同步 + CI 编译，无实机结论**（默认
  关闭，关闭时运行路径与合入前逐位等价）；镜内裁手 / 镜内文字在姊妹侧已 PASS，
  本仓仍未实机。
- 官方 0.4.3 调查、留给下一轮（本轮不做）：
  - TACZ 第三人称枪口锁定：官方 LR 自己的 player_animator 旋转层会给所有玩家手臂加 pitch；
    本仓没有这套层。TACZ PAL 的 `PalRotationAdjustment` 已对 `is3rdFixedHand` 跳过手臂，
    官方那条「枪口被锁」的病根这里不存在。下一轮只有在接入 LR 旋转层时才需要复做豁免。
  - 近战第三人称 player_animator：官方是独立 upper/lower/rotation 层 + display 的
    `third_person_animation` + 攻击/idle 监听，体积大、要内容包动画、可能和 TACZ PAL
    抢层。本轮只读完源码，不接入。

### 发布前仍需完成

- 当前 LR-integrated R1 jar 的 clean build、L0 与 Mod List/`Done` 复核；
- LR 单机与生产专服专项（同步、实体 tracking、冷却、近战、烟雾/闪光）；
- L2.5 第三方枪包及 LR 内容包明确确认；
- OpenGL / Iris / Vulkan 完整 GPU scope-mask 矩阵；
- 可选 Mod 逐项用户结果；
- metadata、license、source tag 与 source archive 最终一致性检查。
- 内置 Mesh Loader 第 2 步的 §5.4 九项矩阵逐条回报（`MeshGpuWorld` 默认开，
  这一项是 R2 唯一默认生效的新 GPU 面）。
- 内置 Mesh Loader：GPU 烘焙的帧率收益数字（至少一组「多人满屏高模枪」开/关对比）。
- Scope PIP / 镜内裁手 / 镜内文字的实机矩阵（当前默认关或仅在姊妹侧 PASS）。

R2 已随 26.2 线发布流程发布（2026-09-01）。R2 之后的增量（string 库热修、
创造栏搜索、死处理器接线、mesh 裁剪时序、两笔同步）已并入上方的 R3 条目。
发布纪律不变：**未收到项目发起人明确发布命令时，不 merge、不打 tag、不创建
Release、不上传 jar。**
