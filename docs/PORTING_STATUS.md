# TaCZ: Renovated 26.4.1 移植状态

> 最后更新：2026-12-30（按 2026-12-27 `R1-hotfix` 与 2026-12-29 BURST 第二轮同版本重发更新）。`docs/records/`、`docs/investigations/` 等带日期文件是冻结档案；当前口径以本页、根 [`README.md`](../README.md)、[`CHANGELOG.md`](../CHANGELOG.md) 与对应 GitHub Release 为准。

## 当前版本

- **版本**：`1.2.0+neoforge.26.4.1.R1-hotfix`
- **状态**：已发布（2026-12-27 热修；2026-12-29 BURST 第二轮同版本修复重发，版本号与 tag 不变）
- **维护状态**：当前最新版本线，持续更新（不定时）
- **内容基线**：对齐 Fabric 姊妹项目 `1.2.0`（OEM 配件、挂板、HUD3、默认枪包、LRTactical 全量、TML 等）
- **继承关系**：由 26.4 升级到 Minecraft 26.4.1；对照姊妹线 26.4 → 26.4.1 全量 diff（17 个文件、无功能性游戏逻辑改动）核对后，同步版本钉选、枪包转换目标与默认枪包 MC 依赖谓词

## 已完成的验证（如实分级）

- **本地静态与单元门禁**：版本一致性 `check_release_consistency.sh --strict`、一致性方块/配方守卫脚本、热成像 UI 静态测试与 jar 审计测试通过；本地构建与回归测试通过，真实 `ShootKey.java` 10 场景测试通过。
- **GitHub Actions**：`release.yml` 在 Java 25 下重新检出 tag，执行 `gradlew build`、L0 发布门禁（内嵌 luaj / commons-math3、`neoforge.mods.toml` 版本与区间、mixin / AT、一致性 `--strict`）并挂载 jar；分支 `26.4.1` 的 `build` 与 `compile-check` 通过。
- **实机**：**本 26.4.1 NeoForge 包尚未做玩家实机运行与光影实测**；功能正确性继承自已在 MC 26.4 实机验证的 26.4 R1 代码，加上 26.4 → 26.4.1 无 API 逻辑改动的交叉核对与构建/隔离/静态门禁。
- **BURST 第二轮**：本地构建/回归与真实 `ShootKey.java` 10 场景测试通过；维护者实机复测 BURST 连发/点射节奏未发现问题。

## 尚未验证 / 边界

- 26.4.1 专用服务器 L0–L3 完整矩阵（合成、开枪、盾牌受击、食物/药物、JEI 配方、枪包识别与转换的专服实测）未做；
- REI / Shoulder Surfing / Controllable / Carry On 等可选 Mod 运行时兼容矩阵未测；
- HUD3 准星编辑器未做 26.4.1 专项实机回归；
- 面板服、混合服、代理端、Geyser 均未测；
- 本轮 BURST 重发未新做完整游戏内/专服/GPU/光影实机；
- 26.4.1 NeoForge 仍为 beta 通道（基线 `26.4.1.5-beta`），欢迎首批在 NeoForge 26.4.1.5-beta 实机测试的玩家反馈，请附 `logs/latest.log`、Iris 精确构建号与光影包名。

## 相关入口

- 根 [`README.md`](../README.md) · [`COMPATIBILITY.md`](../COMPATIBILITY.md) · [`GUNPACKS.md`](GUNPACKS.md) · [`MESH_LOADER.md`](MESH_LOADER.md) · [`DEDICATED_SERVER_TEST.md`](DEDICATED_SERVER_TEST.md)
- 历史证据：[`docs/README.md`](README.md) 所列归档目录（冻结）
