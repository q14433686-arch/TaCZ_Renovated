# TaCZ: Renovated 26.2 文档索引

当前版本：`1.2.0+neoforge.26.2.R1`（未发布；R3-hotfix4 已发布，见 `PORTING_STATUS.md`）。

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
| [`RELEASE_CHECKLIST.md`](RELEASE_CHECKLIST.md) | **R2** 发布前逐项检查；未全部关闭不得发布 |
| [`../CHANGELOG.md`](../CHANGELOG.md) | 对外版本变更；R2 条目待发布命令 |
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
  版本号升 `R3-hotfix3`）；
- `SISTER_SYNC_262_20261027.md` —— 跟本仓库 1.21.11 线 `c3dd078`（`R3-hotfix4`）的方块与标靶
  修复：工作台掉落交回战利品表、雕像持枪改由 `preRemoveSideEffects` 掉落、标靶主人改用
  `ResolvableProfile` + 异步 `PlayerSkinRenderCache`；含 26.2 与 1.21.11 的唯一偏差（皮肤缓存
  来源）与待测矩阵，版本号升 `R3-hotfix4`；
- `WORKBENCH_PICKUP_CRASH_262_20261027.md` —— 同日第二轮同步（1.21.11 线 `581daaa`）：工作台配方
  整条拒绝（空材料/缺 materials/缺 result）、服务端不再同步被拒原文、消费端防御校验，以及
  Carry On 拾取注入点后移 + 残缺半边拒绝；含对 **Carry On 2.11.0** 源码的逐条核对、本线与
  1.21.11 的 codec 形态差异说明与待测矩阵。
- `SISTER_120_PORT_262_20261027.md` —— 2026-10-27 的 1.2.0 移植批次记录；其中“全量”结论已由 2026-12-10 复核撤回（见下方差距审计）：
  取货点、三方合并（base = 1.21.11 tip）的 17 处冲突裁决逐条表、NeoForge 26.2 再适配清单
  （`ResourceHandler` / `GuiGraphicsExtractor` 等）、默认枪包 3,322→4,185（含 manifest）的增改与保留项、
  明确不搬的六类东西及理由、以及**全部未验的实机矩阵**；版本号 `1.2.0+neoforge.26.2.R1`；
- `SISTER_120_PORT_CI_262_20261027.md` —— 2026-10-27 批次的**本地**回执：沙箱无 JDK、六条 python
  门禁全绿、以及移植过程中被门禁抓到并修掉的 6 个问题（供体缺变体索引、BOM、断言与本线代码
  不同步、1.21.11 专属夹具等）。
- `SISTER_120_PARITY_GAPS_20261210.md` —— 复核并撤回“姊妹 1.2.0 已全量移植”的历史结论；列出当前确认缺失的运行时/玩法功能、静态证据、已跑本地门禁与全量完成条件。
- `CLIENT_SMOKE_CI_20261211.md` —— 26.3 线 headless 客户端验证思路在本线的落地稿记录：boot 级 smoke 边界、依赖装配脚本、client-smoke 工作流暂存、以及明确的未验证范围（world join / GPU / 粒子 / scope 仍未实机，不得写 PASS）。
- `SYNC_SIBLING_0105E43_20260901.md` —— 对 1.21.11 姊妹线的等价移植对照；
- `BUG_MESHGUNBODY_SCOPE_CLIP_RERENDER_20260902.md` —— 「高模枪身开镜不被孔径裁切」
  的根因时序、误判与回滚、帧快照修法全记录；
- `REFAB_SCOPE_PIP_SYNC_20260830.md`、`REFAB_SCOPE_PIP_FPS_DECAY_20260829.md`
  —— PIP 同步取舍与帧率衰减调查；
- `SCOPE_MASK_HULL_SLOPESPACE_20260827.md`、`SCOPE_IRIS_VIEWLAG_AUDIT_20260826.md`、
  `SCOPE_RING_IRIS_OVERLAY_20260830.md` —— 目镜掩码与光影的三份取证；
- `RECIPE_VIEWER_SYNC_262_20260908.md` —— JEI / REI 默认弹药工作台配方与 Ammo Query
  的 native recipe-sync 时序、REI null-entry 根因、修复与待验收矩阵；
- `SERVER_TEST_*.md`、`BRANDING.md`、`RELEASE_CHECKLIST_26_2_R1.md` —— 实测回执、
  品牌决策与 R1 归档清单。

若版本仅重新定名，应在记录中追加命名说明，不应伪造当时实际运行的版本字符串。

## 给姊妹分支的回单

`handoff/` 下是**写给对方维护者**的文档：只讲机制与证据，不贴代码。对方侧是
Fabric 分支，加载器表面不同不代表游戏语义不同 —— 回单一律写清「这条是加载器差异
还是真功能差异」。

## 工程与 CI

`ci/` 是**待上线稿的暂存区** —— 沙箱的 GitHub App 没有 `workflows` 权限，推不进
`.github/workflows/`，新配方先落在这里，由项目成员上线。上线状态与逐项操作见
[`ci/README.md`](ci/README.md)。

| 配方 | 作用 | 状态 |
|---|---|---|
| `compile-check.yml` | 编译验证闭环；日志经 Contents API 写回 `build-reports/compile-java.log` | 改动待上线（跳过纯文档提交） |
| `changelog.yml` | **收尾用**：按提交前缀生成 CHANGELOG 条目草稿（见下） | **待上线**（`.github/workflows/` 下还没有） |
| `client-smoke.yml` | **实机手段（boot smoke）**：26.3 线 headless 客户端验证思路的本线落地稿——客户端在 Xvfb + 软件 GL 下启动、mod 加载、setup 完成、渲染若干帧，`PORT_SMOKE_CLIENT: complete` 标记判 PASS | **待上线**；详见下方 `CLIENT_SMOKE_CI_20261211.md` |
| `build.yml` | **构建稳定性**：Full build 步骤加 `--init-script scripts/ci-central.init.gradle`，避免 Maven Central 429 中断构建 | **待上线**；详见 `docs/ci/build.yml` |

## 收尾流程（每版必做）

1. 跑 `bash scripts/check_release_consistency.sh --strict`，版本号三处必须一致；
2. 生成条目草稿：
   `bash scripts/generate_changelog.sh <since-ref> --version 1.1.8+neoforge.26.2.R2`
   （或在 Actions 里手工触发 `changelog` workflow，产物可下载）；
3. **人工核对草稿** —— 脚本只按 `feat/fix/docs/...` 前缀归类，不负责判断机制描述
   是否准确，也不负责补「谁在什么时候实机验证过」；
4. 并入 `CHANGELOG.md`，并把 `RELEASE_CHECKLIST.md` H 节的收尾项勾掉。

写不下的结论才进 `records/`；**禁止把未实机验证的结果写成 PASS。**
