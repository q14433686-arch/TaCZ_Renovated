# 移植状态

目标版本：Minecraft **26.2** + NeoForge **26.2.0.64**（release）。
当前发布版本：**1.2.0+neoforge.26.2.R1**（2026-12-25 发布 / 2026-12-26 重发，tag `26.2的mod文件_1.2.0_R1`）。
状态：**1.2.0 R1 已发布（2026-12-26 重发：合并原 R1 基线、原 R2 的 LR 全量模块 + 12-25 渲染修复，以及
枪口粒子/准星选项、`%rangefinder%`、Cloth 配置/三语键、热成像世界捕获与火光辐射开关热修）；
1.1.8 系列的 R3-hotfix4（2026-10-27）、R3-hotfix / R3 / R2 / R1 / R1-hotfix 亦已发布。**
1.2.0 R1 的历史验证基线为 2026-12-25 GitHub Actions 对 `arena/262-lr-full` 头 `e19c3f99` 的
`consistency` / `compile-check` / `build` 全绿（Java 25 完整构建 + 全部 check 门禁 +
NeoForge JUnit `:test`，含 `lrtactical.mixins.json` 应用成功）与本地静态门禁通过；
本次重发由新 tag 的 GitHub Actions 重新执行构建与发布门禁。**本轮没有重新做游戏内实机测试**，
原 R2 合并的 LR 全量模块、渲染修复与后续热修只到构建/静态验证。
原 R1 于 2026-12-21 的实机证据（JDK 25 clean build、独立专服启停、单人 AKM/M870 交互、
独立专服 + 客户端 `MPDev` 的 AKM 换弹/开火冒烟）继续证明 TaCZ 核心路径，不能代表后续新增内容；
证据与精确范围见 [运行时回迁与实机验收记录](records/RUNTIME_BINDING_BACKPORT_262_20261221.md)。
本页其余矩阵中未跑项仍不标为 PASS。

> 最后更新：2026-12-26（1.2.0 R1 重发：合并 LR 全量模块、12-25 渲染修复、26.2 API 适配与热修；
> 本线坑记录见 [`PITFALLS_26_2_20261225.md`](records/PITFALLS_26_2_20261225.md)）。
> 本文只记录诚实状态；README 不作为逐包进度日志。

## 26.2 工作包

| 工作包 | 已落地 | 尚缺验收 |
|---|---|---|
| WP-262-0 transfer 卫生 | `IItemHandler` for-removal 调用迁到 `ResourceHandler<ItemResource>`；删除死屏幕 | R1 最终 compile warning 复核 |
| WP-262-1 构建骨架 | MC 26.2 / NF 26.2.0.64 / Java 25 | LR-integrated R1 clean build / L0 / L1 |
| WP-262-2 非渲染 | Gui/HUD/AT；R1 network/getName 回流；LR payload/reload/dedicated 接线 | 当前 HEAD L2/L3/L2.5 |
| WP-262-3 渲染 | stage-boundary ocular mask、Feature/PiP/Gizmo/hand API、Iris bridge | OpenGL/Iris/Vulkan 完整 GPU 矩阵 |
| WP-262-4 可选兼容 | 26.2 坐标重钉、Carry On 2.11、FPM/NEA dormant bridge、Punchy 让出 mixin、矩阵文档 | `COMPATIBILITY.md` 全部游戏内项目 |
| WP-262-LR | 1.2.0 R1（原 R2 合并）：26.3 全量 LR（144 Java 类 + `src/lrtactical_assets` 273 文件 + 主资源 34 文件，`lr2` 协议）合入，tacz 侧接线与 26.2 专属 API 适配；12-25 渲染修复与枪口粒子/准星/火控热成像/配置热修一并合入 | LR 单机、专服、多人、内容包专项（本轮未实机） |
| WP-262-5 发布准备 | README/CHANGELOG/LICENSES/状态文档 | 原 1.2.0 R1 的构建、审计、专服与单/联机冒烟已落档；后续新增内容与完整 L0–L4/可选矩阵仍未全跑 |
| WP-262-6 1.2.0 移植 | 供体 1.2.0 全量语义（枪包覆盖层/分片同步、弹药源与卸弹、变体与适配器、OEM、计时、默认包）+ 运行时绑定/重入修复 + 30 组离线夹具 | clean build 与离线门禁通过；已做专服/单人/联机 OpenGL 冒烟；完整 L0–L4、Iris/Vulkan、默认包全矩阵未全跑 |

基础证据：`docs/investigations/WP262_0_EVIDENCE.md` 至 `docs/investigations/WP262_5_EVIDENCE.md`。LR 前滚证据：
`docs/records/LR_R1_SYNC_26_2_20260822.md`。

## 已有 PASS 的适用范围

用户曾对 LR 合入前的 26.2 核心候选报告 build、L0-L3 **PASS**；冻结回执：
`docs/records/SERVER_TEST_20260821_262_R1.md`。该结果继续证明原有 TaCZ 核心逻辑，但不能
代表当前增加 LR 代码/资源/AT/mixin/payload 后的完整 artifact。

26.1.2 R1 尖端 `6020a5cf1dd02c356f797557f6323b0d430b75e1` 的 LR 层已有用户单机与
专服 PASS。它是此次前滚的稳定源基线，不是 26.2 实测结果。

## 版本基线

