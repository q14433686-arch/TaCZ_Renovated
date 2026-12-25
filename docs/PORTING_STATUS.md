# 26.4.1 版本线当前状态（NeoForge）

当前源码版本：**1.2.0+neoforge.26.4.1.R1**（**2026-12-25 首发 / 2026-12-26 主仓重发**，tag `26.4.1的mod文件_1.2.0_R1`，主仓 `TaCZ_Renovated` 的 `26.4.1` 分支，Minecraft `26.4.1` + NeoForge `26.4.1.5-beta`）。

- **继承关系**：代码与资源直接继承自玩家实机验证通过的 26.4 R1（`1.2.0+neoforge.26.4.R1`），仅升级 Minecraft/NeoForge 版本 pin、枪包转换目标（`TARGET` 与 `target_minecraft` → `26.4.1`）与默认枪包 `minecraft` 依赖（`[26.4.1]`）；`OVERLAY` 保持 `compat_26_4`。
- **验证状态（如实）**：本地静态门禁（`--strict`、方块守卫 4 脚本、热成像 UI 测试）通过；正式构建/JUnit/隔离契约由 GitHub Actions 与本仓 release 门禁执行。**26.4.1 NeoForge 客户端实机、光影与专服 L0–L3 矩阵尚未实测**（本机 26.4.1 实例均为 Fabric，不能加载 NeoForge jar）。
- **详细清单**：发布验证范围见 [`publish/RELEASE_NOTES.md`](publish/RELEASE_NOTES.md)；26.4.1 升级核对与独有坑见 [`records/PITFALLS_26_4_1_20261225.md`](records/PITFALLS_26_4_1_20261225.md)。

> 以下为 **26.4 线（`1.2.0+neoforge.26.4.R1`）** 的历史移植与验证记录存档（保留备查；其中“当前源码版本”指 26.4 线的版本，26.4.1 的当前版本以本节顶部为准）。

---

# 移植状态

目标版本：Minecraft **26.4** + NeoForge **26.4.0.34-beta**（beta 钉选）。
当前源码版本：**1.2.0+neoforge.26.4.R1**（**2026-12-25 首发 / 2026-12-26 主仓重发**，tag `26.4的mod文件_1.2.0_R1`，主仓 `TaCZ_Renovated` 的 `26.4` 分支）。

发版状态更新：CI `build`/`compile-check`/`consistency` 全绿（JUnit 144/144、隔离契约全过）；玩家已在 26.4 + NeoForge 26.4.0.34-beta + Complementary Shaders 下实机确认命令崩溃修复、热成像与瞄具特效、枪口火光与植物模型受光最终版修复。未测边界（专服 L0–L3 完整矩阵、可选模组矩阵等）见发布说明 [`publish/RELEASE_NOTES.md`](publish/RELEASE_NOTES.md)；本线独有坑已归档 [`records/PITFALLS_26_4_20261225.md`](records/PITFALLS_26_4_20261225.md)。
上一条线（26.3 候选 `1.2.0+neoforge.26.3.R1`）的记录保留在下文，仅供历史参考。

**2026-12-22 26.4 移植候选**：完整计划、已完成项、MISSING 13 个文件的逐项结论及未验证清单见
[`investigations/WP264_0_PORT_PLAN_20261222.md`](investigations/WP264_0_PORT_PLAN_20261222.md)；
API 证据见 [`records/NEOFORGE_264_API_EVIDENCE_20261222.md`](records/NEOFORGE_264_API_EVIDENCE_20261222.md)。
要点：
- 客户端注册全部改为 26.4 方式（`DeferredClientRegister` / `RegisterEvent`），旧事件已移除。
- Fabric 残留与 `renderpearl` 渲染管线包路径已迁移；三处合并残留（`ScopeBodyRenderTypes`、
  `ScopeThermalMaterial`、`ScopeTextRenderTypes`）已修复。
- 静态检查（括号平衡、重复成员）通过；**2026-12-25 接续**：本地 JDK 25 + Gradle 9.2.1
  `clean build` 通过，正式 JUnit **143/143**（0 跳过），隔离套件全部通过，归档 jar 审计通过。
