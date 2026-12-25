# 依赖与许可证清单

本文件记录本仓库及其直接依赖的许可证。发布二进制时必须随附对应源码（GPL-3.0 义务）。

## 本模组

| 组件 | 许可 |
|---|---|
| 本仓库代码（NeoForge 1.21.11 移植，`1.21.11` 分支） | GPL-3.0-only |
| 上游代码谱系 MCModderAnchor/TACZ、Sh1roCu/TACZ-Refabricated、q14433686-arch/TaCZ_Refabricated_Unofficial、MUKSC/TACZ-1.21.1 | GPL-3.0 |
| `me/xjqsh/lrtactical` 内置层（109 个源文件）及随 26.3 R2 对齐打包的 LRTactical 原作资源（`src/lrtactical_assets/resources/` 274 个文件，另含 5 项主资源覆盖与 3 项语言/音效合并） | 代码 GPL-3.0；**原作美术与音频 All Rights Reserved**，不因随 GPL 代码打包而转许可，仅随本非官方移植附带，禁止单独提取/转发，细则见 [`LICENSES/LRTactical-Assets.NOTICE.md`](LICENSES/LRTactical-Assets.NOTICE.md) 与 [`LRTACTICAL_ASSETS.tsv`](LRTACTICAL_ASSETS.tsv) ← [`LesRaisins-Studios/LesRaisins-Tactical-Equipements`](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements)（Programmer: xjqsh，美术 LeComte 及其他作者） |
| `cn/sh1rocu/tacz/compat/meshloader` 内置 TacZ Mesh Loader 子集（poly_mesh 解析 / collector 渲染 / GPU 烘焙，20 个源文件（另有挂接 mixin 与配置接线散落在 com.tacz 包）；仅代码，不打包原作美术/音频） | GPL-3.0 ← [`VellEagle/TacZMeshLoader`](https://github.com/VellEagle/TacZMeshLoader) `1.21.1_fabric` v0.1.7（**不是**官方 TaCZ 附属项目） |
| `com/maydaymemory/mae`（`Pose` / `DummyPose`） | Mayday Animation Engine（`com.maydaymemory:mae`，SimpleBedrockModel 的编译期依赖）的**编译期桩**：一个空接口 + 一个 dummy 实现，不含 MAE 任何代码；仅在缺少 MAE 的编译环境中替代其 `Pose` 类型 |
| 原版枪模资源（模型/贴图/音效） | CC BY-NC-ND 4.0（**非商业**、禁止演绎；随 jar 分发的默认枪包受此约束，故本 mod jar 整体按非商业再分发处理，与原版 TaCZ 同一约束） |
| 本仓库品牌图标 `icon.png` / `logo.png` | 本项目原创（`scripts/generate_branding.py`），**不是**官方 TaCZ 美术的衍生品 |

## 构建与开发依赖

| 组件 | 用途 | 许可 / 来源 |
|---|---|---|
| NeoForge `21.11.45` | 模组加载器 | LGPL-2.1（NeoForged） |
| Minecraft 1.21.11 | 游戏本体（开发依赖，不 redistributable） | Mojang EULA |
| `net.neoforged.moddev` 2.0.144（ModDevGradle） | 构建插件 | NeoForged |
| MDK-1.21.11-ModDevGradle | 构建脚本模板 | NeoForge MDK template license |
| Gradle 9.2.1 Wrapper | 构建 | Apache-2.0 |

## 运行时 Jar-in-Jar（必须打进发布 jar）

`implementation files(...)` 只覆盖 Gradle 开发 classpath。玩家把 mod jar 丢进 `mods/` 时，FML 的模块类加载器看不到这些类，会在 `GunMod` 构造期直接崩：

`java.lang.NoClassDefFoundError: org/luaj/vm2/LuaError`（`ModItems` → `ModernKineticGunItem`）。

因此 `build.gradle` 对下列本地 jar 声明 `implementation`，再经 `jarJarPrepare_*` 盖上 `Automatic-Module-Name` 后 `jarJar`（FML `META-INF/jarjar/`）。ModDevGradle 2 拒绝嵌入没有 JPMS 名的本地文件；这与官方 MDK「local file jarJar」示例一致。

| 组件 | 用途 | 许可 / 来源 |
|---|---|---|
| `libs/luaj-jse-3.0.1.jar`（`org.luaj.vm2`） | 枪包 Lua 脚本（开火/换弹/动画状态机） | MIT（LuaJ） |
| `libs/commons-math3-3.6.1.jar` | 后坐力样条插值（`GunRecoil`） | Apache-2.0 |
| SimpleBedrockModel v1 | 基岩版几何渲染；本仓库以源码形式 vendored（`com.github.mcmodderanchor.simplebedrockmodel`） | GPL-3.0 ← [`MCModderAnchor/SimpleBedrockModel`](https://github.com/MCModderAnchor/SimpleBedrockModel) |

## 可选 compile-only / 运行时兼容

这些 Mod 不会被打进 TaCZ jar；玩家按需单独安装。版本、artifact 与验证状态见
[`docs/COMPATIBILITY.md`](docs/COMPATIBILITY.md)。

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
条款的替代。
