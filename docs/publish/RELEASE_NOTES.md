<!-- release-version: 1.2.0+neoforge.26.1.2.R1 -->
# TaCZ: Renovated — Minecraft 26.1.2 / NeoForge（1.2.0 R1）

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 本移植的问题请提交到本仓库，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.26.1.2.R1`
- **发布 tag**：`26.1.2的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.26.1.2.R1.jar`（由本 tag 在 GitHub Actions 用 Java 25 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.1.2>（GPL-3.0-only；默认枪包 CC BY-NC-ND 4.0；LRTactical 原作美术/音频 All Rights Reserved）
- **姊妹项目（Fabric 26.1.2）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>

## 环境

- Minecraft：**26.1.2**
- NeoForge：**26.1.2.x**（release 通道；开发基于 **26.1.2.97**）
- Java：**25**（游戏侧随 NeoForge 安装器）
- Mod：**`1.2.0+neoforge.26.1.2.R1`**
- 必需前置：**无**（不需要 Fabric API / Forge Config API Port，配置走 NeoForge 原生）

不同 Minecraft 版本的文件不能混用；这不是 1.21.11 / 26.2 / 26.3 / 26.4 的版本。

## 本次更新（2026-12-26 R1 重发合并内容）

本周 1.2.0 的 R1 / R2 与随后热修合并为同一个 **1.2.0 R1** 重新发布（旧 Release 与 tag 已下架）；
本版累计包含 1.2.0 全量语义与源码级等价审计补齐、**LRTactical 全量模块**、**2026-12-25 渲染修复**，
以及射击链路、开镜 FOV、目镜绘制优先级、枪口火光辐射与配置界面/语言键热修。

| 方面 | 本次改动 |
|---|---|
| **热修（并入 R1）** | ① 修复枪械无法射击、无曳光弹、不造成伤害、不扣弹（`LivingEntityDrawGun` / `LivingEntityMixin` / `ClientSetupEvent` / `FirstPersonRenderGunEvent` 等接线）；② 修正未开 PIP 时开镜 FOV 不放大（`CameraSetupEvent`）；③ 调整目镜边缘绘制优先级，使其不再压过镜内准星等特效（`ScopeRenderTypes` / `GunCrosshair` / `RingBand`）；④ 补齐枪口火光辐射/动态面光源接线、修复火控/热成像 `%rangefinder%`，枪口面光源开关默认开启；⑤ 恢复渲染/枪声/警告的缺失 Cloth Config 条目并补齐三语语言键；⑥ 修正 `smith_table.json` 的 `recipe` 字段并补原版标签、蘑菇标签、`gun_pack_injection` 战利品表、GUI 图集与 Punchy Mixin。 |
| **LRTactical 全量模块** | 从 26.3 线的 LR 全量层同步：LR 源码 109 → **144 个 Java 类**（新增 `flash_shield` 闪光盾、`Backstab` 附魔、`BurnedEffect` / `EffectCureProtection`、屏震 `ScreenShake`、LR 第三人称 PAL 动画 `LrPalAnimations`、LR 专属网络包与客户端反馈、`ConsumableToggleUse` 切换使用模式等）；LR 同步协议升为 **`lr2`**（混合 `lr1`/`lr2` 端不能互解）；导入原作资源根 `src/lrtactical_assets/resources/`（273 个记录文件）及主资源 `assets|lrtactical`、`data/lrtactical`（34 文件 + 3 项 JSON 合并），保留 `LICENSES/LRTactical-Assets.NOTICE.md` 与 `LRTACTICAL_ASSETS.tsv` 并打进 `META-INF/licenses`；**移除 9 个内置 LR 测试物品**（见升级警告）。 |
| **12-25 渲染修复** | ① 枪口火光辐射照亮树苗/草/花等非实心方块时，受光副本按 `BlockState#getOffset(pos)` 的模型随机偏移对齐（与 26.4 `1ec01a65`、1.21.11 `4a0d50e4` 同源同修），新增 `SurfaceProjection` 模型受光批次与 `SURFACE_MODEL` 受光层（剪枝植物背面剔除 + 不写 `NO_OVERLAY`）；② `ScopeThermalExperimentalDepthCompensation` 默认值 `false → true`，并由 `ScopeThermalCapture` 真正读取（光影下深度补偿此前只有配置项、无消费者；关闭则回退 `NATIVE` 深度）；③ 三语 lang 补该配置键，`scripts/verify_lr_assets.py` 换双资源根版本。 |
| **26.1.2 专属 API 适配**（合入 LR 全量时） | 26.3 源码落到 26.1.2 的差异逐项改回本线写法：`minecraft.gui.screen()` → `minecraft.screen` 字段（`LrPalRotationAdjustment`、`ConsumableToggleUse`）；`KeyMapping` 无 `matches(InputConstants.Key)` 重载，改用 `matches(KeyEvent)` / `matchesMouse(MouseButtonEvent)`，近战键用 `key.equals(mapping.getKey())`；`EffectCloudGrenadeEntity` 保留 26.1.2 旧拼写 `isInstantenous()` 与 `applyInstantenousEffect(...)`；`LivingEntity#blockUsingItem` 在 26.1.2 为 **2 参** `(ServerLevel, LivingEntity)`，`LivingEntityFlashShieldMixin` 按 26.1.2 字节码改签名；以及 `PoseStack.mulPose`、`InputConstants.Type.KEYSYM`、`Player.drop/swing` 重载、`JumpSwayUtil.resetTimestamps()`、`ClientPacketHandlers.refreshCreativeTabContents()`、`SafeAdjustmentModifier` 构造 `public`。 |

