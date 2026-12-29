# TaCZ: Renovated 26.4 移植状态

> 最后更新：2026-12-30（按 2026-12-27 `R1-hotfix` 与 2026-12-29 BURST 第二轮同版本重发更新）。`docs/records/`、`docs/investigations/` 等带日期文件是冻结档案；当前口径以本页、根 [`README.md`](../README.md)、[`CHANGELOG.md`](../CHANGELOG.md) 与对应 GitHub Release 为准。

## 当前版本

- **版本**：`1.2.0+neoforge.26.4.R1-hotfix`
- **状态**：已发布（2026-12-27 热修；2026-12-29 BURST 第二轮同版本修复重发，版本号与 tag 不变）
- **维护状态**：视作者需要维护（不定时）
- **内容基线**：对齐 Fabric 姊妹项目 `1.2.0`（OEM 配件、挂板、HUD3、默认枪包、LRTactical 全量、TML 等）
- **加载器基线**：Minecraft 26.4 + NeoForge `26.4.0.34-beta`（beta 通道）+ Java 25

## 已完成的验证（如实分级）

- **本地/CI 门禁**：构建、JUnit、隔离契约、一致性脚本与 jar 审计通过；本地构建与回归测试通过，真实 `ShootKey.java` 10 场景测试通过。
- **玩家实机（本线主要证据）**：玩家在 MC 26.4 + NeoForge 26.4.0.34-beta + Complementary Shaders 环境实机验证了命令崩溃修复、热成像、瞄具特效、枪口火光、草/树苗受光最终版（位置随机偏移与背面剔除）；这些实机结论覆盖的是 26.4 R1 / hotfix 继承代码路径。
- **BURST 第二轮**：本地构建/回归与真实 `ShootKey.java` 10 场景测试通过；维护者实机复测 BURST 连发/点射节奏未发现问题。

## 尚未验证 / 边界

- 未做完整专服 L0–L3 矩阵；
- 未做 REI / Shoulder Surfing / Controllable / Carry On / Punchy / Vulkan / 多人压力 / HUD3 专项实机；
- Iris 1.12.x 仅在已测 Complementary 场景下有实机结论，不保证所有 shader pack 组合；
- 本轮 BURST 重发未新做完整游戏内/专服/GPU/光影实机。

## 相关入口

- 根 [`README.md`](../README.md) · [`COMPATIBILITY.md`](../COMPATIBILITY.md) · [`GUNPACKS.md`](GUNPACKS.md) · [`MESH_LOADER.md`](MESH_LOADER.md) · [`DEDICATED_SERVER_TEST.md`](DEDICATED_SERVER_TEST.md)
- 历史证据：[`docs/README.md`](README.md) 所列归档目录（冻结）