- 26.4 API 隔离夹具已补齐（`RenderPipeline` 迁至 blaze3d、`RenderPipelines`/`RenderPassLayouts`/
  `TextureHandle`/`OIT` 新形状）；`GunPackInvalidPathTest` 的目录大小写用例改为在 Windows
  不区分大小写文件系统上跳过大小写碰撞项；LR 资产账本路径改用 POSIX 形式，Windows 本地
  审计也可通过。
- Iris/瞄具保留本线 26.3 的 `IrisWorldPhase` 动态 phase 方案与 `hand || clipped` 共享管线键，
  删除合并残留但未使用的 world 孪生管线字段；与姊妹 26.4 的 `PinnedPass` 固定分流是**有意
  差异**，不能仅凭隔离测试称等价；真实 Iris 1.11/1.12 与 GPU 仍需实机验证。
- CI 工作流已适配 26.4：`build.yml` / `compile-check.yml` 触发分支加入 `26.4` 且产物名改 26.4；
  `consistency.yml` 的 26.3+ 静态守卫在 26.4 上照常运行；`release.yml` 接受 26.4 标签。
- 本地无 GPU/实机验证：专服 L0–L3、GPU、多人联机、闪光盾箭矢格挡、屏幕关闭按键回放、
  Cloth 配置保存、选择/条件物品模型时序均**未验证**；CI 以推送后的 GitHub Actions 为准。
- **2026-12-25 实机日志修复**：玩家 26.4 客户端打开世界时触发
  `CommandBox.convertNodePermissionCheck` 拒绝 `RootCommand` lambda 谓词崩溃；已改为
  `Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_MODERATOR))`，
  新增 `RootCommandRequirementTest`（含 `SuggestionBox.fromFullTree` 回归，正式套件 144 项）。
  同时修复 Iris 1.12.5+mc26.4 的 `IrisPipelines.getPipeline` 描述符（改为 blaze3d
  `RenderPipeline`）和 `IrisWorldPhaseMixin` 注入目标，三处 world hook 的签名闸门对真实 Iris
  jar 返回 true；是否真正解决开世界与光影问题仍以玩家下一轮实机日志为准。
- **2026-12-25 实机光照后续**：补移 1.21.11 `5c75d775` 的剪枝植物全亮叠加，并修正其与原植物
  的固定错位——`ModelBlockRenderer.tesselateBlock` 会把 `BlockState.getOffset(pos)` 的随机
  位置偏移加到模型上，叠加层现在复用同一 `Vec3`（提取中心/裁剪与提交平移均计入）。剪枝草、
  树苗、花等非实心 `RenderShape.MODEL` 方块走该路径；光影与非光影相同。`ScopeThermalExperimentalDepthCompensation`
  默认改为开启（Cloth 配置界面/语言同步），历史配置里的 `false` 仍需手动改掉或删去该行。
  正式 JUnit 144 项、隔离光照 35 项与 jar 审计通过；游戏内对齐仍待玩家实测（1.21.11 线同源
  缺陷已回移至其 R2 版）。
- **2026-12-25 实机光照第五轮**：玩家反馈对齐后仍出现「前后调换的重合」——根因是模型叠加
  复用 `withCull(false)` 的 `SURFACE` 管线，cross 模型的每个平面含正反两面，关闭背面剔除后
  镜像背面纹理叠在正面上形成双曝光。新增 `FlashMaterials.surfaceModel`（`withCull(true)`，
  OIT 阶段同步），`SurfaceLights` 的剪枝模型批次改走该管线；地形贴花仍用双面 `surface`。
  隔离测试断言模型提交类型为 `surface_model`；完整构建与隔离套件通过，待实机复核。


