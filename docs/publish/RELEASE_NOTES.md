**环境：Minecraft 26.4.1 · NeoForge 26.4.1.x-beta（开发基线 26.4.1.5-beta）· Java 25 · 无必装前置 · 具体支持范围以当前发布文件的兼容性标签为准**

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 问题请报本仓库 Issues，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.26.4.1.R1`（内容基线 **1.2.0**，NeoForge 平台标识与 MC 版本在 `+` build metadata 段）
- **发布 tag**：`26.4.1的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.26.4.1.R1.jar`（由本 tag 在 GitHub Actions 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4.1>（主仓 `TaCZ_Renovated` 的 `26.4.1` 分支；代码 GPL-3.0-only、默认枪包 CC BY-NC-ND 4.0、内置 LRTactical 原作美术/音频 All Rights Reserved）
- **26.4 版本线（同仓 `26.4` 分支）**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4>（`1.2.0+neoforge.26.4.R1` 已发布并经玩家实机验证）
- **同仓其他 NeoForge 版本线**：<https://github.com/q14433686-arch/TaCZ_Renovated>（`1.21.11` / `26.1.2` / `26.2` / `26.3` / `26.4` 分支）
- **姊妹项目（Fabric）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>（`26.4.1` 分支为游戏语义参照）
- **本线升级核对与移植坑记录**：<https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.4.1/docs/records/PITFALLS_26_4_1_20261225.md>

### 2026-12-26 R1 重发修订

旧 1.2.0 R1 Release 与 tag 已由维护者下架，本版在并入主仓 `TaCZ_Renovated` 后以同一版本号 `1.2.0+neoforge.26.4.1.R1` 与 tag `26.4.1的mod文件_1.2.0_R1` 重发（R1，无 hotfix），源码/资源与 12-25 R1 相同。

### 这是什么

TaCZ（Timeless & Classics Guns: Zero）面向 **Minecraft 26.4.1 + NeoForge** 的非官方社区移植。
本线是在**玩家已实机验证通过的 26.4 R1 线**基础上升级到 **Minecraft 26.4.1** 的小版本线：对照 Fabric 姊妹线 `26.4` → `26.4.1` 的完整 diff（共 17 个文件、无功能性游戏逻辑改动）逐项核对后，同步了 Minecraft/NeoForge 版本钉选、枪包转换目标与默认枪包 MC 依赖谓词；其余渲染、瞄具、热成像、火光、枪包与玩法代码与已验证的 26.4 R1 一致。内容与玩法基线对齐 **1.2.0**。

### 相对 26.4 R1 的具体改动（本线差异）

| 项目 | 26.4 线（主仓 `TaCZ_Renovated` 的 `26.4` 分支） | 本线 26.4.1（主仓 `TaCZ_Renovated` 的 `26.4.1` 分支） |
|---|---|---|
| `mod_version` | `1.2.0+neoforge.26.4.R1` | **`1.2.0+neoforge.26.4.1.R1`** |
| Minecraft / 依赖区间 | `minecraft_version=26.4`，`minecraft_version_range=[26.4]` | **`minecraft_version=26.4.1`，`minecraft_version_range=[26.4.1]`** |
| NeoForge 基线 | `26.4.0.34-beta`（`[26.4.0.34-beta,)`） | **`26.4.1.5-beta`（`[26.4.1.5-beta,)`）** |
| 枪包转换目标 | `UniversalPackConverter.TARGET = "26.4"`、`target_minecraft = "26.4"` | **`TARGET = "26.4.1"`、`target_minecraft = "26.4.1"`**（二者由 `PackConversionRules` 强校验相等） |
| 转换兼容层目录 | `OVERLAY = "compat_26_4"` | **仍为 `"compat_26_4"`**（与姊妹 26.4.1 一致，兼容层标识不随小版本改） |
| 默认枪包 MC 依赖 | `gunpack.meta.json` `minecraft: "[26.4]"` | **`"[26.4.1]"`** |
| CI 与 Release 触发 | 分支 `26.4`、tag `26.4的mod文件_1.2.0_R*` | **分支 `26.4.1`、tag `26.4.1的mod文件_1.2.0_R*`**（`build`/`compile-check` 分支白名单已加 `'26.4.1'`） |
| 游戏逻辑 / 渲染 / 玩法代码 | 1.2.0 全量内容 + 1.2.0 R1 系列修复 | **完全继承 26.4 R1**（含热成像深度补偿默认开启、模型随机偏移 `state.getOffset`、模型叠加独立 `SURFACE_MODEL` 背面剔除、Iris 1.12.x 管线签名、命令权限修复等），无删改 |

### 继承自 26.4 R1 的主要内容（1.2.0 基线）

- **1.2.0 内容基线**：内置 OEM 配件（`defaults`/`builtin_attachments`）、附件变体与槽位适配器；挂板/发光挂板染色 tint、槽位高亮与手持枪械悬浮提示；准星 HUD3、四段弧、独立描边/外线及 CS2/无畏契约准星码近似转换（保留 HUD1/HUD2）；默认枪包 70 枪 / 25 弹药 / 126 配件 + 5 项槽位适配器。
- **LRTactical 26.3 R2 全量内置**：投掷物、近战、起爆器、消耗品、`flash_shield` 闪光盾（`Optional<Float>` 格挡契约）、背刺、燃烧效果、LR 工作台与三页创造栏（原作美术/音频许可说明见下）。
- **NeoForge 26.4/26.4.1 原生迁移**：`DeferredClientRegister`/`RegisterEvent` 客户端注册（物品模型属性早于 JSON 解码）、菜单数据 `writeClientSideData`、`GuiGraphicsExtractor`、OIT 三阶段管线；修复 `CommandBox` lambda 权限崩溃。
- **瞄具 / 光影 / 火光修复**：PIP 瞄具、热成像与镜片畸变/偏色在 Iris 1.12.x 光影下的管线签名适配；热成像深度补偿 `ScopeThermalExperimentalDepthCompensation` **默认开启**（可关闭，老配置若已写死 `false` 需手动改）；火光/烟雾/抛壳与面光源支持草、树苗、花等模型方块，且位置与原方块一致、正反双曝光已消除。

### 本线（NeoForge 26.4.1）与姊妹线及 26.4 线的差异说明

- **加载器**：NeoForge（`26.4.1.5-beta` 起），不需要 Fabric API；与 Fabric 版 TaCZ **不可混装**。无必装前置 Mod。
- **运行环境**：Java **25**；`mod_id` 保持 `tacz`，`mod_name` 为 `Timeless and Classics Zero`。
- **枪包版本谓词**：`mod_version = 1.2.0+neoforge.26.4.1.R1`（`+` build metadata），枪包 `tacz >=1.1.8` / `>=1.2.0` 谓词照常通过；默认枪包标注的 MC 依赖为 **`[26.4.1]`**（精确匹配 26.4.1，写 `[26.4]` 的枪包会因精确约束不匹配而提示/拒绝——具体按枪包 `gunpack.meta.json` 的依赖声明）。枪包 `minecraft` 依赖不匹配的默认处理策略仍以 Mod 配置为准。
- **瞄准镜与光影策略**：保留本线 26.x PIP 二次世界渲染 + `ALWAYS_PASS` 与 `IrisWorldPhase` 动态 phase 方案（与姊妹 `PinnedPass` 是有意差异）；热成像深度补偿本线默认开启（可能让少量遮挡后热源透出，介意可关）。
- **枪包转换**：`/tacz convert` universal 目标版本为 **`26.4.1`**，输出叠加目录名仍为 **`compat_26_4`**（不是 `compat_26_4_1`，不要手动改名破坏加载逻辑）；依赖 Arcana 的第三方枪包不支持。

### 验证范围（如实分级，务必阅读）

**已通过**
- **本地静态与单元门禁**：版本一致性 `check_release_consistency.sh --strict`、`consistency.yml` 的方块/配方守卫脚本、热成像 UI 静态测试与 jar 审计测试全部通过。
- **GitHub Actions / 构建门禁**：本 tag 由 `release.yml` 在 Java 25 环境下重新 checkout tag、运行 `gradlew build`、L0 发布门禁（内嵌 luaj/commons-math3、`neoforge.mods.toml` 版本与区间、mixin/AT、一致性 `--strict`）后挂 jar；分支 `26.4.1` 同步运行 `build`（正式 JUnit、`verify_release_jar.py`、隔离契约套件）与 `compile-check`。

**未测（重要）**
- **本 26.4.1 NeoForge 包尚未做玩家实机运行与光影实测**：维护者本机现有的 `26.4.1` 实例均为 Fabric 实例，没有现成的 NeoForge 26.4.1 客户端环境；本包的功能正确性主要继承自已在 MC 26.4 实机验证的 26.4 R1 代码 + 姊妹线 26.4→26.4.1 无 API 逻辑改动的交叉核对 + 构建/隔离/静态门禁。
- 26.4.1 专用服务器 L0–L3 完整矩阵（合成、开枪、盾牌受击、食物/药物、JEI 配方、枪包识别与转换的专服实测）未做；REI / Shoulder Surfing / Controllable / Carry On 等可选 Mod 运行时兼容矩阵未测；HUD3 准星编辑器未做 26.4.1 专项实机回归；面板服、混合服、代理端、Geyser 均未测。
- **欢迎首批在 NeoForge 26.4.1.5-beta 实机测试的玩家反馈**（附 `logs/latest.log`、Iris 精确构建号与光影包名）。

### 已知边界与许可

- **热成像深度补偿**：默认开启，少数场景可能出现遮挡后热源透出；老配置文件若已写入 `ScopeThermalExperimentalDepthCompensation = false` 不会自动翻转，可在 Cloth 配置界面或 `config/tacz-client.toml` 修改。
- **NeoForge beta 通道**：26.4.1 NeoForge 仍为 beta，后续 beta 小版本若有 API 调整，请优先使用接近 `26.4.1.5-beta` 的构建。
- **许可**：项目代码 GPL-3.0-only；默认枪包资源 **CC BY-NC-ND 4.0**（非商业/禁演绎）；内置 LRTactical 原作美术/音频 **All Rights Reserved**（非正式随包附带、禁止单独提取/转发/商用、保留撤回条款；`LRTACTICAL_ASSETS.tsv` 与 `LICENSES/LRTactical-Assets.NOTICE.md` 随包保留）。
- **维护政策**：作者持续维护最新与最旧线（目前即 **26.4.1** 与 **1.21.11**），请按 Releases 页面核对后续更新；26.4 / 26.3 视需要维护，26.1.2 / 26.2 封存。

### 安装与升级

1. 安装 **Minecraft 26.4.1** + **NeoForge 26.4.1.5-beta**（或相近 26.4.1.x beta），运行 Java 选 **Java 25**；
2. `mods/` 中放入 `tacz-1.2.0+neoforge.26.4.1.R1.jar`（确保旧版 tacz jar 已移除，避免双 `tacz` mod 冲突）；
3. 从 26.4 升级请**先备份世界与 `.minecraft/tacz/`**；旧布局枪包会备份到 `tacz_backup/`，进游戏由 OP 执行 `/tacz convert` 转换；
4. 若使用 Iris 光影，请选 **支持 MC 26.4.1 的 Iris 构建**（不要拿只支持 26.4.0 的旧 Iris 硬塞）；
5. 问题反馈：<https://github.com/q14433686-arch/TaCZ_Renovated/issues>，请附完整 `logs/latest.log`、NeoForge 精确版本、Iris/光影版本、枪包列表与复现步骤。

本项目按「原样」提供，不附带任何明示或暗示担保；GPL-3.0 源码随本仓库公开发布。
