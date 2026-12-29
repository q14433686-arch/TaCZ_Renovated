# TaCZ: Renovated 26.4 / NeoForge 兼容性说明

适用版本：`1.2.0+neoforge.26.4.R1-hotfix`（Minecraft 26.4 + NeoForge `26.4.0.34-beta`，Java 25）。最后更新：2026-12-30。

> 本文件只保留当前有效结论；历史逐项测试快照、源码证据与调查记录存放在 `docs/records/`、`docs/investigations/`，为冻结档案，不代表当前版本已重新验证。

## 基础环境

- **无必装前置**；仅提供 NeoForge 构建，不能与 Fabric / Forge 版 TaCZ 或独立 LRTactical 混装。
- 内置 LRTactical 全量模块与随附原作资源、TacZ Mesh Loader（TML）、TACZ 1.2.0 内容基线（OEM 配件、挂板、HUD3、默认枪包）。
- 维护状态：视作者需要维护（不定时）。

## 枪包

- 本线按 TaCZ **1.2.0** 核心构建：`tacz >=1.1.8` 与 `>=1.2.0` 谓词通过；只写死 `[1.1.8]` 的精确约束不匹配。
- 默认枪包随 jar 附带，首次启动解压到 `游戏目录/tacz/`；旧布局枪包先备份到 `tacz_backup/`，再用 `/tacz convert` 转换，目标版本 `26.4`。
- 本线 Minecraft 版本依赖按 `26.4` 精确匹配；依赖 Arcana 的内容不受支持。

## 可选 Mod（编译期接入 pin）

| 可选 mod | 编译钉选 | 本版状态 |
|---|---|---|
| Cloth Config | `26.3.159` | 编译期接入；26.4 配置页修复已实机验证 |
| JEI | `31.8.0.48` | 编译期接入；未做完整运行时矩阵 |
| REI + Architectury | `26.3.823` + `22.0.3` | 编译期接入；未做完整运行时矩阵 |
| Player Animation Library | `1.2.7` | 编译期接入；未做完整运行时矩阵 |
| Controllable | `0.26.2+26.3` | 编译期接入；未做完整运行时矩阵 |
| Shoulder Surfing Reloaded | `26.3-5.2.0+neoforge` | 编译期接入；未做完整运行时矩阵 |

可选集成均不是硬依赖；本轮 BURST 重发未新做可选 Mod 矩阵，未列出的模组不代表已适配或已拒绝。

## 光影与图形后端

- **PIP**：26.x PIP 二次世界渲染 + `ALWAYS_PASS` + `IrisWorldPhase` 动态 phase（与 Fabric 姊妹的 `PinnedPass` 是有意差异），并带 OIT 三阶段管线；默认关闭（`ScopePipEnable=false`），实验性功能。
- **玩家实机已验证**：MC 26.4 + NeoForge 26.4.0.34-beta + Complementary Shaders 下验证命令崩溃、热成像、瞄具特效、枪口火光、草/树苗受光最终版；未做完整专服 L0–L3、Punchy / Vulkan / 多人压力 / HUD3 专项。
- **Iris 与热成像**：Iris 1.12.x 管线签名适配；`ScopeThermalExperimentalDepthCompensation` 默认开启（可关），开启可能让遮挡物后热源透出；不保证所有 shader pack 组合。
- 其他图形后端（Vulkan / OpenGL 重测）未在本轮验证。

## 内置模块与联机边界

- LRTactical 全量、TML 与 HUD3 均为内置范围；实机证据以根 README §7 与 GitHub Release 为准，未逐项覆盖 LR 全量、TML 光影矩阵与 HUD3 专项。
- 专用服务器 L0–L3、多客户端、可选 Mod 与面板服/代理端/混合服/Geyser 未做完整矩阵；测试预案见 `DEDICATED_SERVER_TEST.md`。