**2026-12-03 测试物品清理**：当前源码移除了 9 个内置 LR 测试物品的定义、配方和
创造栏后备项，保留正式内容，未改变第三方数据包加载逻辑；自带同一 ID 的外部包仍可能
让它们显示。旧世界已有的测试堆栈没有自动迁移，缺少相应索引时名称、外观及功能可能
改变或失效；升级前请备份并先在旧版换成正式物品。受影响的 ID 均属 `lrtactical`：
`test_grenade`、`test_sticky_grenade`、`test_smoke_grenade`、`test_gas_grenade`、
`test_splash_grenade`、`test_flashbang`、`test_c4`、`test_medkit` 和 `test_knife`。
工作台资源检查 10 项、合成 jar 审计 21 项通过；本地资源安装态和撤回副本各有
660 项隔离 JUnit 通过、另 5 项既有 XFAIL，撤回副本另有 1 项静态检查跳过。这些是
静态/替身验证；完整构建及实际 jar 审计须以当前提交的 CI 为准，游戏内创造栏和
旧存档升级仍需验证。

**2026-12-03 姊妹新快照候选**：对照 `31ebae52..1e7d2fa5` 后，在选择性阶段基础上
继续接入 LR 的盾牌、近战、效果、输入、声音、粒子、网络及独立原作资源。当前仍是
**未完成的源码候选**：全量差异、API 与游戏验收均未完成。资源保留 ARR 及非正式
非商业意见的限制，见 [NOTICE](../LICENSES/LRTactical-Assets.NOTICE.md)。
[后续记录](records/SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md)列出隔离测试、
盾牌事件边界和仍未生效的爆炸倍率；[选择性阶段记录](records/SISTER_263_UPDATE_1E7D2FA_20261203.md)
仅反映当时结果。本地 Gradle 下载失败；`a95baec` 的 build、compile-check、consistency
三项 CI 均通过，正式 JUnit **192/192**，独立隔离任务和 CI 内实际 jar 审计通过。
此前 `95324db` 与 `d0afcc0` 的完整 Gradle 任务虽通过，独立隔离任务却因 Maven HTTP 429
导致 build workflow 失败；现由 workflow 显式选用固定提交的第三方 GitHub 镜像并逐 jar
校验摘要。本地安装态及撤回副本各 660 项隔离测试通过、另 5 项既有 XFAIL；CI 构件未独立
下载。真实 Mixin 命中、客户端、GPU、PAL、枪包、专服及双客户端均未验证，不得把测试绿色
等同于全量移植或许可验收。

**热像实验后续**：姊妹深度补偿现有默认关闭的手动选项；开启可能改善缺面，也可能
显示遮挡物后的热源。现有合成反例仍在，真实游戏/GPU 未验，不视为热像已修复；
关闭时旧 GL 偏移路径仍保留。配置及证据见[实验记录](records/THERMAL_EXPERIMENT_OPT_IN_20261203.md)。

**2026-12-03 生产差异后续**：修补 LR 重载/连接、mesh 纹理重载、REI 配方位置与
转换条件，恢复可选 Controllable 源码桥；同步数据现改为实体 attachment，接入显式
存档键及有限旧数据导入；为此前没有调用点的枪包战利品注入接入 NeoForge modifier。
旧档迁移并非完整跨加载器转换，未知键可能丢失；详见
[后续记录](records/SISTER_263_AUDIT_FOLLOWUP_20261203.md)。此前该快照的本地隔离默认 490 项通过，
显式启用自编 Gson 的 converter 替身后 498 项通过，另有 5 个既有 XFAIL；当前数量见后续记录。
`57817a2` 的 CI build/compile/consistency 成功，正式 JUnit 154/154、jar 内容核对通过；
客户端旧连接防护仍以替身测试为主，真实战利品、存档/事件、多人和 GPU 仍需核验。

**2026-12-03 Iris 1.12 早期跟进**：已对照姊妹 `31ebae52`，接入 hand singleton、
thermal 裸 GL 防护、scope target 生命周期、WorldShader 掩码桥和自有 HAND 管线的实际
pass 选择候选。已知材质提前登记、失败退避并检查注入目标形状；当时的隔离套件为
**270 通过 + 5 个已知 XFAIL**，当前数量见上方后续记录。这是替身及源码级验证，热成像仍未修，开镜/开火
可能仍崩溃或裁切失效；真实 Iris、NeoForge 发行 ABI、GPU 与资源生命周期均未实测。
**这不是 Iris 1.12/Vulkan 支持通过或发布**。代码提交 `a6e5784` 的完整构建（含隔离
测试及 jar 内容核对）、编译与一致性 CI 通过；来源、验证边界和待验矩阵见[后续记录](records/SISTER_IRIS_112_FOLLOWUP_20261203.md)。