- **26.2 1.2.0 R1 重发（2026-12-26，tag `26.2的mod文件_1.2.0_R1`）**：累计包含原 R2 的 LR 全量模块（144 类 + ARR 资源根 + `lr2`）、12-25 渲染修复（剪枝植物受光 `state.getOffset`、`SURFACE_MODEL` 背面剔除、热像深度补偿默认 `true` 且被消费）及后续热修（枪口粒子/准星、`%rangefinder%`、Cloth 配置/三语键、热成像世界捕获、火光辐射开关）；26.2 API 差异见 `PITFALLS_26_2_20261225.md` §4/§8。
- **26.2 1.2.0 基线（2026-12-25，原 R1）**：全量移植姊妹 Fabric 26.2 线的
  1.2.0（供体 `1b4af9f`→`67c05f32`，成品 `1.2.0+fabric.26.2.R1`）。Mod 自身版本由
  `1.1.8` 升到 `1.2.0`；枪包 `dependencies.tacz` 自此按 1.2.0 比较，并按 MC 版本分层。
  实际改动量（相对 R3-hotfix4）：Java 161 文件 +7,385/−1,112、resources 140 文件
  +2,683/−172、默认枪包 3,322→4,184 文件、测试夹具 30 组。**NeoForge 26.2 的库存层
  与 GUI 层做了再适配**（`ResourceHandler`/`VanillaContainerWrapper`/`Transaction`、
  `GuiGraphicsExtractor`），不是照搬供体的 1.21.11 写法。逐项对照、保留/不搬清单与未测
  矩阵见 `docs/records/SISTER_120_PORT_262_20261027.md`。
- **26.2 R3-hotfix4（2026-10-27 发布）**：R3-hotfix3 + 方块与标靶修复（工作台掉落交回
  战利品表并修正 B 型创造模式判据、雕像持枪改由 `preRemoveSideEffects` 掉落、标靶主人改用
  `ResolvableProfile` + 异步 `PlayerSkinRenderCache`），同步自本仓库 1.21.11 线 `c3dd078`；
  编译门待 CI 回写、实机未验，见 `docs/records/SISTER_SYNC_262_20261027.md`。
- **26.2 R3-hotfix3（未发布，2026-09-13）**：R3-hotfix + 第一人称手部错位修复
  （中和 vanilla 1.21.9+ 手臂 `zRot=±0.1`，同步自 Fabric 1.21.11 线 `61ab4a0`）。
- **26.2 R3-hotfix（2026-09-09 发布）**：R3 + Iris scope-mask Fix-A / JEI·REI 枪匠台配方与
  Ammo Query / 移交单可见 bug 四项。
- **26.2 R3（2026-09-07 发布）**：R2 + string 库热修 / 创造搜索 / 死处理器接线 / mesh 裁剪时序；从完整 26.1.2 R1 前滚，不是重写。
- **26.1.2 R1（完整功能基线）**：LAN、真实专服、枪包及 LR 单机/专服专项实测通过；
  其 PASS 不能自动继承为 26.2 PASS。
- **Beta-1 / b9de5e0 / r1–r30**：历史或不含 LR 的中间基线，不再作为完整起点。

## 当前明确边界

### 图形后端

- OpenGL ocular mask：stage-boundary target / body-reticle-viewmodel clip 已接入，**未 GPU 实测**。
- OpenGL + Iris 1.11.2：per-draw uniform bridge 已接入；2026-09-09 以
  `ShaderCreator#link` 内 fragment `createShader` 的 `@ModifyArgs` 取代旧的全程序/
  跨方法桥，默认 `HAND_ONLY`，另有 `ALL` / `OFF` 对照与 per-program sampler-unit
  安全层。用户 2026-08-26 的「高倍目镜未裁」是旧实现的历史反馈，不能用来判定
  Fix-A；JDK 25 CI `compileJava` + full build 已通过，仍待实机三档矩阵。见
  `docs/records/REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md`。
- 开镜视角滞后：给 `xBob` 乘瞄准系数被用户与姊妹仓两边否决，已回到官方未缩放
  `* 0.1`。高倍/组合镜症状仍在。同一审计文档。
- Vulkan：设置 `config/fml.toml: earlyWindowControl=false` 后用户启动 **PASS**；低倍准星
  mask 报告 FAIL，已拆分 reticle/body mask 状态修复，当前 HEAD 待复测。
- 其他 shader replacement / Aperture：没有已核 bridge 时未掩码回退。

### LRTactical 内置层

已落地：

- throwable / melee / detonator / consumable；
- explode / sticky / smoke / stun / effect-cloud；
- LR index/data/recipe/filter/Lua、`lr1` payload、登录/重载同步；
- tooltip、使用进度 HUD、分类冷却、耳鸣与动态物品/实体渲染；
- 26.2 `SimpleParticleType`、即时药效、item model、GuiGraphicsExtractor/SoundEngine mixin
  与 `Player#canCriticalAttack` AT 适配。

明确不含：flash_shield 与原作 ARR 美术。当前状态是 **source/API 已核，26.2 未实测**。

### 可选 Mod

所有发布文件、source commit、pin 与未实测标记见根目录
[`COMPATIBILITY.md`](../COMPATIBILITY.md)。当前没有任何 26.2 可选兼容项被标记为用户 PASS。

## 发布阻塞项

以下为后续版本尚缺的完整验收矩阵；R1 只宣告
[实机验收记录](records/RUNTIME_BINDING_BACKPORT_262_20261221.md) 中实际跑过的范围：

1. 当前 R2 候选：JDK 25 clean build、L0、Mod List 与 `Done`；
2. 当前 artifact：L2 生产专服、L3 双客户端与 L2.5 枪包专项；
3. LR 专项：单机/专服的同步、tracking、冷却、近战、投掷、烟雾/闪光及 LR 内容包；
4. 客户端：无可选 Mod 的完整枪械/资源回归；
5. GPU：OpenGL、Iris、Vulkan scope-mask 矩阵；
6. `COMPATIBILITY.md` 可安装项目逐行用户实测或继续明确“未实测”；
7. 发布 jar 的 metadata/license 与对应源码 tag/归档一致性最终复核。
