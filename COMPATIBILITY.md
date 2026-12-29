# TaCZ: Renovated 26.3 / NeoForge 兼容性说明

适用版本：`1.2.0+neoforge.26.3.R1-hotfix`（Minecraft 26.3 + NeoForge `26.3.0.51-beta`，Java 25）。最后更新：2026-12-30。

> 本文件只保留当前有效结论；历史逐项测试快照、源码证据与调查记录存放在 `docs/records/`、`docs/investigations/`，为冻结档案，不代表当前版本已重新验证。

## 基础环境

- **无必装前置**；仅提供 NeoForge 构建，不能与 Fabric / Forge 版 TaCZ 或独立 LRTactical 混装。
- 内置 LRTactical 全量模块与随附原作资源、TacZ Mesh Loader（TML）、TACZ 1.2.0 内容基线（OEM 配件、挂板、HUD3、默认枪包）。
- 维护状态：视作者需要维护（不定时）。

## 枪包

- 本线按 TaCZ **1.2.0** 核心构建：`tacz >=1.1.8` 与 `>=1.2.0` 谓词通过；只写死 `[1.1.8]` 的精确约束不匹配。
- 默认枪包随 jar 附带，首次启动解压到 `游戏目录/tacz/`；旧布局枪包先备份到 `tacz_backup/`，再用 `/tacz convert` 转换。
- 本线 Minecraft 版本依赖按 `26.3` 精确匹配；枪包 `gunpack.meta.json` 的版本谓词与 `minecraft` 约束由玩家安装；依赖 Arcana 的内容不受支持。

## 可选 Mod（编译期接入 pin）

| 可选 mod | 编译钉选 | 本版状态 |
|---|---|---|
| Cloth Config | `26.3.159` | 编译期接入；图形配置界面；缺席时 T 键给下载提示 |
| JEI | `31.0.0.5` | 编译期接入；本轮未做游戏内界面实测 |
| REI + Architectury | `26.3.823` + `22.0.3` | 编译期接入；构件解析与界面实测待验证 |
| Player Animation Library | `1.2.7` | 编译期接入；第三人称动画兼容，未逐项实机 |
| Controllable | `0.26.2+26.3` | 编译期接入；手柄与依赖运行时未实机 |
| Shoulder Surfing Reloaded | `26.3-5.2.0+neoforge` | 编译期接入；未实机 |

可选集成均不是硬依赖；本轮发版未做可选 Mod 运行时矩阵，未列出的模组不代表已适配或已拒绝。

## 光影与图形后端

- **PIP**：PIP 多 pass / RenderPearl / 显式 `RenderPass` 重定向 / `IrisWorldPhase` 动态 phase；默认关闭（`ScopePipEnable=false`），属于实验性开关。
- **Iris 1.12 适配**：候选级；本轮未做游戏内、GPU、Vulkan、OpenGL 或 Iris 1.12 实机。其他 Iris 版本与 shader pack 走回退或可能改写自定义管线，不保证一致。
- **热成像深度补偿**：`ScopeThermalExperimentalDepthCompensation` 默认开启（可关），覆盖带贴图模型并含 Sulkan 补偿；开启可能让近处薄遮挡或远处遮挡后的热源透出。不宣称修复所有光影热成像问题。

## 内置模块与联机边界

- LRTactical 全量、TML 与 HUD3 均在内置范围内；本轮只做构建/静态门禁，LR 全量逐项实机、TML 光影矩阵与 HUD3 专项未重新验证。
- 专用服务器 L0–L3、多客户端、可选 Mod 与面板服/代理端/混合服/Geyser 均未在本轮实测；测试预案见 `DEDICATED_SERVER_TEST.md`。
- 完整验证口径以 GitHub Release 的「验证范围（如实分级）」为准。
