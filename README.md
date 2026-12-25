<p align="center">
  <img src="src/main/resources/icon.png" alt="TaCZ: Renovated" width="240">
  <br>
  <a href="https://www.curseforge.com/minecraft/mc-mods/tacz-renovated"><img src="https://cf.cdn.curseforge.com/mc-mods/691781/new_logo_1756467997960.png" alt="CurseForge" height="30"></a>
  <a href="https://github.com/q14433686-arch/TaCZ_Renovated_26.4"><img src="https://img.shields.io/badge/GitHub-q14433686--arch%2FTaCZ__Renovated__26.4-24292e?logo=github&logoColor=white" alt="GitHub" height="20"></a>
</p>

# [UNOFFICIAL] TaCZ: Renovated — Minecraft 26.4 / NeoForge

> **English**: This project is an **unofficial community port/derivative** of the TaCZ: Reborn series. It is **not** the official TaCZ, and it is **not** produced, endorsed, or supported by the original TaCZ team (Xqyao / Shuairon / Yumeko). It is provided **as-is** with no warranty of any kind; use at your own risk.
>
> **中文**：本项目是 TaCZ: Reborn 系列的**非官方社区移植/衍生作品**，**不是官方 TaCZ**，与 TaCZ 原团队（Xqyao / Shuairon / Yumeko）**无关**，也**未获得**其认可或支持。本项目**按“原样”提供**，不提供任何明示或暗示的担保，使用风险自负。

