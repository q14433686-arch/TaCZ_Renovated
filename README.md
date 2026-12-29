<p align="center">
  <img src="src/main/resources/icon.png" alt="TaCZ: Renovated" width="240">
  <br>
  <a href="https://www.curseforge.com/minecraft/mc-mods/tacz-renovated"><img src="https://cf.cdn.curseforge.com/mc-mods/691781/new_logo_1756467997960.png" alt="CurseForge" height="30"></a>
  <a href="https://github.com/q14433686-arch/TaCZ_Renovated"><img src="https://img.shields.io/badge/GitHub-q14433686--arch%2FTaCZ--Renovated-24292e?logo=github&logoColor=white" alt="GitHub" height="20"></a>
</p>

# [UNOFFICIAL] TaCZ: Renovated — Minecraft 26.4.1 / NeoForge

[![CurseForge Downloads](https://cf.way2muchnoise.eu/full_1663324_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/tacz-renovated)
[![CurseForge Versions](https://cf.way2muchnoise.eu/versions/1663324.svg)](https://www.curseforge.com/minecraft/mc-mods/tacz-renovated/files)
[![GitHub Downloads](https://img.shields.io/github/downloads/q14433686-arch/TaCZ_Renovated/total?logo=github&label=GitHub%20Downloads)](https://github.com/q14433686-arch/TaCZ_Renovated/releases)

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero) for Minecraft 26.4.1, 26.4, 26.3,
> 26.2, 26.1.2 and 1.21.11, with an LRTactical compatibility framework. Not an official
> TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**

> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。**

本仓库是 TaCZ 面向 **Minecraft 26.4.1（NeoForge）** 的非官方社区移植仓库，本页对应主仓
**[`26.4.1`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4.1)** 分支，当前源码版本 **`1.2.0+neoforge.26.4.1.R1-hotfix`**（2026-12-27 热修：Lua 脚本沙箱加固、低帧率连射渲染帧轮询、默认枪包 hotfix2 资源补齐等；2026-12-29 BURST 第二轮同版本修复重发，tag [`26.4.1的mod文件_1.2.0_R1-hotfix`](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.4.1%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix)）。
内容与玩法基线对齐 Fabric 姊妹项目的 **1.2.0**，加载器、网络、菜单与渲染管线保留本线 NeoForge 原生实现。
26.4.1 由 26.4 升级而来：对照 Fabric 姊妹线 26.4 → 26.4.1 的全量 diff 逐项核对，无功能性游戏逻辑改动；代码继承 26.4 玩家实机验证版本，**26.4.1 尚无玩家实机与光影实测**，欢迎首批实测反馈（见 §7）。

> **维护状态公告 / Maintenance status（2026-12-19 更新）**：本项目为**不定时更新**（updates are irregular）。
>
> - 作者**仅持续更新最新与最旧的 Minecraft 版本线**（当前为 **`26.4.1`** 与 **`1.21.11`**），**以及作者认为有必要维护的版本**；其余版本不承诺后续更新；
> - **每个版本是否仍有更新，请以 [Releases 页面](https://github.com/q14433686-arch/TaCZ_Renovated/releases) 为准核对**：已发布的 Release 继续可用，Issue 仍可提交，但不承诺修复；
> - 有意接手维护的开发者**可随意 fork**：代码为 GPL-3.0；默认枪包资源为 CC BY-NC-ND 4.0，fork 后再分发仍受其约束（见 [`LICENSES.md`](LICENSES.md)）。
>
> 本分支（26.4.1）为当前最新版本线，持续更新（不定时）。

### 选择你的 Minecraft 版本 / Pick your Minecraft version

| Minecraft | 状态 | Java | 源码分支 | 已发布的文件 |
|---|---|---|---|---|
| **26.4.1** | 持续更新 · 最新版本线 | 25 | [`26.4.1`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4.1) | [1.2.0 R1-hotfix](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.4.1%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix) |
| **26.4** | 视作者需要维护（不定时） | 25 | [`26.4`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.4) | [1.2.0 R1-hotfix](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.4%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix) |
| **26.3** | 视作者需要维护（不定时） | 25 | [`26.3`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.3) | [1.2.0 R1-hotfix](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.3%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix) |
| **26.2** | 封存线（当前仍提供 1.2.0 R1-hotfix 构建） | 25 | [`26.2`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.2) | [1.2.0 R1-hotfix](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.2%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix) |
| **26.1.2** | 封存线（当前仍提供 1.2.0 R1-hotfix 构建） | 25 | [`26.1.2`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.1.2) | [1.2.0 R1-hotfix](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.1.2%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix) |
| **1.21.11** | 持续更新 · 最旧版本线 | 21 | [`1.21.11`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/1.21.11) | [1.2.0 R1-hotfix](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/1.21.11%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix) |

本页面对应 **26.4.1** 移植线。所有版本仅提供 **NeoForge** 构建，**无必装前置**；不能与 Fabric / Forge 版 TaCZ 或独立 LRTactical 混装。
仓库源码已使用 `1.2.0+neoforge.26.4.1.R1-hotfix` 版本号；上表条目指向本次发布的 1.2.0 R1-hotfix 文件（tag [`26.4.1的mod文件_1.2.0_R1-hotfix`](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.4.1%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1-hotfix)）。实际可下载版本及其发布日期以 Releases 页面为准。

**文档索引**：[docs/README.md](docs/README.md) · [更新日志](CHANGELOG.md) · [兼容性](COMPATIBILITY.md) · [内置 TML](docs/MESH_LOADER.md) · [当前状态](docs/PORTING_STATUS.md) · [专服测试](docs/DEDICATED_SERVER_TEST.md) · [开发约定](docs/DEVELOPMENT.md)

[下载构建](https://github.com/q14433686-arch/TaCZ_Renovated/releases)
· [CurseForge](https://www.curseforge.com/minecraft/mc-mods/tacz-renovated)
· [问题反馈](https://github.com/q14433686-arch/TaCZ_Renovated/issues)
· [Fabric 姊妹项目](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)
· [原始 TaCZ 项目](https://github.com/MCModderAnchor/TACZ)

---

## 1. 支持环境

| 项目 | 26.4.1 分支要求 |
|---|---|
| Minecraft | **26.4.1** |
| 加载器 | **NeoForge 26.4.1.5-beta（`[26.4.1.5-beta,)`，beta 通道）** |
| Java | **25+** |
| 必装前置 | **无**（LRTactical 功能已内置，不是独立前置 mod） |
| 可选集成 | Cloth Config（图形配置界面）、JEI / REI（配方查看）、Iris（光影）、Player Animation Library（第三人称动画）等 |
| 本 mod | **`1.2.0+neoforge.26.4.1.R1-hotfix`** |

这里只提供 NeoForge 构建，不能与 Fabric / Forge 版 TaCZ 或独立 LRTactical 混装。
可选集成均**不是硬依赖**；本线实际编译钉选与运行期核验状态见 [COMPATIBILITY.md](COMPATIBILITY.md) 与 §7。

---

## 2. 新增 API 与功能

本线以 TaCZ **1.2.0** 内容基线为对齐目标，并与 Fabric 姊妹项目的 1.2.0 功能保持同代：

- **1.2.0 内容基线**：内置 OEM 配件（`defaults` / `builtin_attachments`）、附件变体与槽位适配器；挂板 / 发光挂板染色 tint、槽位高亮与手持枪械悬浮提示；准星 **HUD3**（四段弧、独立描边/外线、CS2 / 无畏契约准星码近似转换，保留 HUD1/HUD2）；默认枪包随 jar 附带。
- **NeoForge 原生接线**：`DeferredRegister` / `DeferredClientRegister`、网络包、资源与数据加载、菜单数据、GUI 与渲染管线按本线 Minecraft 版本迁移；游戏语义以 Fabric 姊妹线为权威逐 commit 核对。
- **内置 LRTactical**：投掷物、近战、起爆器、消耗品、`flash_shield` 闪光盾、背刺附魔、燃烧效果、屏震、LR 工作台与创造栏分页等（准确范围见 §3.1）。
- **内置 TacZ Mesh Loader [TML]**：`model_type: "mesh"` 的 `poly_mesh` 高模枪渲染，含第一人称 GPU 静态烘焙与世界语境烘焙（见 §3.2）。
- **瞄具渲染**：本线提供目镜掩码 / 可选 PIP / 热成像深度补偿等能力，具体实现与默认值见 §4。
- **2026-12-27 ~ 12-29 修复与重发**：Lua 脚本沙箱加固、低帧率连射渲染帧轮询、默认枪包同步官方 1.2.0-hotfix2 资源，以及 BURST 连发/点射排程第二轮修复（手动 BURST 改由渲染帧识别触发、单组在途守卫、每帧推进 + 定时器间隔对齐、有界相位回吸与组间边界下限）。完整条目以 [`CHANGELOG.md`](CHANGELOG.md) 为准。

---

## 3. 项目范围

本仓库包含：

- TaCZ 的 NeoForge 26.4.1 端口及随上游带来的默认枪包；
- 为 26.4.1 API 改写的网络、资源加载、GUI 与渲染接线；
- 一套内置的 **LRTactical 兼容框架**；
- 内置的 **TacZ Mesh Loader [TML]**（`model_type: "mesh"` 高模 `poly_mesh` 渲染，移植自 VellEagle 的 [TacZMeshLoader](https://github.com/VellEagle/TacZMeshLoader)，GPL-3.0；范围、配置与已知边界见 [`docs/MESH_LOADER.md`](docs/MESH_LOADER.md)）；
- 若干可选模组的编译期兼容接线。

这不代表本项目是 TaCZ 或 LRTactical 的官方版本，也不代表所有第三方枪包、战术装备包或 shader pack 都已经兼容。

### 3.1 LRTactical 的准确范围

本线已内置 LRTactical（LesRaisins-Tactical-Equipements）的**全量模块与随附原作资源**：
投掷物（explode / sticky / smoke / stun / effect-cloud）、近战、起爆器、消耗品、
`flash_shield` 闪光盾、`Backstab` 附魔、`BurnedEffect` / `EffectCureProtection`、屏震、
LR 工作台与三页创造栏分页，以及第三人称 PAL 动画接线。该实现**不是官方 LR 内容包**，
`flash_shield` 等模块按 NeoForge 的格挡/受击契约适配。

- **原作资源**：经 LRTactical 程序作者的非正式许可随移植版附带（非正式授权，不得商用）；
  原作美术与音频仍为 **All Rights Reserved**，不因放进本模组而变成 GPL；请勿单独提取、转发或商用。
  任一美术作者提出异议时，相关文件会在下一个版本移除。
- **玩法差异**：投掷物 JSON 的 `destroy_multiplier` 不生效；近战第三人称动画需要另装
  Player Animation Library（可选），未安装时退回原版持握姿势；其他平台细节以本仓
  `docs/records/` 与 `LICENSES/LRTactical-Assets.NOTICE.md` 为准。
- **兼容边界**：`provides` / 内置依赖标识只能满足依赖 ID 检查，不等于任意 LRTactical 内容包都能直接运行；
  本线实机验收范围见 §7，未逐项重测的内容不宣称已实机验证。
- 逐文件来源见 [`LRTACTICAL_ASSETS.tsv`](LRTACTICAL_ASSETS.tsv)，许可依据与移除流程见
  [`LICENSES/LRTactical-Assets.NOTICE.md`](LICENSES/LRTactical-Assets.NOTICE.md)。

### 3.2 内置 TacZ Mesh Loader [TML]

TML（`model_type: "mesh"`）移植自 [VellEagle/TacZMeshLoader](https://github.com/VellEagle/TacZMeshLoader)
（`1.21.1_fabric` v0.1.7，GPL-3.0，**不是**官方 TaCZ 附属），经姊妹线同步中转，源文件头保留移植声明。它带来：

- 枪包 `geo.json` 加 `poly_mesh`（挂骨骼）、显示 json 声明 `"model_type": "mesh"` → 以高模 mesh 绘制（枪包用法见 [`docs/MESH_LOADER.md`](docs/MESH_LOADER.md)）；
- **第 0 步**安全子集（CPU 路径）+ **第 1 步** GPU 静态烘焙（第一人称）+ **第 2 步** 世界语境烘焙（世界掉落 / 第三人称 / 展示台 mesh 枪）；
- **开镜孔径裁剪**：镜体、准星、镜内视模（含 mesh 枪身 / 配件，与 cube 枪身同开同关）按离屏目镜掩码裁到镜口；
- GPU 烘焙在光影下默认开（`gpu_under_shaders=false` 可关闭）。

配置位于 `config/tacz-client.toml` 的 `[mesh_loader]` 段，同时接入局内 TACZ 设置「渲染」页（需要 Cloth Config；未装时该入口给下载提示）。`mesh_enable=false` 时整个 loader 不生效（纯 cube 枪模）。各线历史验证范围不同（见 §7），未逐项复测不代表当前版本已实机验证；验证清单见 [`docs/MESH_LOADER.md`](docs/MESH_LOADER.md)。

---

## 4. 瞄具渲染：单次世界渲染默认，实验性画中画（PIP）可选

### 4.1 默认路径：单次世界渲染 + 目镜孔径

**TaCZ 直接上游的瞄具不是 Picture-in-Picture，也不会为镜片再渲染一次世界。** 本线默认不开 PIP 时，镜片后看到的仍是同一次世界渲染：本线把目镜几何写入离屏掩码纹理，枪身、相关配件、枪口火光与准星的 shader 采样该掩码并按区域丢弃片元；世界场景本身只渲染一次。默认配置下「镜内放大」来自整屏 FOV 变焦，镜筒周围画面会跟着放大——与上游行为一致。代码中的 `PictureInPictureRenderer` 仅用于枪械工作台的 GUI 模型预览，与瞄具实现无关（本节的画中画是 `ScopePipRenderState` / `ScopePipRerender`，二者是两套东西）。

### 4.2 实验性镜内画中画（Scope PIP）：默认关闭，按需开启

本线的可选镜内画中画：**镜筒外保持 1×，只有镜片内按瞄具倍率放大**。这是对上游行为的刻意偏离，属于**实验性功能**，默认完全关闭（`ScopePipEnable=false`）。它提供三种镜内显示模式：

| 模式 | 配置 | 每帧额外成本 |
|---|---|---|
| **经典整屏变焦（默认）** | `ScopePipEnable = false` | 无（整屏按瞄具缩放） |
| PIP · 重投影 | `ScopePipEnable = true`，`ScopePipRerender = false` | 一次全屏拷贝 |
| PIP · 二次渲染 | 上两行 + `ScopePipRerender = true` | **一帧完整世界渲染**（等价多画一遍世界） |

通用规则：倍率低于 `ScopePipMinMagnification`（默认 **4×**）自动退回整屏变焦；镜内视模按孔径裁剪（含 mesh 枪身）；装有 Iris 时镜内画面走单独管线 / 终局合成接线（不装 Iris 则不加载），其他 shader pack 仍可能改写自定义管线的最终效果，不保证一致。

**开启方式（正常情况不需要手动改文件）**：

1. 安装 Cloth Config（可选，用于游戏内配置界面）；不装时可手动编辑 `config/tacz-client.toml`。
2. 游戏内 **T 键 / Mods 菜单 → Timeless and Classics Guns → 渲染** 页，在「瞄具画中画（PIP）」一组中打开
   `ScopePipEnable`，高倍镜建议再开 `ScopePipRerender`，光影环境另开 `ScopePipAllowShaderPacks`；
   其余倍率下限、分辨率/阴影缩放、重渲染间隔、管线隔离、世界变焦比例、锐化等按需微调。
3. 多数选项保存后即时生效；个别在管线构建时读取的选项需重启游戏或切换维度。
4. 直接改 TOML 时编辑 `[render]` 段并重启：

```toml
[render]
ScopePipEnable = true              # 总开关，默认 false
# ScopePipRerender = true          # 高倍镜二次渲染；每帧多一遍完整世界渲染
# ScopePipAllowShaderPacks = true  # Iris 光影下需显式放行
```

**本线实现与验证边界**：本线使用 26.x PIP 二次世界渲染 + `ALWAYS_PASS` + `IrisWorldPhase` 动态 phase（与 Fabric 姊妹的 `PinnedPass` 是有意差异），并带 OIT 三阶段管线。`ScopeThermalExperimentalDepthCompensation` 默认开启（可关），覆盖带贴图模型并含 Sulkan 补偿；开启可能让遮挡物后的热源透出，关闭恢复旧路径。热成像与镜片畸变/偏色在 Iris 1.12.x 光影下的管线签名已适配，但 26.4.1 尚未做光影实测。

---

## 5. 安装

1. 安装 Minecraft **26.4.1** 正式版、**NeoForge 26.4.1.5-beta 或相近 26.4.1.x beta** 与 **Java 25+**；
2. 从本仓 [Releases](https://github.com/q14433686-arch/TaCZ_Renovated/releases) 下载 `tacz-1.2.0+neoforge.26.4.1.R1-hotfix.jar`（或自行从源码构建，见 §9）；
3. 将 jar 放入 `.minecraft/mods/`；先移除同版本或旧版 `tacz` jar，避免双 `tacz` mod 冲突；
   不要混装 Fabric / Forge 版 TaCZ 或独立 LRTactical；
4. 启动游戏。首次启动会把默认枪包解压到 `.minecraft/tacz/`；旧布局枪包请先备份，再用 `/tacz convert` 转换；
5. 若使用 Iris 光影，请选择支持 Minecraft 26.4.1 的 Iris 构建（beta 版本的 NeoForge 请优先使用接近基线的构建）。

不要只看文件名中的 `1.2.0`：还必须核对 Minecraft 版本与加载器（NeoForge）。

---

## 6. 第三方枪包

### 加载目录

现代枪包放在 **`.minecraft/tacz/`**：

```text
.minecraft/
├── mods/
│   └── tacz-1.2.0+neoforge.26.4.1.R1-hotfix.jar
├── tacz/
│   ├── some_pack.zip
│   └── another_pack/
└── tacz_backup/
```

zip 可以直接加载，也可以解压为目录；包根目录必须有 `gunpack.meta.json`（zip 内必须位于压缩包根部，不能再多套一层目录）：

```json
{ "namespace": "your_pack_namespace" }
```

### 旧包转换

旧布局包放进 `.minecraft/tacz_backup/`，然后在客户端执行 `/tacz convert`。转换器会生成带 `gunpack.meta.json` 的输出；它不能保证自动修复所有旧资源、配方或脚本差异，请保留原包备份并检查游戏日志。转换目标与兼容层目录名由本线规则固定，不要手动改名。

### 版本约束

本分支 mod id 为 `tacz`，当前 Mod 版本为 `1.2.0+neoforge.26.4.1.R1-hotfix`：

- **`1.2.0`** 是 Mod 自身的 SemVer 版本；`+neoforge.26.4.1.R1-hotfix` 是构建元数据，不参与版本先后比较。
  因此枪包写 `tacz >=1.1.8` 或 `>=1.2.0` 谓词照常通过；只写死 `[1.1.8]` 的精确约束不再匹配（1.2.0 内容基线的预期语义）。
- 枪包在 `gunpack.meta.json` 的 `dependencies` 中声明 Minecraft 与 TaCZ 版本谓词；Minecraft 条目的精确匹配以 `26.4.1` 为准，写其他小版本可能被拒绝或提示。
- 最终是否通过检查取决于枪包写下的完整谓词，不能笼统理解为“所有旧包都兼容”。

### 枪包 lang 文件写错时的表现

Minecraft 新版本收紧了翻译加载：任意资源包里的 `assets/<ns>/lang/<code>.json` 解析失败，可能让整局翻译静默回退。枪包作者请保持 lang JSON 合法；出现翻译键问题时先检查 `latest.log` 中的资源包警告。

### 联机与重载

联机两端需安装同一枪包（或重载后同步）；客户端可用 `/tacz reload` 重载枪包。专用服务器部署与联机注意见 [`docs/DEDICATED_SERVER_TEST.md`](docs/DEDICATED_SERVER_TEST.md)。

### 依赖 TacZ:Arcana 的内容

本仓库不提供 Arcana，也没有实现 Arcana 的 API 或资产保护/加载流程。明确要求 Arcana 的内容不受支持。请先查看内容包作者列出的前置依赖；贴图缺失也可能由目录层级、资源路径、版本谓词或包不完整导致。

---

## 7. 当前已知边界

- **实机范围**：**本 26.4.1 NeoForge 包尚未做玩家实机运行与光影实测**；功能正确性继承自 26.4 玩家实机验证代码 + 26.4 → 26.4.1 无 API 逻辑改动交叉核对 + 构建/隔离契约/静态门禁。未做专服 L0–L3 完整矩阵、REI / Shoulder Surfing / Controllable / Carry On 等可选 Mod 运行时矩阵、HUD3 准星编辑器 26.4.1 专项实机回归，以及面板服/混合服/代理端/Geyser。欢迎首批在 NeoForge 26.4.1.5-beta 实机测试的玩家反馈（附 `logs/latest.log`、Iris 精确构建号与光影包名）。
- **BURST 第二轮重发**：2026-12-29 保持版本号与 tag 不变，撤回并重新发布同版本 `R1-hotfix`，补入手动 BURST 渲染帧识别、单组在途守卫、每帧推进与组间边界下限；本地静态/单元回归通过，维护者实机复测 BURST 连发/点射节奏未发现问题，本轮未新做游戏内/专服/GPU/光影实机。
- **LRTactical 边界**：内置的是部分兼容框架与随附原作资源，不是官方 LR 内容包；第三方包兼容性需逐包验证，未逐项实机重测的内容不宣称 PASS。
- **TML 高模边界**：世界语境在 `MeshWorldFullDetailDistance`（默认 16 格）内始终画全模，超出后受 `MeshWorldMaxVertices` 顶点预算保护（超预算只画立方体）；mesh 目镜不支持；世界语境贴图解析与第一人称 `…/gun/uv/…` 变体不同源，把贴图只放在 `uv/` 子目录的枪包在世界中可能缺材质。
- **PIP / 光影边界**：PIP 是实验性可选开关（见 §4），不保证每个 shader pack 与渲染模组组合都得到一致结果；遇到异常先关闭 `ScopePipEnable` 复测。热成像深度补偿默认开启时可能让薄遮挡或远处遮挡后的热源透出，可在 TOML 或 Cloth 配置中关闭。
- **镜内文字裁剪**：ttf/unihex 灰度字体（第三方资源包替换默认字体时）回退 vanilla 管线，文字照常显示但不参与镜内裁剪，属可接受降级。
- **第三方内容**：明确依赖 Arcana 的内容不受支持；其他枪包也不能仅凭“能被扫描到”就视为完全兼容。提交兼容问题时请给出实际包名与版本、完整日志和最小复现环境。
- 完整验证口径以对应 GitHub Release 的「验证范围（如实分级）」与 [`CHANGELOG.md`](CHANGELOG.md) 为准；历史调查与冻结记录见 [`docs/README.md`](docs/README.md)。

---

## 8. 许可与来源

本仓库**不只有一套资产许可，也不应把整个仓库简单概括为“两套许可”**：

- TaCZ 与本端口对应代码使用 **GPL-3.0-only**；
- 内置的 LRTactical 代码部分沿用其 **GPL-3.0**；原作美术/音频为 **All Rights Reserved**（非正式随包附带、可撤回、禁止单独提取/转发/商用，详见 [`LICENSES/LRTactical-Assets.NOTICE.md`](LICENSES/LRTactical-Assets.NOTICE.md) 与 [`LRTACTICAL_ASSETS.tsv`](LRTACTICAL_ASSETS.tsv)）；
- 移入的 TacZ Mesh Loader（TML）代码部分沿用其 **GPL-3.0**，来源为 [VellEagle/TacZMeshLoader](https://github.com/VellEagle/TacZMeshLoader) 的 `1.21.1_fabric` v0.1.7；本仓在其之上另写的 GPU 烘焙层、光照缓存与瞄具适配同样以 GPL-3.0 释出；
- 默认枪包的 `gunpack_info.json` 声明其资源为 **CC BY-NC-ND 4.0**（非商业 / 禁止演绎）；
- 随 jar 打包的 Mayday Animation Engine 等其他第三方库、资源和外部内容包可能有各自许可。

详见 [`LICENSE`](LICENSE)、[`LICENSES.md`](LICENSES.md) 与 [`LICENSES/LRTactical-Assets.NOTICE.md`](LICENSES/LRTactical-Assets.NOTICE.md)。代码许可不会自动覆盖美术资源，本仓库兼容某个第三方内容包也不代表取得、转授或改变了该内容包的许可。

本项目按“原样”提供，不附带担保。请勿把本移植的问题提交给 TaCZ 或 LRTactical 原作者。

---

## 9. 从源码构建

需要 **JDK 25**（仓库使用 Gradle Wrapper）：

```bash
./gradlew build
```

Windows PowerShell 下使用：

```powershell
.\gradlew.bat build
```

产物位于 `build/libs/`。开发环境与验证纪律见 [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md)。

---

## 10. 反馈

请在[本仓库 Issues](https://github.com/q14433686-arch/TaCZ_Renovated/issues)提交：

1. 完整 `latest.log` 或崩溃报告；
2. Minecraft、NeoForge、Java 与本 mod 的完整版本；
3. 第三方枪包和可选模组的名称与版本；
4. 是否能在“本 mod + 无其他 mod”的最小环境复现；
5. 使用 shader pack 时，注明 Iris/Sodium 与 shader pack 的具体版本。
