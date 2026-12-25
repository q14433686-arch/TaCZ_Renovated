<p align="center"><img src="src/main/resources/icon.png" width="128" alt="TaCZ: Renovated"></p>

# [UNOFFICIAL] TaCZ: Renovated — Minecraft 1.21.11 / NeoForge
[![CurseForge Downloads](https://cf.way2muchnoise.eu/full_1663324_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/unofficial-tacz-renovated)
[![CurseForge Versions](https://cf.way2muchnoise.eu/versions/1663324.svg)](https://www.curseforge.com/minecraft/mc-mods/unofficial-tacz-renovated/files)
[![GitHub Downloads](https://img.shields.io/github/downloads/q14433686-arch/TaCZ_Renovated/total?logo=github&label=GitHub%20Downloads)](https://github.com/q14433686-arch/TaCZ_Renovated/releases)

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero) for Minecraft 1.21.11.
> Open source, auditable GPL lineage. Not an official TaCZ release; not reviewed or
> endorsed by the TACZ Dev Team. GPL-3.0.**

> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。**

本仓库把 TaCZ 移植到 **Minecraft 1.21.11 NeoForge**。游戏语义来自姊妹项目
[TaCZ Refabricated Unofficial](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)
（Fabric 26.x / 1.21.11 移植）的 1.21.11 分支；本仓库当前源码版本为
**`1.2.0+neoforge.1.21.11.R2`**（2026-12-25 已发布；1.2.0 内容基线：对齐姊妹 `1.2.0+fabric.1.21.11.R2` 的内容/玩法语义——builtin·OEM 内置配件、
附件变体与槽位适配器、挂板染色 tint、展示架槽位高亮、远程枪包同步后的配方查看器刷新、
LRTactical 26.3 R2 全量对齐，以及 Iris 1.10.8 光影瞄具/展示柜玻璃/草与树苗面光源（R2 补齐植物随机偏移与背面剔除）等本线修复；
此前的 R3 / R3-hotfix1~4 修复全部包含在内）。专服+客户端 9 项常规回归与光影实机回归已通过，
详见 [`CHANGELOG.md`](CHANGELOG.md)、
[`docs/publish/RELEASE_NOTES.md`](docs/publish/RELEASE_NOTES.md) 与
[`docs/records/PORT_120_TO_12111_20261223.md`](docs/records/PORT_120_TO_12111_20261223.md)；
本线独有的移植坑见 [`docs/records/PITFALLS_1_21_11_20261225.md`](docs/records/PITFALLS_1_21_11_20261225.md)。
注：`1.2.0` 核心只表示内容基线已对齐 1.2，`+` 后的 NeoForge 构建元数据不参与版本先后比较；
只写死 `[1.1.8]` 的枪包将不再匹配（1.2 内容基线的预期语义，`>=1.1.8` 谓词照常通过）。
R3 实测 PASS 内容：回传 26.1.2 线七个「静默失效」事件处理器批量接线、创造模式搜索栏同步、
枪包脚本环境补回 Lua `string` 库（见
[`docs/records/SCRIPT_STRINGLIB_RESTORE_20260907.md`](docs/records/SCRIPT_STRINGLIB_RESTORE_20260907.md)）。
R2 内容：R1-hotfix 之后回传姊妹 1.21.11 线 08-30~09-02 全部修复：
镜内 text_show 三连修、ScopePip 镜内画中画/二次渲染、内置 TacZ Mesh Loader（GPU 烘焙）、
镜内裁手与低倍率豁免、Iris 时域隔离；回移植基线见
[docs/PORT_1_21_11_BRIEF.md](docs/PORT_1_21_11_BRIEF.md)，
新功能文档见 [docs/MESH_LOADER.md](docs/MESH_LOADER.md) 与
[docs/records/SYNC_SIBLING_0105DB2_20260901.md](docs/records/SYNC_SIBLING_0105DB2_20260901.md)）。

[问题反馈](https://github.com/q14433686-arch/TaCZ_Renovated/issues)
· [姊妹项目（Fabric）](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)
· [原始 TaCZ 项目](https://github.com/MCModderAnchor/TACZ)

### 选择你的版本 / Pick your version

| Minecraft | 加载器 | 状态 |
|---|---|---|
| **1.21.11** | NeoForge | **本仓库**（当前 `1.2.0+neoforge.1.21.11.R2`：[Release `1.21.11的mod文件_1.2.0_R2`](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/1.21.11%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R2)；历史含 [1.2.0 R1](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/1.21.11%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1)、[R3](https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/1.21.11_R3)；详见 [Releases](https://github.com/q14433686-arch/TaCZ_Renovated/releases) 与 [CurseForge 1663324](https://www.curseforge.com/minecraft/mc-mods/unofficial-tacz-renovated)） |
| **26.1.2** | NeoForge | [`26.1.2` 分支](https://github.com/q14433686-arch/TaCZ-Renovated/tree/26.1.2)（`1.1.8+neoforge.26.1.2.R1` 已发布） |
| **26.2** | NeoForge | [`26.2` 分支](https://github.com/q14433686-arch/TaCZ-Renovated/tree/26.2)（`1.1.8+neoforge.26.2.R1` 已发布） |
| 26.2 / 26.1.2 / 1.21.11 | Fabric | 由[姊妹项目](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)提供 |

---

## 1. 支持环境

| 项目 | 1.21.11 要求 |
|---|---|
| Minecraft | **1.21.11** |
| 加载器 | **NeoForge 21.11.x**（release 通道；开发基于 21.11.45） |
| Java | 游戏侧随 NeoForge 安装器（源码构建需 JDK 21） |
| 硬依赖 | **无**（不需要 Fabric API / Forge Config API Port，配置走 NeoForge 原生） |
| 本 mod | **`1.2.0+neoforge.1.21.11.R2`** |

可选集成（Cloth Config 图形配置、Iris 光影、Player Animation Library 第三人称动画、
Controllable、Shoulder Surfing、JEI/REI、Carry On、FirstPerson Model、Punchy）的
**验证版本号与状态矩阵**见 [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)。

本仓库只提供 NeoForge 构建，不能与 Fabric 版 TaCZ 混装。

---

## 2. 项目范围

本仓库包含：

- TaCZ 的 NeoForge 1.21.11 端口及随上游带来的默认枪包；
- 为 1.21.x API 与 NeoForge 事件面改写的注册、网络、资源加载、GUI 和渲染接线
  （自 26.1.2 线回移植）；
- 若干可选模组的兼容接线。

**LRTactical 内置框架**（R1 起，2026-12-25 对齐姊妹 26.3 R2）：throwable/melee/detonator/consumable
四类物品、flash_shield（动态模型/举盾/盾击/受击与破防反馈）、背刺附魔、易燃状态效果、
铁砧异类物品拦截、LR 工作台配方与枪包信息展示、屏幕震动/自定义音效、PAL 第三人称动画，
以及射击手部与交互提示兼容；依赖 `lrtactical` 的内容包完整可用。
LRTactical 原作资源已随 26.3 R2 对齐打包进本 jar（`src/lrtactical_assets/resources/` 共 274 个文件，
另含 5 项主资源覆盖、3 项语言/音效键合并与 7 项 `c:leathers` 配方标签适配），多数道具模型/贴图无需额外内容包即可显示。
**原作美术与音频仍为 All Rights Reserved**，不因随 GPL 代码打包而转许可，仅随本非官方移植附带、
禁止单独提取或转发；逐文件来源与撤回说明见
[`LRTACTICAL_ASSETS.tsv`](LRTACTICAL_ASSETS.tsv) 与
[`LICENSES/LRTactical-Assets.NOTICE.md`](LICENSES/LRTactical-Assets.NOTICE.md)。
（开发史：WP07 撤回 → WP-LR2 重启并通过单机+专服验收 → 26.3 R2 全量对齐，
见 [`docs/records/LR2_INVENTORY.md`](docs/records/LR2_INVENTORY.md)。）

---

## 3. 瞄具渲染：深度孔径，不是 PIP

**本端口的瞄具不是 Picture-in-Picture，不会为镜片再渲染一次世界。**

1.21.11 线沿用 **depth-aperture（深度孔径）** 方案：在绘制边界备份/恢复深度并做目镜
孔径拷贝，镜片后看到的仍是同一次世界渲染——没有第二台相机，没有第二次 `renderLevel`。
代码中的 `PictureInPictureRenderer` **仅用于枪械工作台的 GUI 模型预览**，与瞄具无关。
1.21.11 的管线状态没有 26.x 的 `ALWAYS_PASS` 深度比较：按工单
[`docs/PORT_1_21_11_BRIEF.md`](docs/PORT_1_21_11_BRIEF.md) §4.2 决策，采用姊妹项目
验证过的 `GREATER_DEPTH_TEST` 变体（WP-11211-3 实施）。

装有 Iris 时走单独的 HAND shader / final composite 接线（反射接入，不装 Iris 则完全不加载）；
本线已针对 Iris **1.10.7 / 1.10.8** 验证光影下热成像（REAP-IR 白热）、镜片畸变/偏色/暗角等特效；
其他 Iris 版本走安全回退，其他 shader pack 仍可能改写自定义管线的最终效果，不保证一致。

---

## 4. 安装

1. 安装 Minecraft 1.21.11 与 NeoForge 21.11.x；
2. 把本 mod 的 `.jar` 放入 `.minecraft/mods/`（无必装前置）；
3. 启动游戏。首次启动会把默认枪包解压到 `.minecraft/tacz/`。

不要只看文件名里的版本数字：还必须核对加载器（NeoForge）与本 mod 完整版本号；1.2.0 线文件名形如 `tacz-1.2.0+neoforge.1.21.11.R1.jar`。

---

## 5. 第三方枪包

### 加载目录

现代枪包放在 **`.minecraft/tacz/`**：

```text
.minecraft/
├── mods/
│   └── tacz-....jar
├── tacz/
│   ├── some_pack.zip
│   └── another_pack/
└── tacz_backup/
```

zip 可以直接加载，也可以解压为目录。无论哪种形式，包根目录都必须有
`gunpack.meta.json`（zip 时必须位于压缩包根部，不能多套一层目录）。

### 旧包转换

以**包结构**（而非"适用于 1.20"之类标签）判断是否需要转换。旧布局包放进
`.minecraft/tacz_backup/`，然后在游戏内执行：

```text
/tacz convert
```

转换器不保证自动修复所有旧资源、配方或脚本差异，请保留原包备份并检查日志。

### 版本约束

本仓库的完整版本号 `1.2.0+neoforge.1.21.11.R2` 中，`1.2.0` 是 SemVer 核心，
`+` 之后是构建元数据，不参与版本先后比较——因此枪包常见的 `tacz >= 1.1.8` 与 `>= 1.2.0` 谓词照常通过；
只写死 `[1.1.8]` 的精确版本约束不再匹配。
一个枪包最终是否通过检查，取决于它写下的完整谓词，不能笼统理解为"所有旧包都兼容"。

### 联机（专用服务器）注意

- 枪包需要**双端安装**：服务端 `tacz/` 提供逻辑（数值/配方经网络同步），
  客户端 `tacz/` 提供显示资产（模型/贴图/音效/语言文件）。
- 只装服务端：枪能用但客户端显示紫黑方块、名字为原始翻译键；只装客户端：无效果。
- 服务端加包后 OP 执行 `/tacz reload` 即可生效并全员重同步；
  **客户端**新增的包按 **F3+T** 重载资源即可加载，无需重启游戏。

### 不受支持的内容

- 明确依赖 **TaCZ:Arcana** 的内容包：本仓库不提供 Arcana，也未实现其 API
  （Arcana 官方发布为 1.20.1 Forge，姊妹项目 2026-08-12 核对）。
- LRTactical 原作 ARR 美术/音频：已随本 jar 附带（见 [NOTICE](LICENSES/LRTactical-Assets.NOTICE.md)），
  但仅为 All Rights Reserved、非正式授权，禁止单独提取、单独转发或用于商业售卖；若原作者提出异议会按 NOTICE 撤回。
  `flash_shield` 等玩法已内置并完成专服受击回归。

紫黑贴图或模型缺失不能直接证明"依赖 Arcana"，也可能是目录层级、资源路径、
版本谓词或包不完整造成的。

---

## 6. 当前已知边界

- **联机**：局域网与**真实专用服务器**（生产 jar 部署 + 客户端）已实测通过
  （R1 于 2026-08-21 完成双客户端验收；1.2.0 于 2026-12-25 完成专服+客户端 9 项常规回归：
  合成、AK-12 开枪、造成伤害、闪光盾受击、炼乳食品、布洛芬药物、JEI 查询、新枪包识别、旧枪包转换）；
  混合服（Youer/Arclight 等）、代理网络（Velocity）、面板服等形态未测试。测试预案与形态矩阵见
  [docs/DEDICATED_SERVER_TEST.md](docs/DEDICATED_SERVER_TEST.md)。
- **光影/渲染**：1.2.0 已单机验证 Iris 1.10.7/1.10.8 下热成像、镜片畸变/偏色/暗角，以及无光影展示柜玻璃透视；
  草/树苗面光源已编译进 jar 但未做像素级亮暗采样；其他 shader pack、其他 Iris 版本按回退路径处理。
- R3-hotfix 起枪匠台配方以 `isSpecial()` 退出配方书同步，不再刷
  `empty ingredients` WARN；JEI/REI 弹药配方与 Ammo Query 走 native recipe-sync，
  JEI 查询已在 1.2.0 专服回归覆盖，更完整的专服矩阵见 `docs/DEDICATED_SERVER_TEST.md` L3 #12–#14。
- 可选 mod 的逐项状态（含**明确不适配**的 Just Zoom、无 NeoForge 版的 Zoomify 等）
  见 [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)。

---

## 7. 许可与来源

本仓库**不只有一套许可**：

- 本端口与 TaCZ 上游代码：**GPL-3.0**（发布二进制必须随附完整对应源码）；
- 默认枪包资源：**CC BY-NC-ND 4.0**（沿用上游声明）；
- 随 jar 打包的 LuaJ：MIT；commons-math3：Apache-2.0；
- 其他第三方库与外部内容包可能有各自许可。

详见 [`LICENSE`](LICENSE) 与 [`LICENSES.md`](LICENSES.md)。代码许可不会自动覆盖美术资源。

谱系（全链公开源码，可审计）：

- 游戏语义主线：MCModderAnchor/TACZ → Sh1roCu/TACZ-Refabricated →
  [q14433686-arch/TaCZ_Refabricated_Unofficial](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial) → 本仓库；
- 加载器习语参考（辅，未采用其渲染代码）：MUKSC/TACZ-1.21.1。

本项目按"原样"提供，不附带担保。请勿把本移植的问题提交给 TaCZ 或 LRTactical 原作者。

---

## 8. 从源码构建

需要 **JDK 21**（本线 `neo_version=21.11.45`，游戏运行用 NeoForge 21.11.x；26.3 线才是 JDK 25）：

```bash
./gradlew build
```

产物位于 `build/libs/`。开发环境与项目规则见 [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)，
AI 协作者请先读 [`AGENTS.md`](AGENTS.md)。版本历史见 [CHANGELOG.md](CHANGELOG.md)。

---

## 9. 反馈

请在[本仓库 Issues](https://github.com/q14433686-arch/TaCZ_Renovated/issues)提交：

1. 完整 `logs/latest.log`（崩溃再附 crash report）；
2. Minecraft、NeoForge 与本 mod 的完整版本；
3. 第三方枪包和可选模组的名称与版本；
4. 是否能在"仅本 mod"的最小环境复现；
5. 使用 shader pack 时，注明 Iris 与 shader pack 的具体版本；
6. **混合服（Youer/Arclight/Mohist 系）或代理网络（Velocity 等）上的问题，
   请先在原生 NeoForge 专用服务器复现后再提交**——混合核会改写网络与事件底层，
   无法复现的问题恕不受理。
