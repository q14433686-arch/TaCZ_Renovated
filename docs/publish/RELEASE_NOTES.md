**环境：Minecraft 26.4 · NeoForge 26.4.0.x-beta（开发基线 26.4.0.34-beta）· Java 25 · 无必装前置 · 具体支持范围以当前发布文件的兼容性标签为准**

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 问题请报本仓库 Issues，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.26.4.R1`（内容基线 **1.2.0**，NeoForge 平台标识与 MC 版本在 `+` build metadata 段）
- **发布 tag**：`26.4的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.26.4.R1.jar`（由本 tag 在 GitHub Actions 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4>（主仓 `TaCZ_Renovated` 的 `26.4` 分支；代码 GPL-3.0-only、默认枪包 CC BY-NC-ND 4.0、内置 LRTactical 原作美术/音频 All Rights Reserved）
- **同仓其他 NeoForge 版本线**：<https://github.com/q14433686-arch/TaCZ_Renovated>（`1.21.11` / `26.1.2` / `26.2` / `26.3` / `26.4.1` 分支）
- **姊妹项目（Fabric）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>（26.4 / 26.4.1 玩法语义参照）
- **本线移植坑记录**：<https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.4/docs/records/PITFALLS_26_4_20261225.md>

### 2026-12-26 R1 重发修订

旧 1.2.0 R1 Release 与 tag 已由维护者下架，本版在并入主仓 `TaCZ_Renovated` 后以同一版本号 `1.2.0+neoforge.26.4.R1` 与 tag `26.4的mod文件_1.2.0_R1` 重发（R1，无 hotfix），源码/资源与 12-25 R1 相同。

### 这是什么

TaCZ（Timeless & Classics Guns: Zero）面向 **Minecraft 26.4 + NeoForge** 的非官方社区移植。
本版 `1.2.0` 将游戏内容与玩法基线对齐姊妹 Fabric 线的 **1.2.0**（内置配件 OEM、附件变体/槽位适配器、挂板染色与高亮、准星 HUD3 与准星码转换、LRTactical 26.3 R2 全量对齐等），并保留 NeoForge 26.4 自己的渲染、PIP 瞄具、OIT 透明与加载器实现。
26.4 线与其他 NeoForge 版本线同在 `TaCZ_Renovated` 主仓的 `26.4` 分支维护，不影响 26.3 / 1.21.11 等分支。

### 本次发布包含的核心内容与修复

| 方面 | 说明 |
|---|---|
| **1.2.0 内容基线** | 内置 OEM 配件（`defaults`/`builtin_attachments`）、附件变体（`attachment_variants`）与槽位适配器（`slot_adapters`）；挂板/发光挂板染色 tint、槽位高亮与手持枪械悬浮提示；准星 HUD3、四段弧、独立描边/外线及 CS2/无畏契约准星码近似转换（保留 HUD1/HUD2 导入）；默认枪包 70 枪 / 25 弹药 / 126 配件条目 + 5 项槽位适配器，新枪包识别与 `/tacz convert` 旧包转换可用。 |
| **LRTactical 26.3 R2 全量内置** | 投掷物、近战、起爆器、消耗品与 `flash_shield` 闪光盾（26.4 `Optional<Float>` 格挡契约）、`Backstab` 背刺、`BurnedEffect`、LR 工作台与三页创造栏、LR 网络包与 PAL 手臂姿态；原作美术/音频资源随 jar 附带（许可说明见下）。 |
| **NeoForge 26.4 原生迁移** | 客户端渲染器/菜单/粒子改用 `DeferredClientRegister` 与 `RegisterEvent` 窗口注册（物品模型属性早于 JSON 解码）；菜单开局数据走 `writeClientSideData`；清理全部 Fabric API 残留；适配 26.4 `GuiGraphicsExtractor` 界面/HUD 提取。 |
| **命令与启动崩溃修复** | 修复 26.4 `CommandBox` 拒绝 lambda 权限谓词导致进世界崩溃（改用 `Commands.hasPermission(new PermissionCheck.Require(...))`）；补充 `RootCommandRequirementTest` 回归。 |
| **PIP 瞄具 / 热成像 / 镜片特效（含光影）** | 接入瞄具镜内放大、热成像白热、镜片畸变/偏色/暗角；修复 **Iris 1.12.5+mc26.4** 下 `IrisPipelines.getPipeline` 参数类型（blaze3d `RenderPipeline`）签名不匹配导致的世界 hook 静默跳过问题；适配 26.4 OIT 三阶段渲染管线。 |
| **热成像深度补偿（默认开启）** | `ScopeThermalExperimentalDepthCompensation` 默认改为 **true**（Cloth 界面与三语文案同步），解决光影下热成像漏标鸡、史莱姆等部分实体及热源白色片状闪烁。可在 `config/tacz-client.toml` 或 Cloth「渲染」页关闭。 |
| **枪口/爆炸面光源与火光特效** | 枪口火光、烟雾、抛壳与近场面光源（墙面/地面/实体/展示架/植物模型）接入；修复草、树苗、花等非实心模型方块不受光；补齐 `state.getOffset(pos)` 随机位置偏移消除受光副本错位；拆出启用背面剔除的 `FlashMaterials.surfaceModel`（OIT 同步），消除 cross 模型正反双曝光（「前后调换的重合」）。 |
| **26.3 / 1.21.11 已验证修复继承** | 曳光弹最远判定距离对齐其他线；枪口火光消失修复；挂板、枪柜、新增物品与成就的中英语言键补齐；展示柜玻璃渲染层适配。 |

### 本线（NeoForge 26.4）与姊妹 Fabric 线的差异（发布口径）

- **加载器与依赖**：本线为 **NeoForge 26.4.0.x-beta**（钉选编译基线 `26.4.0.34-beta`），不需要 Fabric API；无必装前置，与 Fabric 版 TaCZ **二选一、不可混装**。
- **Java**：构建与运行均需 **Java 25**（1.21.11 线为 Java 21）。
- **瞄具与光影策略**：本线保留 26.x PIP 二次世界渲染 + `ALWAYS_PASS` 深度与 `IrisWorldPhase` 动态 phase 方案，与姊妹 26.4 的 `PinnedPass` 固定分流是有意差异；与 1.21.11 线的 depth-aperture 单次渲染完全不同，配置与经验不可直接照搬。
- **Iris / 光影**：实机验证以 **Iris 1.12.5（mc26.4 构建）+ Complementary Shaders - Reimagined** 为准；其他 Iris 版本未逐一验证，异常请先确认版本。
- **热成像深度补偿默认值**：本线 26.4 R1 **默认开启**（与部分旧文档「实验性默认关闭」描述不同）。注意它属于补偿路径：可改善光影下漏标热源与白片闪烁，但也可能让部分遮挡物后的热源透出；如遇到遮挡误判可关闭 `ScopeThermalExperimentalDepthCompensation`。
  - **老配置提醒**：若你之前测过候选版且 `config/tacz-client.toml` 已写入 `ScopeThermalExperimentalDepthCompensation = false`，升级后请手动改为 `true` 或删除该行让配置重建。
- **枪包版本谓词**：`mod_version` 为 `1.2.0+neoforge.26.4.R1`，`+` 后是 build metadata，枪包 `>=1.1.8`、`>=1.2.0` 谓词照常通过；**写死 `[1.1.8]` 的精确约束不再匹配**。枪包 `minecraft` 依赖不匹配默认只告警，非 minecraft 依赖不匹配仍拒绝加载；默认枪包标注的 MC 依赖为 `[26.4]`。
- **枪包转换**：`/tacz convert`（含 universal 转换）目标 `target_minecraft` 为 **`26.4`**，兼容层目录标识沿用 `compat_26_4`；依赖 Arcana 的第三方枪包不受支持。
- **行为差异（相对旧版）**：`GunLodRenderDistance <= 0` 表示始终使用 LOD 模型；充能中不打开改装界面；`tacz:modern_kinetic_gun` 的 `GunId` 与消耗品 `ConsumableId` 使用 `minecraft:custom_data` 组件，`/give` 需按组件语法写。

### 验证范围（如实分级）

**已通过**
- **CI 门禁**：基线提交在 GitHub Actions 的 `build`（正式 JUnit 144/144、`gradlew build`、隔离契约 `isolated-contracts`、jar 内容审计）与 `compile-check` 全部通过；本次发布 tag 由 `release.yml` 重新执行完整构建与 L0 发布门禁后挂 jar。
- **本地验证**：JDK 25 clean build 通过，正式 JUnit **144/144**（0 跳过），隔离套件全部通过（光照套件 35 项），`verify_release_jar.py` 与 `check_release_consistency.sh --strict` 通过。
- **玩家实机（Minecraft 26.4 + NeoForge 26.4.0.34-beta，含 Complementary Shaders - Reimagined 光影）**：世界正常加载（命令权限崩溃已修复）；光影下热成像标记、瞄具畸变/偏色等特效、枪口火光与展示柜玻璃渲染经过多轮实机迭代；最终版草/树苗模型受光位置对齐与正反面双影修复经维护者实机确认（“还好”）。

**未测 / 未在本轮重做**
- 26.4 专用服务器的完整 L0–L3 矩阵（合成、开枪、盾牌受击、JEI 配方、枪包转换的专服逐项回归本轮未在 26.4 线上完整重跑；1.21.11 线已通过同类 9 项专服回归）；
- REI、Shoulder Surfing、Controllable 手柄、Carry On、Punchy 等可选 Mod 的运行时兼容矩阵；Vulkan 后端；多人多客户端联机压力测试；HUD3 准星编辑器在 26.4 上的专项实机回归；
- 面板服、Velocity 代理、混合服（Youer / Arclight 等）、Geyser 均未测，相关问题须先在原生 NeoForge 环境复现。

### 已知问题与边界

- **26.4 NeoForge 仍为 beta 通道**：NeoForge 后续 beta 构建若再有破坏性 API 变更，旧 pin 可能出现运行期字段/方法缺失，请优先使用与本 Release 相近的 NeoForge 26.4.0.x 版本。
- **LRTactical 资源许可**：LR 代码 GPL-3.0；随包附带的美术/音频为 **All Rights Reserved**，仅基于非正式意见随本非官方移植附带、非正式授权，禁止单独提取、转发或商用；如原作者提出异议将按 NOTICE 撤回。默认枪包资源为 **CC BY-NC-ND 4.0**。
- **维护说明**：作者按维护政策持续维护最新与最旧版本线（目前为 **26.4.1** 与 **1.21.11**），**26.4** 视需要维护；请始终对照 Releases 页面检查是否有更新版本。26.4.1 用户请前往主仓 `26.4.1` 分支对应的 Release 下载，不要使用本 26.4 包强塞。

### 安装与升级

1. 安装 Minecraft **26.4** 与 NeoForge **`26.4.0.34-beta`**（或相近 26.4.0.x beta），运行 Java 选 **Java 25**；
2. 删除 `mods/` 中旧的 TaCZ jar（**不要同时放两个 tacz jar**），放入 `tacz-1.2.0+neoforge.26.4.R1.jar`（无需其他前置）；
3. **首次升级请备份世界存档与 `.minecraft/tacz/`**；旧布局枪包会备份到 `tacz_backup/`，进游戏后由 OP 执行 `/tacz convert` 转换；
4. 若升级自本轮早期测试 jar 且热成像在光影下仍漏标实体，检查 `config/tacz-client.toml` 中 `ScopeThermalExperimentalDepthCompensation` 是否为 `true`；
5. 反馈请到 <https://github.com/q14433686-arch/TaCZ_Renovated/issues> 并附完整 `logs/latest.log`、NeoForge 精确版本、Iris/光影版本、枪包列表与复现步骤。

本项目按「原样」提供，不附带任何明示或暗示担保；GPL-3.0 源码随本仓库公开发布。
