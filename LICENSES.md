# 依赖与许可证清单

本文件记录本仓库及其直接依赖的许可证。发布二进制时必须随附对应源码（GPL-3.0 义务）。

## 本模组

| 组件 | 许可 |
|---|---|
| 本仓库代码（NeoForge 26.2 移植） | GPL-3.0-only |
| `GunPackVersions` 版本与谓词解析 | 基于 Fabric Loader（Copyright 2016 FabricMC，Apache-2.0），许可证副本见 [`fabric-loader-APACHE-2.0.txt`](src/main/resources/META-INF/licenses/fabric-loader-APACHE-2.0.txt)；二进制内容仍须验包 |
| `client/particle/bedrock/` 粒子及 Molang 移植 | SimpleBedrockModel `71ad526`，LGPL-3.0；[来源说明](LICENSES/SimpleBedrockModel.NOTICE.md)、[LGPL 文本](LICENSES/SimpleBedrockModel-LGPL-3.0.txt)及 GPL 文本随源码保留，另有部分 Molang 文件保留 Unnamed Team 的 MIT 许可头（[`Mocha-MIT.txt`](src/main/resources/META-INF/licenses/Mocha-MIT.txt)）；二进制内容仍须验包 |
| 上游代码谱系 MCModderAnchor/TACZ、Sh1roCu/TACZ-Refabricated、q14433686-arch/TaCZ_Refabricated_Unofficial、MUKSC/TACZ-1.21.1 | GPL-3.0 |
| 内置 LRTactical 代码与 Lua 逻辑（`me/xjqsh/lrtactical`，144 个源文件） | GPL-3.0 ← [`LesRaisins-Studios/LesRaisins-Tactical-Equipements`](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements)（Programmer: xjqsh，Artist: LeComte） |
| `com/maydaymemory/mae`（`Pose` / `DummyPose`） | Mayday Animation Engine（`com.maydaymemory:mae`，SimpleBedrockModel 的编译期依赖）的**编译期桩**：一个空接口 + 一个 dummy 实现，不含 MAE 任何代码；仅在缺少 MAE 的编译环境中替代其 `Pose` 类型 |
| LR 占位 item model / particle JSON | 本移植代码资源；只引用 Minecraft vanilla 贴图/模型 |
| LRTactical 原作美术/音频（`src/lrtactical_assets/resources` 273 文件 + 主资源 34 文件，R2 起） | 原作 Art Assets: **All Rights Reserved**；随 jar 附带依据 `LICENSES/LRTactical-Assets.NOTICE.md` 的可撤回声明（基于原作者非正式意见、不是正式授权）；禁止单独提取、转发、售卖或放在付费下载后；如有作者异议按 NOTICE 撤回。记录见 `LRTACTICAL_ASSETS.tsv` |
| 原版枪模资源（模型/贴图/音效） | CC BY-NC-ND 4.0（**非商业**、禁止演绎；随 jar 分发的默认枪包受此约束，故本 mod jar 整体按非商业再分发处理，与原版 TaCZ 同一约束） |
| 本仓库品牌图标 `icon.png` / `logo.png` | 本项目原创（`scripts/generate_branding.py`），**不是**官方 TaCZ 美术的衍生品 |
| TacZ Mesh Loader [TML] 代码部分（包 `cn.sh1rocu.tacz.compat.meshloader`） | GPL-3.0，移植自 [`VellEagle/TacZMeshLoader`](https://github.com/VellEagle/TacZMeshLoader)（`1.21.1_fabric` v0.1.7），作者 VellEagle。**不是**官方 TaCZ 附属；随姊妹分支 `arena/01a04e96` 的 `8c6ad27` 同步 |

## 构建骨架

| 组件 | 用途 | 许可 / 来源 |
|---|---|---|
| NeoForge `26.2.0.64` | 模组加载器 | LGPL-2.1（NeoForged） |
| Minecraft 26.2 | 游戏本体（开发依赖，不 redistributable） | Mojang EULA |
| `net.neoforged.moddev` 2.0.144（ModDevGradle） | 构建插件 | NeoForged |
| MDK-26.2-ModDevGradle | 构建脚本模板 | NeoForge MDK template license |
| Gradle 9.2.1 Wrapper | 构建 | Apache-2.0 |

## 运行时 Jar-in-Jar（必须打进发布 jar）

`implementation files(...)` 只覆盖 Gradle 开发 classpath。玩家把 mod jar 放进 `mods/` 时，
FML 的模块类加载器看不到这些本地库，会在 `GunMod` 构造期触发
`NoClassDefFoundError`。因此 `build.gradle` 先为本地 jar 写入
`Automatic-Module-Name`，再通过 ModDevGradle `jarJar` 放入发布物的 `META-INF/jarjar/`。

| 组件 | 用途 | 许可 / 来源 |
|---|---|---|
| `libs/luaj-jse-3.0.1.jar`（`org.luaj.vm2`） | 枪包 Lua 脚本（开火/换弹/动画状态机） | MIT（LuaJ）；[许可与版权说明](src/main/resources/META-INF/licenses/LuaJ-MIT.txt)取自上游 v3.0.1 源码（`70cb74b4`） |
| `libs/commons-math3-3.6.1.jar` | 后坐力样条插值 | Apache-2.0 |
| SimpleBedrockModel v1（源码 vendored） | 基岩版几何渲染 | GPL-3.0 ← [`MCModderAnchor/SimpleBedrockModel`](https://github.com/MCModderAnchor/SimpleBedrockModel) |

## 可选 compile-only / 运行时兼容

这些 Mod 不会被打进 TaCZ jar；玩家按需单独安装。版本、artifact 与验证状态见
`COMPATIBILITY.md`。

| 组件 | 许可 |
|---|---|
| Cloth Config | LGPL-3.0 |
| Player Animation Library | MIT |
| Controllable | MIT |
| Shoulder Surfing Reloaded | MIT |
| JEI | MIT |
| REI | MIT |
| Architectury API | LGPL-3.0 |
| Iris | LGPL-3.0 |
| Carry On | LGPL-3.0 |
| First-person Model | MIT |
| Punchy! | ARR（不打包；仅可选 mixin 目标） |

实际发布前仍需对最终解析到的 artifact 内许可文件做一次归档核对；本文不是对第三方许可
条款的替代。默认枪包标注 CC BY-NC-ND 4.0；此 26.2 基线相对 Fabric 26.2 已有 Lua、
动画和标签等差异，其许可适用范围和分发授权须另行核实。R2 起 26.2 与 26.3 同口径引入
LRTactical 原作美术/音频（All Rights Reserved），按 `LICENSES/LRTactical-Assets.NOTICE.md`
的可撤回声明随 jar 附带，详见该 NOTICE。
