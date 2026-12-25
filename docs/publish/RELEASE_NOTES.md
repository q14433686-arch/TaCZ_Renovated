**环境：Minecraft 26.2 · NeoForge 26.2.0.64 · Java 25 · 无必装前置 · 具体支持范围以当前发布文件的兼容性标签为准**

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 问题请报本仓库 Issues，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.26.2.R1`
- **发布 tag**：`26.2的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.26.2.R1.jar`（由本 tag 在 GitHub Actions 用 Java 25 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.2>（GPL-3.0-only；默认枪包 CC BY-NC-ND 4.0；LRTactical 原作美术/音频 All Rights Reserved）
- **姊妹项目（Fabric 26.2）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>

### 这是什么

TaCZ（Timeless & Classics Guns: Zero）面向 Minecraft **26.2 / NeoForge** 的非官方移植。
本版 `1.2.0` **R1** 是 2026-12-25 发布 / 2026-12-26 合并重发的版本：同日旧 1.2.0 R1 / R2 Release 与 tag
已由维护者下架，统一以 `1.2.0+neoforge.26.2.R1` / `26.2的mod文件_1.2.0_R1` 重新发布。
本版累计包含姊妹 Fabric 26.2 线 1.2.0 全量语义、**LRTactical 全量模块**（144 个源码类 + 内置资源根）、
**2026-12-25 渲染修复**，以及本机枪口粒子/准星选项、`%rangefinder%`、Cloth 配置/三语键、
热成像世界捕获接线等热修；同时保留 26.2 线自己的 NeoForge 注册、事件、配置、渲染与网络入口。
**这不是 1.21.11 / 26.3 / 26.4 线**：各线的 Java、NeoForge、渲染管线与验证状态不同，请按版本表选包。

### 本次更新（2026-12-26 R1 重发合并内容）

| 方面 | 本次改动 |
|---|---|
| **热修（并入 R1）** | ① 接入本机枪口火光/烟雾/抛壳与动画粒子、命中标记，移植 26.3 准星自定义选项与准星滤镜；② 修复火控/热成像瞄具镜内 `%rangefinder%` 未解析，恢复渲染/枪声/警告缺失 Cloth Config 条目并补齐三语配置键与游戏内文本；③ `LevelRendererWorldPassMixin` 接入 `ScopeThermalCapture.beginWorldPass()`，修复热成像完全没有滤镜；④ 补齐动态面光源/枪口火光辐射开关接线，修正 `lrtactical:advancement/recipes/smith_table.json` 的 `recipe` 字段，补原版标签、蘑菇标签、Punchy Mixin 与测试桩。 |
| **LRTactical 全量模块** | 从 26.3 线的 LR 全量层同步：LR 源码 109 → **144 个 Java 类**（新增 `flash_shield` 闪光盾、`Backstab` 附魔、`BurnedEffect` / `EffectCureProtection`、屏震 `ScreenShake`、LR 第三人称 PAL 动画 `LrPalAnimations`、LR 专属网络包与客户端反馈、`ConsumableToggleUse` 切换使用模式等）；LR 同步协议升为 **`lr2`**（新增反馈/动画/屏震/自定义音效包；混合 `lr1`/`lr2` 端不能互解）；导入原作资源根 `src/lrtactical_assets/resources/`（273 个记录文件）及主资源 `assets|lrtactical`、`data|lrtactical`（34 文件 + 3 项 JSON 合并），保留 `LICENSES/LRTactical-Assets.NOTICE.md` 与 `LRTACTICAL_ASSETS.tsv` 并打进 `META-INF/licenses`；**移除 9 个内置 LR 测试物品**（见升级警告）。 |
| **12-25 渲染修复** | ① 枪口火光辐射照亮树苗/草/花等非实心方块时，受光副本按 `BlockState#getOffset(pos)` 的模型随机偏移对齐（与 26.4 `1ec01a65`、1.21.11 `4a0d50e4` 同源同修），新增 `SurfaceProjection` 模型受光批次与 `SURFACE_MODEL` 受光层（剪枝植物背面剔除 + 不写 `NO_OVERLAY`）；② `ScopeThermalExperimentalDepthCompensation` 默认值 `false → true`，并由 `ScopeThermalCapture` 真正读取（光影下深度补偿此前只有配置项、无消费者；关闭则回退 `NATIVE` 深度）；③ 三语 lang 补该配置键，`scripts/verify_lr_assets.py` 换双资源根版本。 |
| **26.2 专属 API 适配**（合入 LR 全量时） | 26.3 源码落到 26.2 的差异逐项改回本线写法：`PoseStack.rotate` → `mulPose`（25 处）、`InputConstants.isKeyDown(window, key)`、`InputConstants.Type.KEYBOARD` → `KEYSYM`、`Player.drop(stack, false)` 两参、`Player.swing(hand)` 单参、补回 `JumpSwayUtil.resetTimestamps()`、`ClientPacketHandlers.refreshCreativeTabContents()`（26.3 已有、本线抽出）、`SafeAdjustmentModifier` 类与构造函数改 `public`、`LivingEntity#blockUsingItem` 在 26.2 只有 4 参（无 26.3 的 `fullyBlocked`，`LivingEntityFlashShieldMixin` 按 26.2 字节码改签名）。 |
| **1.2.0 基线（原 R1）** | Fabric 26.2 姊妹线 1.2.0 全量语义（枪包覆盖层/分片同步、自定义弹药源与快捷卸弹、附件变体与槽适配器、OEM 虚拟件、暂停感知计时、工作台材料规划、1.2 默认枪包 4,184 文件）、运行时绑定/重入修复、散弹可用性查询事务修复。 |