逐项对照记录见本仓库 `docs/records/`（`SISTER_SYNC_2612_*`、`SYNC_26_3_BACKPORT_26_1_2_20261021.md` 等），
1.2.0 R1 的差异清单与坑位见 `docs/records/PITFALLS_26_1_2_20261225.md`。

## 本线与姊妹 Fabric 26.1.2、1.21.11、26.2、26.3、26.4 线的差异（发布口径）

- **加载器与 Java**：本线是 **NeoForge 26.1.2（release，`26.1.2.97`）+ Java 25**，无硬依赖，不需要 Fabric API；1.21.11 线是 Java 21 + NeoForge 21.11.x；26.2 / 26.3 / 26.4 线各有自己的 NeoForge 通道（26.3 为 beta）。
- **LRTactical（与 26.3 同口径）**：本线内置 LR **全量模块**（144 个源码类 + `src/lrtactical_assets/resources` 273 个记录文件 + 主资源 34 文件）；LR 同步协议为 `lr2`，混合 `lr1`/`lr2` 端不能互解。**原作美术/音频为 All Rights Reserved**：随 jar 附带依据 `META-INF/licenses/LRTactical-Assets.NOTICE.md` 的可撤回声明（基于原作者非正式意见、不是正式授权）；禁止单独提取、转发、售卖或放在付费下载后；如有作者异议按 NOTICE 撤回。
- **26.1.2 自有口径**：本线在 26.1.2 与 26.2 之间的旧 API 写法保留在 LR 适配层（见上表，尤其 `blockUsingItem` 两参、`EffectCloudGrenadeEntity` 旧拼写）；游戏语义、资源清单与 26.3 R2 一致。
- **渲染与光影**：继承 1.21.11 系的 scope/PIP 与 mesh 管线适配；Iris/光影与热成像在本轮**未做**实机复验；本线不是 26.3 的 RenderPearl / Iris 阶段描述符结构。热像深度补偿在本线走 `ScopeThermalCapture` 的 `shaderPack` 门（默认 `true`，可在 `RenderConfig` 关闭）。
- **枪包谓词**：`1.2.0` 是 SemVer 核心；`dependencies.tacz` 自 1.2.0 起按 **1.2.0** 比较，声明 `>=1.1.8` 的枪包照常匹配（build metadata 不参与排序），把上限锁在 1.1.x 的枪包会被判为不匹配。
- **存档/同步**：第三方 `saveToFile()` 同步键、旧存档迁移矩阵未在本轮重跑，升级前请备份世界、`config/tacz*` 与枪包目录。

## ⚠️ 升级前必读：移除 9 个 LR 测试物品

本版随 LR 全量模块移除了 9 个内置 LRTactical 测试物品的索引、工作台配方与创造栏后备项
（`test_medkit`、`test_knife`、`test_c4`、`test_flashbang`、`test_gas_grenade`、`test_grenade`、
`test_smoke_grenade`、`test_splash_grenade`、`test_sticky_grenade`）；正式 LR 内容和第三方
数据包加载逻辑不变。**已有旧测试物品不会自动转换**：若没有其他数据包提供相同索引，
它们无法按原测试定义解析，名称、外观和功能可能退化或失效。**升级前请备份世界，并在旧版本中
把这些测试物品换成正式装备。**