以下为此前同步和历史 CI 证据：在 NeoForge 26.3 R1-hotfix3 基线上同步 Refabricated 26.3 `820a1065` 的 1.2.0 游戏
语义和默认枪包。沙箱 `./gradlew test` 因 Gradle 9.2.1 下载 SSL EOF 中断；
GitHub Actions 对提交 `e72b7f0` 的 `compileJava` 已通过；`3f98706` 的完整 build
在 NeoForge JUnit 启动时因进度触发器晚于注册表冻结而失败。注册事件与官方临时测试
服务器接入后，[`596596b` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47140567098)
的注册表及 15 项 ItemStack 测试通过，正式 JUnit 107 项中仍有 4 项 Molang 构造器
查找失败。为动态类保留独立包后，[`df0f1df` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47145916309)
完整 Gradle build 成功，正式 JUnit **108/108**、0 跳过；CI 对生成 jar 的元数据、mixin、
4,176 个默认包文件、许可证和嵌入依赖内容核对通过。沙箱无法访问 artifact 下载 CDN，
上述检查在 CI 上传前执行，[同步记录](records/SISTER_SYNC_120_263_20261203.md)的 SHA-256
对应此旧构建，不是下述枪包修正构件。旧运行因日志管道错误曾误报 build 步骤成功并上传 jar，
**不要使用该[旧 artifact](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47135552222)**。
2026-12-03 此前同步候选工作树的替身隔离套件为 **190 项 JUnit 通过，另有 5 项合成重入 XFAIL**；
默认退出 0 只表示这些反例按预期重现，严格已知问题模式退出 2。隔离及静态验证不替代
Gradle 或游戏集成；详见[测试说明](../tests/isolated/README.md)。该历史记录撰写时后续
候选尚未构建；本轮代码提交的 CI 和当前未验项目以本文顶部及[后续记录](records/SISTER_IRIS_112_FOLLOWUP_20261203.md)为准。
用户日志中的进世界异常已定位到枪包的非法配方路径；新增跳过非法路径/namespace 的保护与回归测试。
[`1cdf554` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47155627278) 完整构建、
正式 JUnit **116/116**（含新增资源路径测试 8/8）及 jar 内容核对通过；用户实例仍待验证。
跳过的资源仍不可用，新 artifact 的 SHA-256 和测试边界见[排查记录](records/GUNPACK_INVALID_PATH_20261203.md)。
验证范围、外部 API 证据及其他剩余风险见 [1.2.0 同步记录](records/SISTER_SYNC_120_263_20261203.md)。

以下 26.3 工作包和日期记录是历史源码/当时验证状态，不自动适用于 1.2.0 候选。

> 最后更新：2026-12-03。本文只记录诚实状态；README 不作为逐包进度日志。

## 26.3 工作包（当前线）

> 移植依据：姊妹仓 26.3 分支的
> [`docs/lineage/PORT_GUIDE_26_3_FOR_RENOVATED_NEOFORGE_20260921.md`](lineage/PORT_GUIDE_26_3_FOR_RENOVATED_NEOFORGE_20260921.md)
> （已快照入仓）。执行计划见
> [`docs/investigations/WP263_0_PORT_PLAN_20260921.md`](investigations/WP263_0_PORT_PLAN_20260921.md)。
> **下表「已落地」= 源码已移植 + 静态核对；除另行标注外，实机状态 = 未实测。**

