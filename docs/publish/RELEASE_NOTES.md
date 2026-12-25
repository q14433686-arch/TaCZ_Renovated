**环境：Minecraft 26.2 · NeoForge 26.2.0.64 · Java 25 · 无必装前置 · 具体支持范围以当前发布文件的兼容性标签为准**

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 问题请报本仓库 Issues，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.26.2.R1`
- **发布 tag**：`26.2的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.26.2.R1.jar`（由本 tag 在 GitHub Actions 用 Java 25 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.2>（GPL-3.0-only；默认枪包 CC BY-NC-ND 4.0）
- **姊妹项目（Fabric 26.2）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>

### 这是什么

TaCZ（Timeless & Classics Guns: Zero）面向 Minecraft **26.2 / NeoForge** 的非官方移植。
本版 `1.2.0` 把本线从 1.1.8（`R3-hotfix4`）升到 1.2.0：全量移植姊妹 Fabric 26.2 线的
1.2.0 游戏语义与默认枪包，同时保留 26.2 线自己的 NeoForge 注册、事件、配置、渲染与网络入口。
**这不是 1.21.11 / 26.3 / 26.4 线**：各线的 Java、NeoForge、渲染管线与验证状态不同，请按版本表选包。

### 本次更新（相对 26.2 1.1.8 `R3-hotfix4`）

| 方面 | 本次改动 |
|---|---|
| **1.2.0 内容基线** | 按 Fabric 26.2 姊妹线 `1b4af9f`→`67c05f32`（成品 `1.2.0+fabric.26.2.R1`）全量移植：枪包按 MC 版本分层的资源覆盖层与确定性优先级、跨包过滤、附件标签分层合并、旧配方迁移与损坏语言资源恢复、可选 gzip 分片同步与 v2 扩展 schema 协商；自定义弹药源（`AmmoSourceRegistry`）与快捷卸弹；附件变体与槽适配器、OEM 数据模型与改装界面虚拟默认件；暂停感知计时、装弹/拉栓退出瞄准、库存冷却、工作台材料按全体需求规划扣除；1.2 默认枪包（4,184 文件）。 |
| **运行时绑定 / 重入修复** | 持枪动作绑定到实际 `ItemStack` 与 draw 代次：切枪事件、自定义弹药源、Lua 或脚本回调同步换栈/重抽时，旧动作不再作用于新枪；Lua 错误只暂停当前持枪脚本，下一次 draw 恢复；零容量/满仓 FUEL 换弹不误扣燃料；服务端循环任务改用暂停感知 `GunTime`，支持递归调度、停服清理与有界追赶。 |
| **散弹可用性查询事务修复** | `AmmoSourceRegistry.hasAmmo` 对普通散弹的提取探测改用 try-with-resources 事务（有外层事务则嵌套子事务，否则开根事务；不提交，正常或异常退出都会关闭并回滚暂存扣减），不再遗留根事务或暂扣弹药。 |
| **渲染 / 界面 / 可选模组** | 26.2 的 PIP、目镜掩码、mesh 枪模、Iris 桥与可选 Mod 适配（Cloth Config、PAL、Controllable、SSR、JEI/REI、Carry On、First-person Model、Punchy! 等）随 1.2.0 供体刷新；GUI 高模作用域改为精确绘制作用域（`RenderDistance` 的 `beginScreenItemDraw`/`endScreenItemDraw` + `ScreenRenderTracker`）；工作台材料悬停提示与图标轮换共用同一候选下标。 |
| **NeoForge 26.2 API 再适配** | 库存层使用本线的 `ResourceHandler<ItemResource>`/`VanillaContainerWrapper` + `Transaction`（不是照搬供体的 `IItemHandler`/`InvWrapper`）；`GuiGraphicsExtractor`、`Minecraft#screen`→`gui.screen()`、`ClientGunTime` 等本线既有 26.2 写法全部保留；未引入供体 1.21.11 独有的 mixin 与夹具。 |
| **构建 / 测试** | 移植供体的 30 个离线测试夹具（`tests/sister-*`、`tests/resource-layers`、`tests/gunpack-sync\|wire`、`tests/material-allocation` 等）并接入 `check`；新增 NeoForge/JUnit 的 `OemItemComponentTest` 与 `verifyOemComponentTestResults` 门禁；新增 26.2 专用 jar 内容审计器与变异测试。 |

### 本线与姊妹 Fabric 26.2、1.21.11、26.3 线的差异（发布口径）

