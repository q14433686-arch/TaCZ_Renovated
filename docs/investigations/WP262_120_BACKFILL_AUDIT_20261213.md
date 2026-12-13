# 26.2 线 1.2.0 回填审计（2026-12-13）

> 本文是**侦察与工作量实测**记录，不是完成声明。所有数字均来自本仓 git 历史与本分支 CI
> （`scratch-diag` 回推的 `build-reports/diag.log`）真实编译输出。

## 1. 问题确认：26.2 的 1.2.0 是"半成品"

`origin/26.2` @ `adced5f`（PR #69「移植姊妹项目 1.2.0 全量」）与两边参照对比：

| 对象 | Java 文件 | `com/tacz/guns` | 说明 |
|---|---|---|---|
| 本线 26.2 `adced5f` | 913 | 774 | 号称已全量移植 1.2.0 |
| 姊妹 Fabric `26.2(main)` @ `0df51ea` | 1288 | 1040 | 1.2.0 R1 权威内容 |
| 本线 `26.3` @ `d429ae8c` | 1201 | — | NeoForge 侧 26.2+1.2.0 |

本线缺失的**整块功能**（在 26.2 与 26.3 均为 0 命中）：

- `client/particle/bedrock/**`（含 `molang` 词法/语法/运行时，92 文件）—— 基岩版粒子引擎
- `block/AmmoStorageBlock`、`GunDisplayCaseBlock`、`GunPegboardBlock` 及其 BE/helper
- `client/gui/ViewTuningScreen`、`TuningColorPicker`、`HudAssignments`、`AmmoStorageScreen`
- `advancement/GunRefitTrigger`、`TargetHitTrigger`、`api/event/common/GunFirePostEvent`
- `client/particle/{NativeMuzzleEffects,MuzzleAttachment,ImpactMarker…}`、`render/light/**`

即：**版本号与资源包升级了，Java 功能层没有搬完**。默认枪包资源反而是齐的（4185 文件）。

## 2. 可用参照

- 本线 `26.3` 分支：NeoForge 写法完整、内容齐全，但整棵树的 vanilla API 是 26.3（`com.mojang.renderpearl.*`、
  `PreparedFrame`、`FirstPersonHandsAndItems`、`ChunkSectionsToRender`、`OitPipelineSet`、`UuidUtil`、
  `Predicate`/`Prediction`、`PackMetadataResources` …）。**不能整树落到 26.2**。
- 姊妹 `26.2(main)`：游戏语义权威，但带 Fabric 表面（`net.fabricmc.*`、FCAP `Storage`/`TransactionContext`、
  `GuiGraphics`、`Environment`），同样**不能直接用**。

> 2026-12-13 本轮曾尝试「refab 全量覆盖」，CI 立刻给出 Fabric 导入错误（`net.fabricmc.*` 不存在）。
> 该路径已回退，勿重试。

## 3. 本轮已实测的结论（可直接复用）

1. **基线可编译性已确认**：`compileJava` 对 913 文件基线在 JDK 25 / NF 26.2.0.64 下 **BUILD SUCCESSFUL**。
2. **26.3 整树落到 26.2 的增量 = 164–200 error**，且错误分布极端：
   - `RenderPipeline/GpuBuffer/RenderPass/ColorTargetState/PrimitiveTopology` 一族：26.2 在
     `com.mojang.blaze3d.pipeline|systems|buffers|textures`，26.3 移到了 `com.mojang.renderpearl.api.*`，
     但**类名/包名并非一一对应**（`CompareOp`、`UniformType`、`BlendFactor`、`TextureViewAndSampler`、
     `BackendRenderPipeline` 在 26.2 根本不存在，需按 26.2 既有写法改写实现，不能只换 import）。
   - 渲染提交链：`PreparedFrame` / `executeSolid` / `ChunkSectionsToRender` / OIT（`OitPipelineSet`）是
     26.3 新增语义，26.2 无对应基座 —— 属 `AGENTS.md §3.8`「上游纪元机制」，**不能"修"，只能按 26.2 重做**。
   - 一堆小改名可机械处理（已实测有效，见下表）。
3. 已实测**可机械处理**的 26.3→26.2 回退（本轮已应用并被 CI 验证过）：

| 26.3 写法 | 26.2 写法 | 规模 |
|---|---|---|
| `stack.rotate(Quaternionf)` | `stack.mulPose(...)` | ~101 处 / 30 文件 |
| `PushReaction.POPPED` | `PushReaction.DESTROY` | 4 |
| `player.drop(s, b, Prediction.X)` | `player.drop(s, b)` | 1 |
| `AbstractPackMetadataResources` / `PackMetadataResources` | `AbstractPackResources` + `openPrimary/openFull` | 3 |
| `net.minecraft.core.registries.codec.HolderSetCodec` | `net.minecraft.resources.HolderSetCodec` | 1 |
| `GunPackSync.BoundedOutputStream` | `io.netty.buffer.MultiBufferOutputStream` | 2 |
| `Block#codec()` 被移除、`TriggerInstance#player()` 新增 | 需逐类补/删 | 4 |

4. 上一轮已验证「机械修复 + 渲染族回退」能把 170 error 压到 **164**，但**压缩不动**的剩余部分
   全是渲染管线/OIT/FirstPerson 语义重写，需要按类重写，不是批量替换。

## 4. 正确的推进方式（建议按此排工作包）

按**最小可编译单元**分批，每批一次 CI 绿：

| 批次 | 内容 | 依赖 | 预估 |
|---|---|---|---|
| A | Molang 引擎（67 文件）+ 去掉 `IEvaluationContext` 依赖 | 自包含 | 小 |
| B | 粒子/枪口效果（`NativeMuzzleEffects`、`MuzzleAttachment`、`ImpactMarker`…） | 需 A + `FlashMaterials` 26.2 版 | 中 |
| C | 方块族（弹药储运/展示柜/挂板）+ VO/菜单/网络消息 + `RegisterCapabilitiesEvent` 接线 | 需 transfer 26.2 化 | 中 |
| D | 触发成就、HUD 分配、视角调校 | 依赖 C | 小 |
| E | 渲染族（scope pipeline / Iris / OIT / 第一人称） | **按 26.2 机制重写**，不可搬 | 大 |

E 批的判定口径依 `AGENTS.md §3.8`：26.3 的 `PreparedFrame`/OIT 语义在 26.2 无基座 → 记「不适用（上游纪元）」，
只有 26.2 本来就有的能力才回填。

## 5. 当前分支状态

- `arena/6363441d-tacz-renovated` 的源码树 = **913 文件、`compileJava` 绿灯**的 26.2 基线
  （内容等同 `e5006ed2`）。26.3 内容树保留在历史 `8f18de33`，可 `git checkout 8f18de33 -- <path>` 按批取件。
- 诊断工作流 `scratch-diag.yml` 已删除（它只是本轮的编译日志回推通道）。