| 工作包 | 已落地 | 尚缺验收（除另行标注外未实测） |
|---|---|---|
| WP-263-0 计划与证据 | 依赖矩阵 / API 核验表 / 七阶段执行序（WP263_0_PORT_PLAN） | — |
| WP-263-1 依赖与包迁移 | NF 26.3.0.51-beta（2026-10-05 重钉）/ JEI 31.0.0.5 / Cloth 26.3.159 钉选；renderpearl 包迁移全量 | **CI 编译绿已达成**（compile-check / build / consistency 三工作流，2026-09-21，`a4a30bd`）；实机验收未做 |
| WP-263-2 渲染重构 | pass 归属倒置（§2.4）、第一人称拆分（§2.3）、投影 accessor（§2.5）、shader 方言（§2.6）、管线预热（§2.7） | 八朝向跟手 / 开镜掩码 / PIP / 水下雾 |
| WP-263-3 高模 | PolyMeshGpuRenderer 26.3 化（externalPass / ExecuteInfo / 强制重绑） | 无光影 + 光影高模全矩阵 |
| WP-263-4 Iris | mode 标记采样器判别、setupDraw/空形参注入、FrontendRenderPass 配对 | 光影下裁剪 / 首次开镜不崩 |
| WP-263-5 数据与同步 | 战利品表 schema + 迁移层、配方 codec 延迟解析、sendRecipes、RecipeViewerReloadBridge、枪包 lang 保底（GunPackLangCompat，同步自姊妹仓 f52dab8e；**实机 PASS** 2026-09-30，`dc9e4b0`）；2026-10-27 增加多方块掉落、异常配方服务端/网络校验、旧客户端 JSON 过滤、Carry On 顺序静态门禁 | 工作台两半/创造模式/异常枪包配方/Carry On 实机回归；旧枪包进存档 / 专服 JEI |
| WP-263-6 兼容门面 | REI 26.3.823 + Architectury 22.0.3 / SSR 26.3-5.2.0+neoforge 已恢复参编；Controllable `0.26.2+26.3` NeoForge 已恢复可选源码桥，官方发行 jar 编译与实际手柄兼容性仍须验证 | REI 类别/查询/配方显示、SSR 准星与 adaptive aim、Controllable 绑定/冲突/震动实机验证 |
| WP-263-7 发布准备 | 2026-10-27 候选版本号 / README / CHANGELOG、版本一致性检查与静态门禁已更新并通过 | 当前候选构建、实机验收 + 发布闸门（RELEASE_CHECKLIST） |

### 26.3 后续修复（移植指南与姊妹仓之外）