- **加载器与 Java**：本线是 **NeoForge 26.2（`26.2.0.64`）+ Java 25**，无硬依赖，不需要 Fabric API；1.21.11 线是 Java 21 + NeoForge 21.11.x；26.3 线是 NeoForge 26.3 beta。
- **渲染管线**：本线保留自己的 PIP / 目镜 mask / Feature Rendering 结构，不套用 26.3 线的 RenderPearl / Iris 阶段描述符；Iris 桥与光影仍属**未在本轮实机复测**范围。
- **LRTactical**：本线内置 LR 的 **109 个源码文件**（投掷物 / 近战 / 起爆器 / 消耗品四类物品与客户端反馈）；**原作 ARR 美术不打包**，也不是官方 LR 内容包；`flash_shield` 等 26.3 R2 才补齐的 LR 资产与模块不在本版范围内。
- **枪包谓词**：`1.2.0` 是 SemVer 核心；`dependencies.tacz` 从本轮起按 **1.2.0** 比较，声明 `>=1.1.8` 的枪包照常匹配（build metadata 不参与排序），把上限锁在 1.1.x 的枪包会被判为不匹配；裸版本谓词被当作精确要求。
- **同步 / 存档**：第三方 `saveToFile()` 同步键与旧存档迁移矩阵未在本轮重跑，升级前备份世界与 `config/tacz*`。

### 验证范围（如实分级）

**已通过（2026-12-21 实机 / 构建证据，源码功能自那以后未改）**
- Temurin JDK 25 clean build（96 个任务）、全部 Gradle `check` / JavaExec / JUnit 门禁通过，真实 jar 内容审计通过；生产 jar SHA-256 `c2601bbf6e9f24fc9db3b4f5092491b37c5cf832f4d2357b174e06c261a172e9`；
- 真实 NeoForge `Transaction` / `SnapshotJournal` 探针覆盖可提取、只读、抛异常、嵌套外层事务和连续查询后扣弹，全部通过；
- Windows 11、AMD RX 7800 XT、OpenGL 3.3、NeoForge 26.2.0.64、无其它可选 Mod：独立专服完成启动与正常停服（枪包 70 枪 / 25 弹药 / 126 附件 / 4 方块 / 215 配方）；
- 生存模式 M870 配 64 发散装 `12g`：HUD `000/0064 → 006/0058`（真实散装弹探测与换弹结算）；
- 独立专服联机 `MPDev` 进服成功：AKM 换弹 `000→030`、开火两次 `030→028`。

**本轮未验证 / 不宣称**
- **Iris / Vulkan / 光影、可选 Mod 全矩阵、完整 L0–L4 专服流程、LR 内容包专项与旧存档迁移矩阵**：本版未重跑；
- 1.21.11 / 26.3 / 26.4 线在 2026-12-23～25 的新修复（例如剪枝植物受光随机偏移与背面剔除、热像深度补偿默认开启、26.3 R2 的 LR 全量模块）**未随本版合入**，见 `docs/records/PITFALLS_26_2_20261225.md`；
- `COMPATIBILITY.md` 中未实测项保持未实测。

源码、逐项修复和截图记录见仓库 `docs/records/RUNTIME_BINDING_BACKPORT_262_20261221.md`
与 `docs/records/AMMO_QUERY_TRANSACTION_HOTFIX_262_20261221.md`。

### 安装

1. 安装 Minecraft 26.2、NeoForge `26.2.0.64` 与 Java 25；
2. 把 `tacz-1.2.0+neoforge.26.2.R1.jar` 放入 `mods/`，无必装前置；
3. 首次启动会把默认枪包释放到游戏目录 `tacz/`；第三方枪包也放在该目录，联机需双端安装同一枪包；
4. 可选 Mod、图形后端与配置说明见仓库 `README.md` / `COMPATIBILITY.md`。

### 反馈

[Issues](https://github.com/q14433686-arch/TaCZ_Renovated/issues) 请附完整
`latest.log`（联机问题请附双端日志）。

### 许可与来源

- 代码 GPL-3.0-only；本 Release 的源码归档即对应源码。
- 默认枪包资源沿用上游 **CC BY-NC-ND 4.0** 声明；嵌入 LuaJ（MIT）、
  commons-math3（Apache-2.0）、SimpleBedrockModel（LGPL-3.0）、
  TacZ Mesh Loader（GPL-3.0，源自 VellEagle/TacZMeshLoader），详见 `LICENSES.md`。
- 谱系：MCModderAnchor/TACZ → Sh1roCu/TACZ-Refabricated →
  TaCZ_Refabricated_Unofficial → 本仓库；LRTactical 代码源自 LesRaisins-Studios
  （GPL-3.0），不包含其 ARR 原作美术。

本项目按“原样”提供，不附带担保。