# TaCZ: Renovated 26.3 文档索引

当前版本：`1.2.0+neoforge.26.3.R1`（未发布候选；构建与实机验收尚未完成）。
26.2 的工作包记录和发布清单保留为历史档案，不能作为 26.3 的验证结果。

一条总纪律：**不要把冻结记录当成当前状态，也不要把工作包过程写回根 README。**
当前口径以“开发与发布”这一节为准；带日期的文件是档案，原则上写完不改结论。

## 用户文档

| 文档 | 用途 |
|---|---|
| [`../README.md`](../README.md) | 支持环境、安装、功能边界和入口导航 |
| [`../COMPATIBILITY.md`](../COMPATIBILITY.md) | 可选 Mod 与图形后端的逐项状态 |
| [`GUNPACKS.md`](GUNPACKS.md) | 枪包双端安装、重载、版本谓词与故障判读 |
| [`DEDICATED_SERVER_TEST.md`](DEDICATED_SERVER_TEST.md) | 专服搭建和 L0-L4 多人验收 |
| [`MESH_LOADER.md`](MESH_LOADER.md) | 内置 TML：机制、配置、枪包用法、验证清单 |
| [`../LICENSES.md`](../LICENSES.md) | 代码、资源与依赖许可（含 TML 来源与声明） |

## 开发与发布

| 文档 | 用途 |
|---|---|
| [`DEVELOPMENT.md`](DEVELOPMENT.md) | JDK/Gradle、构建、运行、源码权威和验证纪律 |
| [`PORTING_STATUS.md`](PORTING_STATUS.md) | 当前候选真实状态与剩余闸门 |
| [`handoff/BACKPORT_120_FROM_263_20261203.md`](handoff/BACKPORT_120_FROM_263_20261203.md) | 1.21.11 / 26.1.2 / 26.2 NeoForge 移植建议、跨加载器边界及三线验收矩阵 |
| [`lineage/porting-120/README.md`](lineage/porting-120/README.md) | 五线全树盘点、API 取证、CI、jar 审计、许可及验收共用手册 |
| [`1.21.11 移植教程`](lineage/porting-120/PORT_1_21_11.md) / [`26.1.2 移植教程`](lineage/porting-120/PORT_26_1_2.md) / [`26.2 移植教程`](lineage/porting-120/PORT_26_2.md) | 已有 NeoForge 目标线分别对照 26.3 与对应 Fabric 姊妹线；26.2 从已有候选增量审计 |
| [`26.4 新线教程`](lineage/porting-120/PORT_26_4.md) / [`26.4.1 新线教程`](lineage/porting-120/PORT_26_4_1.md) | 尚无 NeoForge 长期分支时的经授权启动方案；分别记录目标 API 与版本差异 |
| [`RELEASE_CHECKLIST.md`](RELEASE_CHECKLIST.md) | 26.2 R2 历史发布清单（归档），不是当前 26.3 验收表 |
| [`../CHANGELOG.md`](../CHANGELOG.md) | 对外版本变更；26.3 1.2.0 R1 为当前未发布候选 |
| [`../AGENTS.md`](../AGENTS.md) / [`../CHARTER.md`](../CHARTER.md) | AI/人类协作规则与洁净室红线 |

## 子系统口径

| 文档 | 用途 |
|---|---|
| [`MESH_LOADER.md`](MESH_LOADER.md) | 内置 TacZ Mesh Loader：第 0/1/2 步机制、配置表、验证清单 |

## 档案：调查（冻结，供谱系与回归定位）

`investigations/` 下是工作包证据与路线图，**只追加不改结论**：

| 文件 | 内容 |
|---|---|
| `WP262_0_EVIDENCE.md` → `WP262_5_EVIDENCE.md` | 26.2 六个工作包证据（transfer API、build skeleton、非渲染 API、Feature Rendering/ocular mask/Iris/Vulkan、可选 Mod、发布准备） |
| `WP01_EVIDENCE.md` … `WP07_LRTACTICAL_PLAN.md` | 26.1.2 历史证据与 LR 计划 |
| `TML_PERF_DIRECTIONS_2026_08_29.md` | Mesh Loader 性能路线图，第 2 段 GPU 烘焙的依据 |

## 档案：同步与取证记录

`records/` 下记录某一 commit、环境或用户回执。与姊妹分支
`TaCZ_Refabricated_Unofficial` 的四轮同步取证按时间编号：

- `REFAB_SYNC_01A04E96_20260830.md` / `_R2_20260830.md` / `_R3_20260831.md` /
  `_R4_20260831.md` —— 一轮一份，含「搬了什么 / 不搬什么 + 理由 / 回单」；
- `REFAB_SYNC_0105E3E_R5_20260902.md` —— 对 Fabric 26.2 线 tip `dee2578d` 的第五轮
  同步（mesh 枪身开镜裁剪、PIP 镜内世界表、开镜距离补偿、纹理预解析等）；