本仓库是 TaCZ 面向 **Minecraft 26.4.1（NeoForge）** 的非官方社区移植线，当前正式源码与发布分支为
**[`26.4.1`](https://github.com/q14433686-arch/TaCZ_Renovated_26.4.1/tree/26.4.1)**，当前版本
**`1.2.0+neoforge.26.4.1.R1`**（**2026-12-25 发布**，tag [`26.4.1的mod文件_1.2.0_R1`](https://github.com/q14433686-arch/TaCZ_Renovated_26.4.1/releases/tag/26.4.1%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1)）。
本线在玩家实机验证通过的 26.4 R1 线基础上升级到 Minecraft 26.4.1（对照 Fabric 姊妹线 `26.4` → `26.4.1` 全量 diff 核对，无功能性游戏逻辑改动），内容与玩法基线对齐姊妹 Fabric 线的 **1.2.0**，并保留 NeoForge 的渲染管线、OIT 透明、PIP 瞄具与加载器实现。
26.4 版完整移植计划见 [`docs/investigations/WP264_0_PORT_PLAN_20261222.md`](docs/investigations/WP264_0_PORT_PLAN_20261222.md)，当前状态见 [`docs/PORTING_STATUS.md`](docs/PORTING_STATUS.md)；本线升级核对清单见 [`docs/records/PITFALLS_26_4_1_20261225.md`](docs/records/PITFALLS_26_4_1_20261225.md)，26.4 基础坑全集见 [`docs/records/PITFALLS_26_4_20261225.md`](docs/records/PITFALLS_26_4_20261225.md)。

### 选择你的版本 / Pick your version

维护口径：**不定时更新，每个版本请按 Releases 页核对更新**。作者持续维护最新线与最旧线（目前为 **26.4.1** 与 **1.21.11**），**26.4、26.3 视作者需要维护**，26.1.2 / 26.2 封存。

| MC / Loader | 源码位置 | 当前发布与状态 |
|---|---|---|
| **26.4.1 / NeoForge（本仓库）** | [`26.4.1`](https://github.com/q14433686-arch/TaCZ_Renovated_26.4.1/tree/26.4.1) | **1.2.0 R1 已发布**：`1.2.0+neoforge.26.4.1.R1`（[Release `26.4.1的mod文件_1.2.0_R1`](https://github.com/q14433686-arch/TaCZ_Renovated_26.4.1/releases/tag/26.4.1%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1)；构建/JUnit/隔离与静态门禁全绿；**26.4.1 NeoForge 实机与光影尚待首批实测**，详见 [PORTING_STATUS](docs/PORTING_STATUS.md)） |
| **26.4 / NeoForge（独立仓）** | [`TaCZ_Renovated_26.4` 分支 `26.4`](https://github.com/q14433686-arch/TaCZ_Renovated_26.4/tree/26.4) | `1.2.0+neoforge.26.4.R1` [已发布](https://github.com/q14433686-arch/TaCZ_Renovated_26.4/releases/tag/26.4%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1)；已经玩家实机验证瞄具/热成像/火光/植物受光 |
| **26.3 / NeoForge（主仓 `26.3` 分支）** | [`26.3`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.3) | `1.2.0+neoforge.26.3.R1` [已发布](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.3%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1)；NeoForge 26.3 钉选 `26.3.0.51-beta`（beta 通道） |
| 26.2 / NeoForge | [`26.2`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.2) | 历史 `R3-hotfix4` 等已发布；封存线 |
| 26.1.2 / NeoForge | [`26.1.2`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.1.2) | 历史 `R1` / `R1-hotfix` 已发布；封存线 |
| 1.21.11 / NeoForge（最旧线） | [`1.21.11`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/1.21.11) | `1.2.0+neoforge.1.21.11.R2` [已发布](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/1.21.11%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R2)（持续维护线） |
| Fabric 姊妹项目 | [`q14433686-arch/TaCZ_Refabricated_Unofficial`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial) | Fabric 1.2.0 系列（1.21.11 / 26.1.2 / 26.2 / 26.3 / 26.4 / 26.4.1），本线游戏语义参照 |

## 1. 支持环境

- 当前源码版本：`1.2.0+neoforge.26.4.1.R1`（已发布，tag `26.4.1的mod文件_1.2.0_R1`）
- Minecraft **26.4.1**
- NeoForge **`26.4.1.5-beta`**（**beta 通道**钉选构建，见 `gradle.properties`；
  26.4 尚无 stable，稳定后重钉）
- Java **25**
- **无硬依赖**（LesRaisins-Tactical 功能已内置到本 Mod，不可分离）

可选 Mod 集成（Cloth Config、PAL、Controllable、SSR、JEI/REI、Iris、Carry On、
First-person Model、Punchy! 等）逐项状态见 [COMPATIBILITY.md](COMPATIBILITY.md)。

> **Vulkan** 后端：历史 workaround 是在实例 `config/fml.toml` 设置
> `earlyWindowControl=false`；26.4.1 线的 Vulkan 后端 GPU 兼容性尚未实测。

## 2. 项目范围

基础面为 26.1.2 R1 线的移植（枪械系统、枪包、工作台、网络等），R2 在其上加入
三个功能块：

### 2.1 内置 LRTactical

[LesRaisins-Studios/LesRaisins-Tactical-Equipements](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements)
（LR）的投掷物、近战、起爆器、消耗品等代码内置于本 Mod。当前版本已内置
`flash_shield` 与原作资源；构建与隔离测试通过，但 LR 闪光盾在 26.4.1 上未做专项受击实机回归，**不是官方 LR 内容包**。
原作美术保留 All Rights Reserved；程序作者 xjqsh 的非正式意见不代表所有美术作者正式授权，
请勿单独提取或转发资源。非商业、署名和撤回条件见 [资源 NOTICE](LICENSES/LRTactical-Assets.NOTICE.md)，状态见
[COMPATIBILITY.md](COMPATIBILITY.md) §内置 LRTactical。

### 2.2 内置 TacZ Mesh Loader [TML] —— 高模 mesh 枪模

移植自 [VellEagle/TacZMeshLoader](https://github.com/VellEagle/TacZMeshLoader)
（`1.21.1_fabric` v0.1.7，GPL-3.0，**不是**官方 TaCZ 附属），经姊妹线同步中转，
源文件头保留移植声明。它带来：

- 枪包 `geo.json` 加 `poly_mesh`（挂骨骼）、显示 json 声明
  `"model_type": "mesh"` → 以高模 mesh 绘制（枪包用法见
  [docs/MESH_LOADER.md](docs/MESH_LOADER.md) §3）；
- **第 0 步**安全子集（CPU 路径，无 GPU 赌注）+ **第 1 步**GPU 静态烘焙
  （第一人称视角）+ **第 2 步**世界语境烘焙（世界掉落 / 第三人称 mesh 枪），均已实装；
- **开镜孔径裁剪**：镜体、准星、镜内视模（含 mesh 枪身 / 配件，与 cube 枪身同开同关）
  全部按离屏目镜掩码裁到镜口（26.3 起掩码 pass 走显式 RenderPass 重定向）—— 含 2026-09-02 修复的「mesh 枪身裁剪判据
  时序 bug（高模枪身从未被孔径裁掉）」，全程记录见
  [docs/records/BUG_MESHGUNBODY_SCOPE_CLIP_RERENDER_20260902.md](docs/records/BUG_MESHGUNBODY_SCOPE_CLIP_RERENDER_20260902.md)；
- GPU 烘焙在**光影下默认开**（取舍：Complementary 系光影下 GPU 静态光照非动态，
  换取世界语境 mesh 枪稳定；`gpu_under_shaders=false` 可关闭）。

配置位于 `tacz-client.toml` 的 `[mesh_loader]` 段，**同时全部接进局内 TACZ 设置
「渲染」页**（游戏内 T 键 / Mods 菜单 → Timeless and Classics Guns → 渲染，需要
Cloth Config；未装时该入口给下载提示；两处改的是同一份配置）。
`mesh_enable=false` 时整个 loader 不生效（纯 cube 枪模）。

> **历史实机验证**：维护者在 26.2 线报告第 0/1/2 步 PASS（2026-08-31 / 09-01；
> 第 2 步世界语境矩阵未逐条回报）；该结果不适用于当前 26.3 候选，帧率收益与
> ttf/unihex 字体路径仍 UNVERIFIED。验证清单见 [docs/MESH_LOADER.md](docs/MESH_LOADER.md)。

### 2.3 高倍镜：PIP 镜内画中画（picture-in-picture）

高倍开镜时，可以把高倍视野只画在**镜内**（镜外保持裸眼视野），而不是整屏缩放。
三种渲染模式：

| 模式 | 配置 | 每帧额外成本 |
|---|---|---|
| **经典整屏变焦（默认）** | `ScopePipEnable = false` | 无（整屏按瞄具缩放） |
| PIP · 重投影 | `ScopePipEnable = true`，`ScopePipRerender = false` | 一次全屏拷贝 |
| PIP · 二次渲染 | 上两行 + `ScopePipRerender = true` | **一帧完整世界渲染**（等价多画一遍世界） |

通用规则：倍率低于 `ScopePipMinMagnification`（默认 **4×**）自动退回整屏变焦
（低倍镜整屏变焦观感更好，也省成本）；镜内视模按孔径裁剪（含 mesh 枪身，§2.2）；
装 Iris 时镜内画面走单独管线、终局合成后并入主画面（反射接入，不装 Iris 则不加载）。

**PIP 已可作为局内配置选项开启**：游戏内设置页（T 键 / Mods 菜单 → TACZ → 渲染）
直接暴露 14 个 PIP 项中的 10 个 —— 「瞄具画中画（PIP）」开关、二次渲染模式、
最低倍率、镜内分辨率/阴影缩放、二次渲染间隔（光影下降开销）、光影放行、管线隔离、
世界变焦比例、锐化；开关与保存后对开镜行为即时生效。其余 4 项为 debug/进阶项，
完整清单见 [RenderConfig](src/main/java/com/tacz/guns/config/client/RenderConfig.java)。

枪械工作台 GUI 里的瞄具预览是独立的 `PictureInPictureRenderer`（GUI 内静态预览），
与游戏内管线无关。

**热成像光影补偿**默认开启。可在 `config/tacz-client.toml` 的 `[render]`
中设置 `ScopeThermalExperimentalDepthCompensation = false` 关闭，或在安装 Cloth Config 后
从 TACZ「渲染」页切换。开启可改善光影下热像缺面与闪烁，但也可能让遮挡物后的热源透出；关闭可
回到原有路径（原有 OpenGL 偏移仍在）。详见[风险与测试](docs/records/THERMAL_EXPERIMENT_OPT_IN_20261203.md)。

### 2.4 持枪视图与准星

持枪时可在暂停菜单打开本地视图/准星编辑器。准星码现输出 `TACZ-HUD3:`，仍可导入
HUD1/HUD2；也可粘贴 CS2/CS:GO 分享码、CS2 准星指令或无畏契约准星码，并在设计器中
导出近似的外部代码。外部尺寸按当前窗口换算，可能丢失其他游戏特有设置；自定义 PNG
不包含在分享码中。描边、内线和外线的透明度分别设置。

个人配置保存在 `config/tacz/view-profiles/`；旧版可能不认识 HUD3，回退前请备份。
26.4.1 实机尚待首批验证（26.4 同源代码已实机回归瞄具/热成像/挂板），准星编辑器未做专项实机回归；无个人档案时从旧 TOML 初始化的描边透明度边界见
[记录](docs/records/SISTER_263_UPDATE_1E7D2FA_20261203.md#配置与回退注意)。

## 3. 安装

1. 从本仓 [Releases](https://github.com/q14433686-arch/TaCZ_Renovated_26.4/releases) 下载 `tacz-1.2.0+neoforge.26.4.1.R1.jar`（或自行从源码构建，§6）放入 `mods/`（先移除旧版 tacz jar；需 Minecraft 26.4.1 + NeoForge 26.4.1.x-beta + Java 25）。
2. 本 Mod **没有必装前置** —— 单独把 TaCZ 放进 `mods/` 即可运行（Cloth Config 等
   均为可选集成，见 §2 / [COMPATIBILITY.md](COMPATIBILITY.md)）。
3. 首次启动会自动把默认枪包解压到 `.minecraft/tacz/`。
4. 环境要求见 §1（MC 26.4 + NeoForge `26.4.1.5-beta` + Java 25）。

## 4. 第三方枪包

- 放入 `.minecraft/tacz/` 目录：枪包 zip 直接丢进 `tacz/` 即可加载（推荐，
  删除更方便）；或手动解压（gunpack zip 没有额外层级，解压出来的内容直接放）。
- **旧枪包目录升级？** 旧 `tacz/` 会被自动备份到 `tacz_backup/`，之后可用
  `/tacz convert` 把内容迁移到新布局。
- **枪包版本约束**：新布局通过 `gunpack.meta.json` 的 `dependencies` 声明依赖；
  旧 `pack.json` 的 `VersionChecker` 当前没有调用方，不应依赖它阻止不匹配的枪包。
- **联机同步**：两端需装同一枪包（或重载后同步），`/tacz reload` 重载枪包；
  游戏内 `F3+T` 可强制即时重载。
- **mesh 枪包**：`"model_type": "mesh"` + `geo.json` 的 `poly_mesh`，见
  [MESH_LOADER.md](docs/MESH_LOADER.md) §3。
- **不受支持**：依赖 Arcana 的枪包。LR `flash_shield` 已内置并按 26.4 格挡契约适配，本轮未做专项受击实测。

## 5. 可选 Mod

Cloth Config、PAL、JEI、REI、SSR、Iris、Carry On 等。REI（26.3.823 + Architectury
22.0.3）与 Shoulder Surfing Reloaded（26.3-5.2.0+neoforge）源码已恢复参编；
REI 钉选构件能否解析及实际兼容性仍待验证。Controllable `0.26.2+26.3` NeoForge
的可选桥已恢复源码接线，运行时需玩家另装 Controllable 及其 Framework 依赖；
构件解析、API 与手柄实机尚未验证。First-person Model /
Not Enough Animations 无 26.3 文件，兼容桥保持 dormant。逐项坐标与核验状态：
[COMPATIBILITY.md](COMPATIBILITY.md)。

## 6. 开发与验证

- **JDK 25**；构建用仓内 Gradle 9.2.1 / ModDevGradle 2.0.144
  （[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)）。
- **源码权威**：游戏语义以 Fabric 姊妹线（26.3 线为其 26.3 分支）为权威；每轮同步逐 commit 核对，
  「搬 / 不搬 + 理由」记录在 `docs/records/`（AGENTS.md §0）。
- **验证纪律**（[AGENTS.md](AGENTS.md)）：CI 编译门 ≠ 实机 PASS；实机结论必须写清
  谁在哪个 commit 上跑的。当前版本的真实状态与剩余验证项见
  [docs/PORTING_STATUS.md](docs/PORTING_STATUS.md)，发布前逐项检查见
  [docs/RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md)。

## 7. 枪包版本约束

Mod 的 id 是 `tacz`，当前版本为 `1.2.0+neoforge.26.4.1.R1`。

- **`1.2.0`** 是 Mod 自身的 SemVer 版本；`+neoforge.26.4.R1` 是加载器、
  游戏版本和标签的 build metadata，不参与版本排序。因此 `>=1.1.8` 和
  `>=1.2.0` 都匹配此版本；`1.2.0-neoforge...` 是 pre-release，排序规则不同。
- `gunpack.meta.json` 的 `dependencies` 支持版本谓词；Minecraft 条目不匹配时只告警
  并尝试基础包与匹配 overlay。第三方枪包及联机行为须按
  [枪包指南](docs/GUNPACKS.md) 单独验收。

## 8. 文档

| 文档 | 内容 |
|---|---|
| [COMPATIBILITY.md](COMPATIBILITY.md) | 可选 Mod 与图形后端的逐项状态 |
| [LICENSES.md](LICENSES.md) | 代码、资源与依赖许可（含 TML 来源） |
| [CHANGELOG.md](CHANGELOG.md) | 版本变更（26.4.1 线 1.2.0 R1 已发布；26.4 / 26.3 / 1.21.11 线亦有 1.2.0 发布版） |
| [docs/README.md](docs/README.md) | 完整文档索引（用户 / 开发 / 子系统 / 档案） |
| [docs/MESH_LOADER.md](docs/MESH_LOADER.md) | TML：机制、配置表、枪包用法、验证清单 |
| [docs/GUNPACKS.md](docs/GUNPACKS.md) | 枪包双端安装、重载、版本谓词 |
| [docs/DEDICATED_SERVER_TEST.md](docs/DEDICATED_SERVER_TEST.md) | 专服搭建与 L0–L4 多人验收 |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | 构建与运行、源码权威、验证纪律 |
| [docs/PORTING_STATUS.md](docs/PORTING_STATUS.md) / [docs/RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md) | 当前状态与发布闸门 |
| [`docs/records/`](docs/records/) | 同步取证记录、瞄具 / PIP / Iris 调查记录（冻结档案） |

## 9. 许可与来源

本仓库**不是一个单一许可**：

- **端口与上游代码**：GPL-3.0。**发布二进制必须随附对应源码**（GPL-3.0 义务）。
- **默认枪包（原版枪模资源：模型 / 贴图 / 音效）**：CC BY-NC-ND 4.0（**非商业**、
  禁止演绎）—— 随 jar 分发，因此本 Mod jar 整体按非商业再分发处理（与原版 TaCZ
  同一约束）。默认包元数据也标注该许可；随移植调整的 Lua 脚本沿用默认包许可约束。
- **内置 LRTactical**：代码 GPL-3.0；导入的原作美术仍为 **All Rights Reserved**，
  不因随模组打包而转为 GPL。[原作](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements)
  署名 LesRaisins Studio、程序 xjqsh、美术 LeComte 及其他作者；仅随本非官方移植附带，
  请勿单独提取或转发。非正式非商业意见、异议处理与撤回流程见
  [资源 NOTICE](LICENSES/LRTactical-Assets.NOTICE.md)。
- **TML（TacZ Mesh Loader）**：移植自
  [VellEagle/TacZMeshLoader](https://github.com/VellEagle/TacZMeshLoader)
  `1.21.1_fabric` v0.1.7（GPL-3.0），经姊妹线中转；源文件头保留移植声明
  （详见 [docs/MESH_LOADER.md](docs/MESH_LOADER.md) 开头与
  [LICENSES.md](LICENSES.md)）。TML 作者的 GPL-3.0 允许代码被纳入与再分发，
  但**不构成对本移植的授权背书或担保** —— 上游问题请到
  VellEagle/TacZMeshLoader 仓库提出，**请勿要求 TML 作者为本移植提供支持**。
- **其他第三方库**（LuaJ、commons-math3、SimpleBedrockModel 等）：各自许可，
  见 [LICENSES.md](LICENSES.md)。

谱系：MCModderAnchor/TACZ → Sh1roCu/TACZ-Refabricated →
q14433686-arch/TaCZ_Refabricated_Unofficial → 本仓库。加载器习语参考
MUKSC/TACZ-1.21.1（未采用其渲染代码）。

本项目**按“原样”提供**，不提供任何明示或暗示的担保。
