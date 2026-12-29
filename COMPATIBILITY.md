# TaCZ: Renovated 26.4.1 / NeoForge 兼容性说明

适用版本：`1.2.0+neoforge.26.4.1.R1-hotfix`（Minecraft 26.4.1 + NeoForge `26.4.1.5-beta`，Java 25）。最后更新：2026-12-30。

> 本文件只保留当前有效结论；历史逐项测试快照、源码证据与调查记录存放在 `docs/records/`、`docs/investigations/`，为冻结档案，不代表当前版本已重新验证。

## 基础环境

- **无必装前置**；仅提供 NeoForge 构建，不能与 Fabric / Forge 版 TaCZ 或独立 LRTactical 混装。
- 内置 LRTactical 全量模块与随附原作资源、TacZ Mesh Loader（TML）、TACZ 1.2.0 内容基线（OEM 配件、挂板、HUD3、默认枪包）。
- 维护状态：当前最新版本线，持续更新（不定时）。
- **26.4.1 NeoForge 包尚未做玩家实机与光影实测**；功能正确性继承自 26.4 实机验证代码 + 26.4 → 26.4.1 无 API 逻辑改动核对 + 构建/静态门禁。

## 枪包

- 本线按 TaCZ **1.2.0** 核心构建：`tacz >=1.1.8` 与 `>=1.2.0` 谓词通过；只写死 `[1.1.8]` 的精确约束不匹配。
- 默认枪包随 jar 附带，首次启动解压到 `游戏目录/tacz/`；旧布局枪包先备份到 `tacz_backup/`，再用 `/tacz convert` 转换，目标版本 `26.4.1`（输出兼容层目录仍为 `compat_26_4`，不要手动改名）。
- 本线 Minecraft 版本依赖按 `26.4.1` 精确匹配；默认枪包 MC 依赖为 `[26.4.1]`；依赖 Arcana 的内容不受支持。

## 可选 Mod（编译期接入 pin）

| 可选 mod | 编译钉选 | 本版状态 |
|---|---|---|
| Cloth Config | `26.4.173+neoforge` | 编译期接入；配置页重复模糊崩溃修复已包含，但未做 26.4.1 实机 |
| JEI | 26.4 构建（Modrinth 钉选） | 编译期接入；未实机 |
| REI + Architectury | `26.4.827+neoforge` + `23.3.6+neoforge` | 编译期接入；构件解析与界面未实机 |
| Player Animation Library | `1.2.7` | 编译期接入；未实机 |
| Controllable | `0.26.2+26.3` | 编译期接入；未实机 |
| Shoulder Surfing Reloaded | `26.3-5.2.0+neoforge` | 编译期接入；未实机 |

可选集成均不是硬依赖；26.4.1 本轮未做任何可选 Mod 运行时矩阵，未列出的模组不代表已适配或已拒绝。

## 光影与图形后端

- **PIP**：26.x PIP 二次世界渲染 + `ALWAYS_PASS` + `IrisWorldPhase` 动态 phase（与 Fabric 姊妹的 `PinnedPass` 是有意差异），并带 OIT 三阶段管线；默认关闭（`ScopePipEnable=false`），实验性功能。
- **Iris**：Iris 1.12.x 管线签名已适配（继承 26.4 代码），但 26.4.1 未做任何光影实机；不保证所有 shader pack 组合。
- **热成像深度补偿**：`ScopeThermalExperimentalDepthCompensation` 默认开启（可关），覆盖带贴图模型并含 Sulkan 补偿；开启可能让遮挡物后的热源透出，关闭恢复旧路径。
- Vulkan / OpenGL / Sulkan 等后端未在本轮验证。

## 内置模块与联机边界

- LRTactical 全量、TML 与 HUD3 均内置；26.4.1 未做 LR 逐项实机、TML 光影矩阵或 HUD3 准星编辑器专项回归。
- 专用服务器 L0–L3、REI / Shoulder Surfing / Controllable / Carry On 等可选 Mod、多人压力、面板服/混合服/代理端/Geyser 均未测。
- 欢迎首批在 NeoForge 26.4.1.5-beta 实机测试的玩家反馈（附 `logs/latest.log`、Iris 精确构建号与光影包名）。
