# 批次 2：从姊妹 26.2 线同步 289 个文件（2026-12-06）

## 方法

本次没有「按 26.3 硬改」，而是**取姊妹线（`TaCZ_Refabricated_Unofficial`，Fabric，`minecraft_version=26.2`）
在同一文件上的 26.2 版本**。这样 API 名字、事件、RenderType 渠道天然是 26.2 的，不存在「猜 26.2 有没有这个符号」。

三方比对（`git ls-tree` 的 blob 哈希，不是行数估计）：

| 集合 | 数量 |
|---|---|
| 本线 `HEAD` 的 `src/main/**/*.java` | 915 |
| 26.3 的同类文件 | 1187 |
| 26.3 有、本线没有（`missing`） | 296 |
| 两边都有但内容不同（`differ`） | 340 |
| 上述 636 个候选中，**姊妹 26.2 副本与 26.3 逐字节相同** | **290** |
| 其中与加载器无关（无 Fabric API） | **289** → 本批直接同步 |

剩下 347 个不是「漏了」，而是分属下面三类，需要逐文件改，不能整份覆盖。

## 本批实际改动

1. **289 个文件**从姊妹线 26.2 副本同步（唯一跳过的 `cn/sh1rocu/.../core/PolyMeshSupport.java` 是 Fabric API）
   → `docs/records` 之外的全部 Molang / 粒子 / 第一人称 / 瞄具渲染等。
2. `SnowstormMaterials`、`MolangContext`、`ObjectProperty` 用 26.2 版：去掉 `renderpearl`、`OitPipelineSet`、
   `IEvaluationContext`（26.2 的 MAE 1.1.1 没有该接口），恢复 `com.mojang.blaze3d.pipeline.*`。
3. `WorldEmitterManager`：26.3 的 `SubmitCustomGeometryEvent` + `LevelRenderState` 在 26.2 **不存在**。
   改为 `RenderLevelStageEvent`（`Stage.AFTER_PARTICLES`）+ `event.getCamera().getPosition()`，
   仍走 `SubmitNodeCollector#submitCustomGeometry`。语义是「同一帧、粒子之后提交」，原因见下文「未验证项」。
4. `GunTime.nextEpoch()` 新增加：26.3 的 `resetEpoch()` **会先取消暂停**，26.2 旧调用点
   `ClientGunTimeLifecycle#onClone` 要的是「只作废 epoch、不动暂停」。若直接映射到 `resetEpoch`，
   玩家死亡重生/切维度会偷偷解除暂停。`ClientGunTime.invalidateEpoch()` 因此映射到 `nextEpoch()`。
5. 许可：`LICENSES/SimpleBedrockModel-{LGPL-3.0.txt,NOTICE.md}` 入库（LGPL-3.0 是 GPL-3.0 的补充条款，
   二进制必须随附正文），`processResources` 把 `LICENSE` 与 `LICENSES/` 一并打进 `META-INF/licenses/`。

## 验证

- **CI `compile-check`**：见本批次推送后的 `build-reports/compile-java.log`；本轮记录**以 CI 输出为准**，
  不在本地宣称通过。上一批（`57ae0ae8`）CI 暴露了 `ClientGunTime.invalidateEpoch()` 缺失——
  本地「语法扫描」看不出来，这就是必须让 CI 当关口的原因。
- **隔离契约测试**：`molang` 11/11、`core` 1/1（`tests/isolated/README.md` 有复现命令）。
- **尚未做**：完整 `./gradlew build`、专服 L0–L3、实机、GPU/Iris、JEI/REI、4176 文件包审计。

## 明确没做 / 不做（不要写成已修复）

- `FirstPersonHandsAndItems`、`PreparedFrame`、`executeSolid`、`OitMaterials`、`renderpearl` 系：
  26.2 无对应 API。相关文件（约 43 个）仍按 26.2 既有实现，**不是**移植完成。
- `DamageCooldownUtil` 在 26.2 上就是 `invulnerableTime = 0`；**不要**移植
  `LivingEntityDamageCooldownAccessor` mixin（26.2 没有 `damageCooldownTime`）。
- 热噪声/Iris 史莱姆暗面、PIP 与粒子排序、5 个合成 XFAIL、4 个重载 Lua 文件的 CC BY-NC-ND 范围：
  状态不变，不得声称已修。
- 姊妹线 26.2 的 `WorldEmitterManager` + `MolangContext` 已证明 `SubmitNodeCollector#submitCustomGeometry`
  在 26.2 存在；但**26.2 是否允许在 `RenderLevelStageEvent` 里提交**（而非 26.3 的专用 submit 事件）
  只在编译层验证过，**未实机验证**。若实机出现「粒子不显示/错帧」，这是第一个要查的点。