| 修复 | 内容 | 验证状态 |
|---|---|---|
| 工作台/雕像/标靶（2026-10-27，R1-hotfix3） | 工作台 companion 由邻接更新移除，B 型创造模式无掉落清除 FOOT 根半边；雕像用 `preRemoveSideEffects` 掉落持枪并调用 NeoForge 父类持久化；标靶迁移旧主人标签、异步解析 `ResolvableProfile`，方块与矿车皮肤改走 26.3 `PlayerSkinRenderCache`；补 loot/persistence 静态门禁。对照 1.21.11 TaCZ commit `c3dd0785` 与 Refabricated 26.3 `13d3fff1`；取舍与证据见 [同步记录](records/SISTER_SYNC_263_20261027.md)。 | 两个 Python 静态门禁与 6 个变异用例（另含基线自检）PASS；版本检查 PASS；当前无 Java/Gradle，未编译；**工作台、Carry On、雕像、旧档迁移、皮肤均待实机验收** |
| 异常配方 / Carry On（2026-10-27，同一未发布候选） | 跟进 1.21.11 `581daaa`：原子拒绝空/缺材料列表、null 材料项和 null 结果；过滤服务端网络缓存，并在旧服务器客户端接收端、菜单/GUI/API/JEI/REI 重复校验；Carry On 在距离/通用条件后才解析根半边，匹配校验并拒绝孤立 companion。证据与版本取舍见 [后续同步记录](records/SISTER_SYNC_12111_FOLLOWUP_20261027.md)。 | 三个 Python 静态门禁和 16 项回归脚本（基线 + 15 个变异）PASS；无 Java/Gradle，未编译；**异常枪包数据、Carry On 2.12.0 注入、reach/权限及孤立半边流程均未实机验收** |
| 弹孔朝向（2026-09-30） | `BulletHoleParticle#extract` 四元数改为 `getRotation(d)·Rx(-90°)·Rz(180°)`：1.21.1 原四边形躺 XZ 平面（+Y 为法线）而 26.x vanilla 顶点管线固定 XY 平面（+Z 为法线），旧写法六面法线全错（墙面→水平朝下、地面→竖直朝南、天花板→竖直朝北）。姊妹仓 26.3 线同病未修。 | 数值验证六面；**实机待验**（打六个面确认弹孔贴面） |
| 配方同步断连（2026-09-30，姊妹 c7160480） | `GunSmithTableSerializer#encode` 只编码已解析非空材料 + id/result/group 兜底 + `init()` 异常隔离；`RecipeCompat#normalizeLegacyIngredient` 展开数组内嵌 `#tag`、过滤未安装模组物品。防多枪包进档 `EncoderException` 踢人。 | CI 编译绿；**实机待验**（多枪包进档不断连） |
| REI / SSR 兼容恢复（2026-09-30，姊妹 abfaeffd / 146aa42e） | REI 26.3.823 + Architectury 22.0.3、SSR 26.3-5.2.0+neoforge 钉选并恢复 IMPL 参编；Cloth 26.3.159。 | CI 编译绿；**实机待验**（REI 显示 / SSR 准星与 adaptive aim） |
| NeoForge .51 运行时兼容（2026-10-05，维护者 RawOutput.log） | `ModConfig.Type` COMMON→LOCAL、SERVER→SYNCED（FML 12.0.8 移除旧枚举，进游戏即崩），显式保留 tacz-common/server.toml 文件名；VoxyCompatMixinPlugin 改 LoadingModList 探测（修 mixin 期 NPE）；mods.toml 加 neoforge `[26.3.0.51-beta,)` 门槛；neo_version 重钉 .51。 | CI 编译绿；**实机待验**（进游戏 + 老配置文件被读取） |


## 26.2 工作包（26.3 移植的历史母本档案）

| 工作包 | 已落地 | 尚缺验收 |
|---|---|---|
| WP-262-0 transfer 卫生 | `IItemHandler` for-removal 调用迁到 `ResourceHandler<ItemResource>`；删除死屏幕 | R1 最终 compile warning 复核 |
| WP-262-1 构建骨架 | MC 26.2 / NF 26.2.0.64 / Java 25 | LR-integrated R1 clean build / L0 / L1 |
| WP-262-2 非渲染 | Gui/HUD/AT；R1 network/getName 回流；LR payload/reload/dedicated 接线 | 当前 HEAD L2/L3/L2.5 |
| WP-262-3 渲染 | stage-boundary ocular mask、Feature/PiP/Gizmo/hand API、Iris bridge | OpenGL/Iris/Vulkan 完整 GPU 矩阵 |
| WP-262-4 可选兼容 | 26.2 坐标重钉、Carry On 2.11、FPM/NEA dormant bridge、Punchy 让出 mixin、矩阵文档 | `COMPATIBILITY.md` 全部游戏内项目 |
| WP-262-LR | 26.1.2 R1 的 109 Java LR 层、资源、四处接线；粒子/药效/mixin/item-model 对齐 26.2 | LR 单机、专服、多人、内容包专项 |
| WP-262-5 发布准备 | README/CHANGELOG/LICENSES/状态文档 | **发布 jar 与源码包被上述构建/实测闸门阻塞** |

基础证据：`docs/investigations/WP262_0_EVIDENCE.md` 至 `docs/investigations/WP262_5_EVIDENCE.md`。LR 前滚证据：
`docs/records/LR_R1_SYNC_26_2_20260822.md`。

## 历史 PASS 的适用范围

用户曾对 LR 合入前的 26.2 核心候选报告 build、L0-L3 **PASS**；冻结回执：
`docs/records/SERVER_TEST_20260821_262_R1.md`。该结果属于历史 26.2 artifact，不能代表
26.3，更不能代表本轮增加的工作台、雕像、档案迁移与皮肤代码。

