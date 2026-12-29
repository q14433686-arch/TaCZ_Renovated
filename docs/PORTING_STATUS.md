# TaCZ: Renovated 26.2 移植状态

> 最后更新：2026-12-30（按 2026-12-27 `R1-hotfix` 与 2026-12-29 BURST 第二轮同版本重发更新）。`docs/records/`、`docs/investigations/` 等带日期文件是冻结档案；当前口径以本页、根 [`README.md`](../README.md)、[`CHANGELOG.md`](../CHANGELOG.md) 与对应 GitHub Release 为准。

## 当前版本

- **版本**：`1.2.0+neoforge.26.2.R1-hotfix`
- **状态**：已发布（2026-12-27 热修；2026-12-29 BURST 第二轮同版本修复重发，版本号与 tag 不变）
- **维护状态**：封存线（当前版本可继续使用，Issue 可提交，但不承诺后续更新或修复）
- **内容基线**：对齐 Fabric 姊妹项目 `1.2.0`（OEM 配件、挂板、HUD3、默认枪包、LRTactical 全量、TML 等）
- **加载器基线**：Minecraft 26.2 + NeoForge `26.2.0.64` + Java 25

## 已完成的验证（如实分级）

- **本地/CI 门禁**：构建、JUnit、静态门禁与一致性脚本通过；本地构建与回归测试通过，真实 `ShootKey.java` 10 场景测试通过。
- **玩家实机（历史 R1）**：2026-12-21 在 JDK 25 下完成专服与核心路径实机：合成、开枪、伤害、M870 / AKM 换弹与开火、多人 MPDev 等。该证据覆盖原 R1 核心路径。
- **BURST 第二轮**：维护者实机复测 BURST 连发/点射节奏未发现问题。
- **本轮未做**：后续合入的 LRTactical 全量、2026-12-25 渲染修复与热修未全部重新实机；Iris / 光影未复测；可选 Mod 矩阵、专服 L0–L3 未重跑。

## 尚未验证 / 边界

- 原 R1 实机证据不自动覆盖 LR 全量、渲染修复与热修；
- Iris / 光影与可选 Mod 运行时组合未在本轮复测；
- 热成像深度补偿默认开启（可关）；本线无 OpenGL polygon-offset 热成像路径；
- 封存线不承诺后续更新；
- 本轮 BURST 重发未新做游戏内/专服实机。

## 相关入口

- 根 [`README.md`](../README.md) · [`COMPATIBILITY.md`](../COMPATIBILITY.md) · [`GUNPACKS.md`](GUNPACKS.md) · [`MESH_LOADER.md`](MESH_LOADER.md) · [`DEDICATED_SERVER_TEST.md`](DEDICATED_SERVER_TEST.md)
- 历史证据：[`docs/README.md`](README.md) 所列归档目录（冻结）
