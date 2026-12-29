# TaCZ: Renovated 26.3 移植状态

> 最后更新：2026-12-30（按 2026-12-27 `R1-hotfix` 与 2026-12-29 BURST 第二轮同版本重发更新）。`docs/records/`、`docs/investigations/` 等带日期文件是冻结档案；当前口径以本页、根 [`README.md`](../README.md)、[`CHANGELOG.md`](../CHANGELOG.md) 与对应 GitHub Release 为准。

## 当前版本

- **版本**：`1.2.0+neoforge.26.3.R1-hotfix`
- **状态**：已发布（2026-12-27 热修；2026-12-29 BURST 第二轮同版本修复重发，版本号与 tag 不变）
- **维护状态**：视作者需要维护（不定时）
- **内容基线**：对齐 Fabric 姊妹项目 `1.2.0`（OEM 配件、挂板、HUD3、默认枪包、LRTactical 全量、TML 等）
- **加载器基线**：Minecraft 26.3 + NeoForge `26.3.0.51-beta`（beta 通道）+ Java 25

## 已完成的验证（如实分级）

- **构建与回归**：本地构建与回归测试通过（排除 1 个 Windows NTFS 大小写固有测试）；真实 `ShootKey.java` 10 场景测试通过；CI 构建/静态门禁通过。
- **BURST 第二轮**：维护者实机复测 BURST 连发/点射节奏未发现问题。
- **本轮未做**：游戏内、GPU、Vulkan、OpenGL、Iris 1.12 实机；可选 Mod 矩阵、专服 L0–L3、多客户端测试。

## 尚未验证 / 边界

- Iris 1.12 适配为**候选级**，不宣称修复所有光影热成像问题；
- 热成像深度补偿 `ScopeThermalExperimentalDepthCompensation` 默认开启（可关），少数场景可能让遮挡物后的热源透出；
- 26.3 的 PIP / RenderPearl / 显式 RenderPass 重定向 / `IrisWorldPhase` 实现只经过构建与静态门禁，未在本轮做实机验证；
- 本轮 BURST 重发未新做游戏内/专服/GPU/光影实机；
- NeoForge 26.3 仍为 beta 通道。

## 相关入口

- 根 [`README.md`](../README.md) · [`COMPATIBILITY.md`](../COMPATIBILITY.md) · [`GUNPACKS.md`](GUNPACKS.md) · [`MESH_LOADER.md`](MESH_LOADER.md) · [`DEDICATED_SERVER_TEST.md`](DEDICATED_SERVER_TEST.md)
- 历史证据：[`docs/README.md`](README.md) 所列归档目录（冻结）