26.1.2 R1 尖端 `6020a5cf1dd02c356f797557f6323b0d430b75e1` 的 LR 层已有用户单机与
专服 PASS。它是历史稳定源基线，不是 26.3 实测结果。

## 版本基线

- **26.3 1.2.0 R1（当前源码候选，未发布）**：同步 1.2.0 游戏功能与枪包；代码提交 `a6e5784` 的 CI 构建、编译和一致性检查通过；全部实机矩阵待验。

- **26.3 R1-hotfix3（本轮直接基线，未发布）**：在 26.3 R1 全量移植基础上，追加 2026-10-27
  工作台/雕像/标靶修复，以及后续异常配方 / Carry On 修复与静态门禁；静态检查 PASS，当前修改尚未编译或实机验收。
- **26.2 R3-hotfix2（26.3 移植的直接母本，未发布）**：R3-hotfix + 第一人称手部错位修复
  （中和 vanilla 1.21.9+ 手臂 `zRot=±0.1`，同步自 Fabric 1.21.11 线 `61ab4a0`）；
  不作为当前工作树版本。
- **26.2 R3-hotfix（2026-09-09 发布）**：R3 + Iris scope-mask Fix-A / JEI·REI 枪匠台配方与
  Ammo Query / 移交单可见 bug 四项。
- **26.2 R3（2026-09-07 发布）**：R2 + string 库热修 / 创造搜索 / 死处理器接线 / mesh 裁剪时序；从完整 26.1.2 R1 前滚，不是重写。
- **26.1.2 R1（历史完整功能基线）**：LAN、真实专服、枪包及 LR 单机/专服专项实测通过；
  其 PASS 不能自动继承为 26.3 PASS。
- **Beta-1 / b9de5e0 / r1–r30**：历史或不含 LR 的中间基线，不再作为完整起点。

## 当前明确边界

即使按维护者决定把本候选合入 `26.3`，**源码合并也不等于发布、实机验收通过或
许可已确认**。公开仓库合并本身可能涉及分发；默认包四份 Lua 的许可范围与授权仍待
核验，不能以合并或测试绿灯消除该风险。其他三线的具体建议、固定基线和各自未完成的
验证矩阵见[移植交接](handoff/BACKPORT_120_FROM_263_20261203.md)。

### 本轮非热成像候选

- 默认枪包相对姊妹 `820a1065` 的 4,176 文件中 4,172 相同、4 个 Lua 不同。新候选处理了
  隔离状态中 M870/Taurus 缩容、xmag 已占枪膛、旧 M870 零扣弹、时间参数和 infinite
  查询问题；普通换弹无限备弹不扣弹，生存重生仍按姊妹语义扣弹。客户端动画无限备弹判断
  也已作候选调整；默认 Taurus infinite 为 false，未声称用户实机复现。
- **5 个未解决的合成 XFAIL**：弹源扣弹期间销毁枪栈或把 `int` 弹量填满且拒退；普通
  与重生 FUEL 扣燃料时容量变零；绕过常规入口的 INVENTORY 直接收尾在扣弹时缩容。
  常规客户端/服务端入口拒绝 INVENTORY 换弹；这些反例不是普通游戏实测，也不能证明
  任意第三方弹源安全。已扣弹保留在枪上时可能暂时超容量。
- 世界光照与展示柜已有 extract→submit 源码候选及 30 项替身契约；PIP 可能先消费未受
  闪光影响的节点，失效不能撤销已提交的普通实体节点。粒子 emitter、locator/动画事件和
  原生烟雾仍有 submit 阶段世界读取或晚期产生问题，不能简单将它们提前；实机时序未验证。
- `gunpack_info.json` 将默认包标注为 `CC BY-NC-ND 4.0`；本轮四份 Lua 已修改。
  许可证是否覆盖这些脚本及修改后分发的授权须人工核验，不能从测试通过推断合规。

### 图形后端