### 本线与姊妹 Fabric 26.2、1.21.11、26.3、26.4 线的差异（发布口径）

- **加载器与 Java**：本线是 **NeoForge 26.2（`26.2.0.64`）+ Java 25**，无硬依赖，不需要 Fabric API；1.21.11 线是 Java 21 + NeoForge 21.11.x；26.3 / 26.4 线是各自的 NeoForge beta / release 通道。
- **渲染管线**：本线保留自己的 PIP / 目镜 mask / Feature Rendering 结构，不套用 26.3 线的 RenderPearl / Iris 阶段描述符；热成像深度补偿在本线走 `ScopeThermalCapture` 的 `shaderPack` 门（默认 `true`，即沿用 R1 行为；可在 `RenderConfig` 关闭）。Iris / 光影未在本轮实机复测。
- **LRTactical（与 26.3 同口径）**：本线现在内置 LR **全量模块**（144 个源码类 + `src/lrtactical_assets/resources` 273 个记录文件 + 主资源）；LR 同步协议为 `lr2`，混合 `lr1`/`lr2` 端不能互解。**原作美术/音频为 All Rights Reserved**：随 jar 附带依据 `META-INF/licenses/LRTactical-Assets.NOTICE.md` 的可撤回声明（基于原作者非正式意见、不是正式授权）；禁止单独提取、转发、售卖或放在付费下载后；如有作者异议按 NOTICE 撤回。
- **26.2 自有口径**：本线与 26.3 / 26.4 的 LR 差异仅在于本线仍需保留上述 26.2 API 写法（见上表）；游戏语义、资源清单与 26.3 R2 一致。
- **枪包谓词**：`1.2.0` 是 SemVer 核心；`dependencies.tacz` 按 **1.2.0** 比较，声明 `>=1.1.8` 的枪包照常匹配（build metadata 不参与排序），把上限锁在 1.1.x 的枪包会被判为不匹配；裸版本谓词被当作精确要求。
- **同步 / 存档**：第三方 `saveToFile()` 同步键与旧存档迁移矩阵未在本轮重跑，升级前备份世界与 `config/tacz*`。

### ⚠️ 升级前必读：移除 9 个 LR 测试物品

本版随 LR 全量模块移除了 9 个内置 LRTactical 测试物品的索引、工作台配方与创造栏后备项
（`test_medkit`、`test_knife`、`test_c4`、`test_flashbang`、`test_gas_grenade`、`test_grenade`、
`test_smoke_grenade`、`test_splash_grenade`、`test_sticky_grenade`）；正式 LR 内容和第三方
数据包加载逻辑不变。**已有旧测试物品不会自动转换**：若没有其他数据包提供相同索引，
它们无法按原测试定义解析，名称、外观和功能可能退化或失效。**升级前请备份世界，并在旧版本中
把这些测试物品换成正式装备。**