- `REFAB_SYNC_PUTAWAY_KEEP_R6_20260902.md` —— 对 Fabric 26.2 线 tip `a408eb00`
  （PR #87）的第六轮同步（收枪 `keep()` 动画修复 + 守卫语义修正 + 调用点判定）；
- `REFAB_SYNC_HAND_ZROT_20260913.md` —— 对 1.21.11 姊妹线 `469f646` 的同步
  （第一人称手部错位：中和 vanilla 1.21.9+ 手臂 `zRot=±0.1`；HMI 兼容登记未做；
  版本号升 `R3-hotfix2`）；
- `SYNC_SIBLING_0105E43_20260901.md` —— 对 1.21.11 姊妹线的等价移植对照；
- `BUG_MESHGUNBODY_SCOPE_CLIP_RERENDER_20260902.md` —— 「高模枪身开镜不被孔径裁切」
  的根因时序、误判与回滚、帧快照修法全记录；
- `REFAB_SCOPE_PIP_SYNC_20260830.md`、`REFAB_SCOPE_PIP_FPS_DECAY_20260829.md`
  —— PIP 同步取舍与帧率衰减调查；
- `SCOPE_MASK_HULL_SLOPESPACE_20260827.md`、`SCOPE_IRIS_VIEWLAG_AUDIT_20260826.md`、
  `SCOPE_RING_IRIS_OVERLAY_20260830.md` —— 目镜掩码与光影的三份取证；
- `RECIPE_VIEWER_SYNC_262_20260908.md` —— JEI / REI 默认弹药工作台配方与 Ammo Query
  的 native recipe-sync 时序、REI null-entry 根因、修复与待验收矩阵；
- `SISTER_SYNC_120_263_20261203.md` —— 1.2.0 同步范围、API 证据与未完成验证；
- [`SISTER_263_UPDATE_1E7D2FA_20261203.md`](records/SISTER_263_UPDATE_1E7D2FA_20261203.md) —— 姊妹 44 个提交的路径清单与选择性阶段记录；
- [`SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md`](records/SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md) —— 后续 LR 资源、事件语义、隔离测试与未验证边界；
- [`THERMAL_EXPERIMENT_OPT_IN_20261203.md`](records/THERMAL_EXPERIMENT_OPT_IN_20261203.md) —— 热像光影补偿实验记录（R1 重发布后已默认开启）、配置、遮挡反例与待验边界；
- `SISTER_SYNC_263_20261027.md` —— 26.3 NeoForge R1-hotfix3 候选的工作台、雕像、标靶档案/皮肤
  移植、上游证据、版本决策和未完成的实机验收；
- `SISTER_SYNC_12111_FOLLOWUP_20261027.md` —— 1.21.11 后续的异常工作台配方校验、旧客户端同步过滤与 Carry On 拾取顺序修复的 26.3 移植记录；
- `SERVER_TEST_*.md`、`BRANDING.md`、`RELEASE_CHECKLIST_26_2_R1.md` —— 实测回执、
  品牌决策与 R1 归档清单。

若版本仅重新定名，应在记录中追加命名说明，不应伪造当时实际运行的版本字符串。

## 给姊妹分支的回单

`handoff/` 下是**写给其他版本线或姊妹仓维护者**的文档：只讲机制与证据，不贴代码。
Fabric 与 NeoForge 的加载器表面不同不代表游戏语义不同；回单写清「加载器差异还是
真功能差异」，并分别列出目标线、固定基线与未完成的验证。

## 工程与 CI

`ci/` 是**待上线稿的暂存区** —— 沙箱的 GitHub App 没有 `workflows` 权限，推不进
`.github/workflows/`，新配方先落在这里，由项目成员上线。上线状态与逐项操作见
[`ci/README.md`](ci/README.md)。

| 配方 | 作用 | 状态 |
|---|---|---|
| `compile-check.yml` | 编译验证闭环；日志经 Contents API 写回 `build-reports/compile-java.log` | 改动待上线（跳过纯文档提交） |
| `changelog.yml` | **收尾用**：按提交前缀生成 CHANGELOG 条目草稿（见下） | **待上线**（`.github/workflows/` 下还没有） |

## 收尾流程（每版必做）

1. 跑 `bash scripts/check_release_consistency.sh --strict`，`gradle.properties`、README、CHANGELOG 与当前状态页的版本号必须一致；
2. 生成条目草稿：
   `bash scripts/generate_changelog.sh <since-ref> --version 1.2.0+neoforge.26.3.R1`
   （或在 Actions 里手工触发 `changelog` workflow，产物可下载）；
3. **人工核对草稿** —— 脚本只按 `feat/fix/docs/...` 前缀归类，不负责判断机制描述
   是否准确，也不负责补「谁在什么时候实机验证过」；
4. 并入 `CHANGELOG.md`，并把 `RELEASE_CHECKLIST.md` H 节的收尾项勾掉。

写不下的结论才进 `records/`；**禁止把未实机验证的结果写成 PASS。**
