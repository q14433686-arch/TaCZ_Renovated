**Minecraft 26.2 · NeoForge 26.2.0.64 · Java 25 · 无必装前置**

> **非官方社区移植**：本项目不是 TaCZ 官方发布，未获 TaCZ Dev Team 审核或背书。
> GPL-3.0 源码开放；问题请报本仓库 Issues，不要打扰原作者。

### 本次发布：TaCZ: Renovated 1.2.0 R1-hotfix（26.2 / NeoForge）

本版把 NeoForge 26.2 线从 1.1.8 系列升到 **1.2.0**，全量移植姊妹 Fabric 26.2
的 1.2.0 游戏语义，并合入 2026-12-21 的运行时绑定与重入边界修复。**R1-hotfix
取代同日较早、已撤回的 R1**：修复普通散弹可用性查询未关闭 NeoForge 根事务的问题。

#### 主要更新

- **热修（必升）**：`AmmoSourceRegistry.hasAmmo` 对普通散弹的提取探测改用
  try-with-resources 事务：已有外层事务时嵌套子事务，否则开根事务；不提交，正常或
  异常退出都会关闭并回滚暂存扣减。修复 R1 中可能暂扣一发散弹、遗留根事务并阻止
  后续事务的缺陷，同时保留外层事务自己的修改。
- **1.2.0 枪包与同步**：按 Minecraft 版本分层的资源覆盖层、确定性优先级、跨包过滤；
  附件标签分层合并；旧配方迁移与损坏语言资源恢复；可选 gzip 分片同步与 v2 扩展
  schema 协商。
- **自定义弹源与快捷卸弹**：`AmmoSourceRegistry` 可注册外部弹源；扩展附件、槽适配器
  与 OEM 虚拟件；快捷卸弹走服务端结算，退款/拒绝时保留枪内弹药。
- **玩法与工作台**：暂停感知计时、装弹/拉栓退出瞄准、库存冷却；工作台材料按全体
  需求规划扣除，同一材料格不重复扣料；多方块与配方同步修复。
- **渲染与兼容**：26.2 的 PIP、目镜掩码、mesh 枪模、Iris 桥与可选 Mod 适配随 1.2.0
  供体更新；默认枪包更新到 1.2.0。
- **本轮运行时加固**：持枪动作绑定到实际 `ItemStack` 与 draw 代次；弹源、Lua 或事件
  回调同步切枪/重抽时，旧换弹、拉栓、射击、卸弹、近战与周期任务不会继续作用于新枪；
  Lua 错误只暂停当前持枪脚本，下一次 draw 恢复；零容量 FUEL 换弹不扣燃料；服务端
  循环任务处理递归调度、停服清理与有界补跑，同时保留 26.2 原有网络/换弹时间戳语义。

#### 验证范围（如实分级）

- ✅ Temurin JDK 25 clean build（96 个任务）与全部 Gradle `check` / JavaExec /
  JUnit 门禁通过，真实 jar 内容审计通过。
- ✅ 真实 NeoForge `Transaction` / `SnapshotJournal` 探针覆盖可提取、只读、抛异常、
  嵌套外层事务和连续查询后扣弹；全部通过。
- ✅ 生产 jar（SHA-256 `c2601bbf6e9f24fc9db3b4f5092491b37c5cf832f4d2357b174e06c261a172e9`）
  在 Windows 11、AMD RX 7800 XT、OpenGL 3.3、NeoForge 26.2.0.64、无其它可选 Mod 环境：
  独立专服完成启动与正常停服（枪包 70 枪 / 25 弹药 / 126 附件 / 4 方块 / 215 配方）；
  生存模式 M870 配 64 发散装 `12g`，HUD `000/0064 → 006/0058`（真实散装弹探测与
  换弹结算）；独立专服联机 `MPDev` 进服成功，AKM 换弹 `000→030`、开火两次
  `030→028`。
- ⚠️ 本轮未重跑：Iris / Vulkan / 光影、可选 Mod 全矩阵、完整 L0–L4 专服流程、
  LR 内容包专项与旧存档迁移矩阵。`COMPATIBILITY.md` 中未实测项保持未实测。

源码、逐项修复和截图记录见仓库
`docs/records/RUNTIME_BINDING_BACKPORT_262_20261221.md` 与
`docs/records/AMMO_QUERY_TRANSACTION_HOTFIX_262_20261221.md`。

### 安装

1. 安装 Minecraft 26.2、NeoForge `26.2.0.64` 与 Java 25；
2. 把 `tacz-1.2.0+neoforge.26.2.R1-hotfix.jar` 放入 `mods/`，无必装前置；
3. 首次启动会把默认枪包释放到游戏目录 `tacz/`；第三方枪包也放在该目录，联机需双端
   安装同一枪包；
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