- **热成像已知问题（未验修复）**：用户报告 Complementary Reimagined r5.9.3 下史莱姆正面发暗，经典与 PIP 均受影响。旧候选因遮挡和同 ID 合批风险已撤回；后续另加默认关闭的姊妹补偿实验选项，存在独立的合成遮挡反例。真实游戏与 OpenGL/Vulkan 遮挡安全未验；详见[旧调查](investigations/THERMAL_IRIS_SLIME_20261203.md)与[新实验记录](records/THERMAL_EXPERIMENT_OPT_IN_20261203.md)。
- OpenGL ocular mask：stage-boundary target / body-reticle-viewmodel clip 已接入，**未 GPU 实测**。
- OpenGL + Iris 1.11.2：per-draw uniform bridge 已接入；2026-09-09 以
  `ShaderCreator#link` 内 fragment `createShader` 的 `@ModifyArgs` 取代旧的全程序/
  跨方法桥，默认 `HAND_ONLY`，另有 `ALL` / `OFF` 对照与 per-program sampler-unit
  安全层。用户 2026-08-26 的「高倍目镜未裁」是旧实现的历史反馈，不能用来判定
  Fix-A；JDK 25 CI `compileJava` + full build 已通过，仍待实机三档矩阵。见
  `docs/records/REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md`。
- 开镜视角滞后：给 `xBob` 乘瞄准系数被用户与姊妹仓两边否决，已回到官方未缩放
  `* 0.1`。高倍/组合镜症状仍在。同一审计文档。
- Vulkan：设置 `config/fml.toml: earlyWindowControl=false` 后用户启动 **PASS**；低倍准星
  mask 报告 FAIL，已拆分 reticle/body mask 状态修复，当前 HEAD 待复测。
- 其他 shader replacement / Aperture：没有已核 bridge 时未掩码回退。

### LRTactical 内置层

已落地：

- throwable / melee / detonator / consumable；
- explode / sticky / smoke / stun / effect-cloud；
- LR index/data/recipe/filter/Lua、`lr2` payload、登录/重载同步（与旧 `lr1` 不兼容）；
- tooltip、使用进度 HUD、分类冷却、耳鸣与动态物品/实体渲染；
- 26.2 `SimpleParticleType`、即时药效、item model、GuiGraphicsExtractor/SoundEngine mixin
  与 `Player#canCriticalAttack` AT 适配。

后续候选加入 `flash_shield` 和原作 ARR 资源；源码、实际 jar、26.3 客户端与专服尚待验证。
资源条件见 [NOTICE](../LICENSES/LRTactical-Assets.NOTICE.md)，不能推定已获得所有作者正式授权。

### 可选 Mod

所有发布文件、source commit、pin 与未实测标记见根目录
[`COMPATIBILITY.md`](../COMPATIBILITY.md)。本候选的可选兼容项仍需按 26.3 逐行实测，当前没有任何 Carry On 或皮肤相关兼容项被标记为用户 PASS。

## 发布阻塞项

在以下项目全部完成前，不得发布当前 `1.2.0 R1` 候选或声称移植完成：

1. 当前 26.3 候选：JDK 25 clean build、L0、Mod List 与 `Done`；
2. 当前 artifact：L2 生产专服、L3 双客户端与 L2.5 枪包专项；
3. LR 专项：单机/专服的同步、tracking、冷却、近战、投掷、烟雾/闪光及 LR 内容包；
4. 客户端：无可选 Mod 的完整枪械/资源回归；
5. GPU：OpenGL、Iris、Vulkan scope-mask 矩阵；
6. `COMPATIBILITY.md` 可安装项目逐行用户实测或继续明确“未实测”；
7. 发布 jar 的 metadata/license 与对应源码 tag/归档一致性最终复核；
8. 完成尚缺的粒子/烟雾 extract → submit 重构，并在真实客户端验证现有光照提取候选的
   surface/实体共享、PIP/shadow 排除、首帧和 hand anchor 时序；详见[同步记录](records/SISTER_SYNC_120_263_20261203.md)；
9. 判断五个合成重入 XFAIL 的可达性与处理策略，在真实弹源、配件、默认/自定义枪包及
   游戏 tick/动画下复测；范围见[测试说明](../tests/isolated/README.md)；
10. 单独核验默认包许可声明对四份修改后 Lua 的适用范围及分发授权，不以测试代替许可审查。
