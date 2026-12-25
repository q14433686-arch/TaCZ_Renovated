<!-- release-version: 1.2.0+neoforge.26.1.2.R1 -->
# TaCZ: Renovated — Minecraft 26.1.2 / NeoForge（1.2.0 R1）

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 本移植的问题请提交到本仓库，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.26.1.2.R1`
- **发布 tag**：`26.1.2的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.26.1.2.R1.jar`（由本 tag 在 GitHub Actions 用 Java 25 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.1.2>（GPL-3.0-only；默认枪包 CC BY-NC-ND 4.0）
- **姊妹项目（Fabric 26.1.2）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>

## 环境

- Minecraft：**26.1.2**
- NeoForge：**26.1.2.x**（release 通道；开发基于 **26.1.2.97**）
- Java：**25**（游戏侧随 NeoForge 安装器）
- Mod：**`1.2.0+neoforge.26.1.2.R1`**
- 必需前置：**无**（不需要 Fabric API / Forge Config API Port，配置走 NeoForge 原生）

不同 Minecraft 版本的文件不能混用；这不是 1.21.11 / 26.2 / 26.3 / 26.4 的版本。

## 本次变化（相对 1.1.8 `R3-hotfix4`）

本版把 26.1.2 线从 1.1.8 升到 **1.2.0**：全量移植姊妹项目 `26.1.2` 线 1.2.0 的行为，
并补齐源码级等价审计发现的遗漏。

| 方面 | 本次改动 |
|---|---|
| **1.2.0 核心** | 按 Fabric 姊妹线 1.2.0 同步：枪包按 MC 版本分层的资源覆盖层与确定性优先级、跨包过滤、附件标签分层合并、旧配方迁移与损坏语言资源恢复、可选 gzip 分片同步与 v2 扩展 schema 协商；自定义弹药源（`AmmoSourceRegistry`）与快捷卸弹；附件变体与槽适配器；OEM 数据模型与改装界面虚拟默认件；暂停感知计时、装弹/拉栓退出瞄准、库存冷却、工作台材料按全体需求规划扣除；1.2 默认枪包。 |
| **源码级等价审计补齐** | Bedrock 动画 `particle_effects` 与动画状态机 exiting epoch；Lua 脚本 API 守卫；`SoundData` 随机音量/音高与 vanilla `SoundEvent` 回退；工作台配方组件与结果序列化；空手筛选提示与配方选择；内建 OEM 配件元数据/排序/提示；快捷卸弹 Mixin 接线；多方块结构旋转；PAL 兼容 API；弹壳显示覆盖；弹孔/燃烧命中包与表面粒子路由；第一人称弹道旋转冻结；标靶/雕像主人档案的原生 `ResolvableProfile` 持久化、旧 `owner_name`/`Owner` 标签迁移、异步身份解析与渲染插值。 |
| **本线有意保留** | Renovated 的 Glock 17 draw 音效清理与 XMAG 空仓换弹保护。 |

逐项对照记录见本仓库 `docs/records/`（`SISTER_SYNC_2612_*`、`SYNC_26_3_BACKPORT_26_1_2_20261021.md` 等）。

## 本线与姊妹 Fabric 26.1.2、1.21.11、26.2 线的差异（发布口径）

- **加载器与 Java**：本线是 **NeoForge 26.1.2（release，`26.1.2.97`）+ Java 25**，无硬依赖，不需要 Fabric API；1.21.11 线是 Java 21 + NeoForge 21.11.x。
- **LRTactical**：本线内置 LR 的 1.1.8 代代码层（投掷物 / 近战 / 起爆器 / 消耗品四类物品与客户端反馈）；**原作 ARR 美术不打包**，也不含 `flash_shield` 或 26.3 R2 才补齐的 LR 全量资产/模块。
- **渲染与光影**：继承 1.21.11 系的 scope/PIP 与 mesh 管线适配；Iris/光影与热成像在本轮**未做**实机复验；本线不是 26.3 的 RenderPearl / Iris 阶段描述符结构。
- **枪包谓词**：`1.2.0` 是 SemVer 核心；`dependencies.tacz` 从本轮起按 **1.2.0** 比较，声明 `>=1.1.8` 的枪包照常匹配（build metadata 不参与排序），把上限锁在 1.1.x 的枪包会被判为不匹配。
- **存档/同步**：第三方 `saveToFile()` 同步键、旧存档迁移矩阵未在本轮重跑，升级前请备份世界、`config/tacz*` 与枪包目录。

## 验证范围（如实分级）

**已通过（2026-12-20 候选构建/客户端证据，源码功能自那以后未改）**
- `./gradlew build` 通过（候选源码，JDK 25）；
- NeoForge 26.1.2.97 客户端用该构建启动并进入世界，截图确认 AKM 手持与 HUD 正常；
- 本轮发版由 GitHub Actions 在 tag `26.1.2的mod文件_1.2.0_R1` 上重新执行
  `compile-check` / `build` / `release`（`verify_release.py --tag ... --artifact` L0 门禁）并产出 jar，
  commit 与 SHA-256 见本 Release 的「资产世代记录」。

**本轮未验证 / 不宣称**
- **Iris / 光影 / Vulkan、真实光影与热成像画面**：本机实例未安装 Iris/光影包，本轮未复验；
- **可选 Mod 全矩阵**（Cloth Config / PAL / Controllable / SSR / JEI / REI / Carry On / First-person Model 等）、
  **完整 L0–L4 专服流程、LR 内容包专项、多人联机、旧存档迁移**：未在本轮重跑；
- 1.21.11 / 26.3 / 26.4 线在 2026-12-23～25 的新修复（剪枝植物受光随机偏移与背面剔除、
  热像深度补偿默认开启、26.3 R2 的 LR 全量模块等）**未随本版合入**；
- `docs/COMPATIBILITY.md` 中未实测项保持未实测。

## 安装与兼容范围

将对应版本的 jar 放入 `mods/`，先备份世界和枪包。现代枪包放入 `tacz/`；
旧布局包备份后放入 `tacz_backup/` 并执行 `/tacz convert`。联机枪包需双端安装，
服务端执行 `/tacz reload`，客户端新增包按 F3+T 重载。

不支持明确依赖 TacZ:Arcana 的内容。LRTactical 不含 flash_shield 或原作完整美术资源。
混合服、代理与面板环境的问题应先在原生 NeoForge 专服复现；兼容范围见本线
[兼容矩阵](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.1.2/docs/COMPATIBILITY.md)。

## 许可与来源

- [源码与对应 tag](https://github.com/q14433686-arch/TaCZ_Renovated) ·
  [问题反馈](https://github.com/q14433686-arch/TaCZ_Renovated/issues)
- [原始 TaCZ](https://github.com/MCModderAnchor/TACZ) ·
  [直接上游](https://github.com/Sh1roCu/TACZ-Refabricated) ·
  [Fabric 姊妹语义主线](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)
- [NeoForge 移植骨架参考（GPL-3.0）](https://github.com/MUKSC/TACZ-1.21.1)，未采用其渲染代码。
- [内置 TML 上游（GPL-3.0）](https://github.com/VellEagle/TacZMeshLoader)

代码 GPL-3.0-only；默认枪包资源 CC BY-NC-ND 4.0；LuaJ 为 MIT，commons-math3 为
Apache-2.0。完整说明见
[LICENSES.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.1.2/LICENSES.md)。
Release 的 Source code 归档必须对应所挂二进制；热修使用新版本与新 tag，不覆盖旧资产。