## 验证范围（如实分级）

**已通过（2026-12-25 原 R2 CI 证据 + 本次 R1 重发 tag CI）**
- 本次 1.2.0 R1 重发由新 tag 的 GitHub Actions 重新执行 `consistency`、`compile-check`、`build`（含 `:test`）与 `release` L0 门禁并产出 jar；
- GitHub Actions 对 `arena/2612-lr-full` 头 `13402b2c`：`consistency`、`compile-check`、`build` 全部 success（Java 25 完整构建、全部 Gradle `check` 门禁、`:test` 在 NeoForge JUnit 引导下启动并应用 `lrtactical.mixins.json` 成功）；
- 合入前本地静态门禁：`tests/test_sister_block_sync.py`、`tests/test_sync_guards.py`、`verify_lr_assets.py --strict`（15 通过 / 0 失败）、`verify_block_drops.py --strict`、`verify_block_entity_persistence.py --strict`、`verify_sister_recipe_sync.py`、`verify_bullet_hole_orientation.py`、`verify_ysm_compat.py`、`check_release_consistency.sh --strict`；mixin 完整性/注册性与语言键齐平（`tacz` 650↔650、`lrtactical` 118↔118）；
- 原 R1 的 2026-12-20 候选客户端冒烟（`./gradlew build` 通过、NeoForge 26.1.2.97 客户端进世界确认 AKM 手持与 HUD）继续证明 TaCZ 核心路径，但**不能代表后续新增的 LR 全量、渲染修复与热修**。

**本轮未验证 / 不宣称**
- 本轮合入的 **LR 全量模块**与 **12-25 渲染修复没有重新做游戏内实机测试**：CI 构建 + 静态门禁只证明可编译、可打包、测试引导与 mixin 应用通过；
- **Iris / 光影 / Vulkan、真实光影与热成像画面**：本机实例未安装 Iris/光影包，本轮未复验；
- **可选 Mod 全矩阵**（Cloth Config / PAL / Controllable / SSR / JEI / REI / Carry On / First-person Model 等）、**完整 L0–L4 专服流程、LR 内容包专项、多人联机、旧存档迁移**：未在本轮重跑；
- `docs/COMPATIBILITY.md` 中未实测项保持未实测。

## 安装与兼容范围

将对应版本的 jar 放入 `mods/`，先备份世界和枪包。现代枪包放入 `tacz/`；
旧布局包备份后放入 `tacz_backup/` 并执行 `/tacz convert`。联机枪包需双端安装，
服务端执行 `/tacz reload`，客户端新增包按 F3+T 重载。

不支持明确依赖 TacZ:Arcana 的内容。LRTactical 自 1.2.0 起为全量模块（含 `flash_shield`、
`Backstab` 附魔与屏震）；其原作美术/音频为 All Rights Reserved，按 `LICENSES/LRTactical-Assets.NOTICE.md`
的可撤回声明随 jar 附带，**禁止单独提取、转发或售卖**。
混合服、代理与面板环境的问题应先在原生 NeoForge 专服复现；兼容范围见本线
[兼容矩阵](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.1.2/docs/COMPATIBILITY.md)。

## 许可与来源

- [源码与对应 tag](https://github.com/q14433686-arch/TaCZ_Renovated) ·
  [问题反馈](https://github.com/q14433686-arch/TaCZ_Renovated/issues)
- [原始 TaCZ](https://github.com/MCModderAnchor/TACZ) ·
  [直接上游](https://github.com/Sh1roCu/TACZ-Refabricated) ·
  [Fabric 姊妹语义主线](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)
- [NeoForge 移植骨架参考（GPL-3.0）](https://github.com/MUKSC/TACZ-1.21.1)，未采用其渲染代码。
- [内置 TML 上游（GPL-3.0）](https://github.com/VellEagle/TacZMeshLoader)
- LRTactical 代码来源（GPL-3.0）：<https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements>

代码 GPL-3.0-only；默认枪包资源 CC BY-NC-ND 4.0；LuaJ 为 MIT，commons-math3 为
Apache-2.0；LRTactical 原作美术/音频 All Rights Reserved（按 NOTICE 可撤回声明附带）。完整说明见
[LICENSES.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.1.2/LICENSES.md)。
Release 的 Source code 归档必须对应所挂二进制；热修使用新版本与新 tag，不覆盖旧资产。