### 验证范围（如实分级）

**已通过（2026-12-25 原 R2 CI 证据 + 本次 R1 重发 tag CI）**
- 本次 1.2.0 R1 重发由新 tag 的 GitHub Actions 重新执行 `consistency`、`compile-check`、`build` / `release` 门禁并产出 jar；
- GitHub Actions 对 `arena/262-lr-full` 头 `e19c3f99`：`consistency`、`compile-check`、`build` 全部 success（Java 25 完整构建、全部 Gradle `check` / JavaExec / JUnit 门禁；`:test` 在 NeoForge JUnit 引导下启动并应用 `lrtactical.mixins.json` 成功）；
- 合入前本地静态门禁：mixin 完整性 / 注册性、`tacz` 623↔623 与 `lrtactical` 118↔118 语言键齐平、`verify_lr_assets.py --strict`（15 通过 / 0 失败）、`verify_block_drops.py --strict`、`verify_block_entity_persistence.py --strict`、`verify_sister_recipe_sync.py`、`test_sister_block_sync.py`、`test_sync_guards.py`、`check_release_consistency.sh --strict` 一致；
- 原 R1 于 2026-12-21 的实机证据（Temurin JDK 25 构建、独立专服启停、单人 M870 散装 `000/0064→006/0058` 与 AKM 换弹/开火、专服联机 `MPDev` AKM `000→030→028`）继续证明 TaCZ 核心路径，但**不能代表后续新增的 LR 全量、渲染修复与热修**。

**本轮未验证 / 不宣称**
- 本轮合入的 **LR 全量模块**与 **12-25 渲染修复没有重新做游戏内实机测试**：CI 构建 + 静态门禁只证明可编译、可打包、测试引导与 mixin 应用通过；
- **Iris / Vulkan / 光影、可选 Mod 全矩阵、完整 L0–L4 专服流程、LR 内容包专项与旧存档迁移矩阵**：本版未重跑；
- `COMPATIBILITY.md` 中未实测项保持未实测。

源码、逐项修复和截图记录见仓库 `docs/records/RUNTIME_BINDING_BACKPORT_262_20261221.md`、
`docs/records/AMMO_QUERY_TRANSACTION_HOTFIX_262_20261221.md` 与 `docs/records/PITFALLS_26_2_20261225.md`。

### 安装

1. 安装 Minecraft 26.2、NeoForge `26.2.0.64` 与 Java 25；
2. 把 `tacz-1.2.0+neoforge.26.2.R1.jar` 放入 `mods/`，无必装前置；
3. 首次启动会把默认枪包释放到游戏目录 `tacz/`；第三方枪包也放在该目录，联机需双端安装同一枪包；
4. 可选 Mod、图形后端与配置说明见仓库 `README.md` / `COMPATIBILITY.md`。

### 反馈

[Issues](https://github.com/q14433686-arch/TaCZ_Renovated/issues) 请附完整
`latest.log`（联机问题请附双端日志）。

### 许可与来源

- 代码 GPL-3.0-only；本 Release 的源码归档即对应源码。
- 默认枪包资源沿用上游 **CC BY-NC-ND 4.0** 声明；嵌入 LuaJ（MIT）、
  commons-math3（Apache-2.0）、SimpleBedrockModel（LGPL-3.0）、
  TacZ Mesh Loader（GPL-3.0，源自 VellEagle/TacZMeshLoader），详见 `LICENSES.md`。
- 谱系：MCModderAnchor/TACZ → Sh1roCu/TACZ-Refabricated →
  TaCZ_Refabricated_Unofficial → 本仓库；LRTactical 代码源自 LesRaisins-Studios
  （GPL-3.0），原作美术/音频为 All Rights Reserved，按 `META-INF/licenses/LRTactical-Assets.NOTICE.md` 的可撤回声明随 jar 附带。

本项目按“原样”提供，不附带担保。
