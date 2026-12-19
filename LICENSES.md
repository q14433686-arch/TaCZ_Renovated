# 依赖与许可证清单

本文件记录本仓库及其直接依赖的许可证。发布二进制时必须随附对应源码（GPL-3.0 义务）。

## 本模组

| 组件 | 许可 |
|---|---|
| 本仓库代码（NeoForge 26.2 / 26.3 移植） | GPL-3.0-only；`df0f1df` CI 检查 jar 的 `META-INF/licenses/TaCZ-GPL-3.0.txt` 与根目录 `LICENSE` 一致 |
| `GunPackVersions` 的版本和谓词解析部分 | 基于 Fabric Loader（Copyright 2016 FabricMC，Apache-2.0）并适配 NeoForge；许可证副本 [`src/main/resources/META-INF/licenses/fabric-loader-APACHE-2.0.txt`](src/main/resources/META-INF/licenses/fabric-loader-APACHE-2.0.txt)；`df0f1df` CI 已核对 jar 内容 |
| `tests/isolated/vendor/neoforge` 的四个事务源码 | NeoForged and contributors，LGPL-2.1-only；仅隔离测试使用，不在主源码/资源集合；[许可证副本](tests/isolated/vendor/neoforge/LICENSE.txt)，来源与版本证据见 [测试说明](tests/isolated/README.md) |
| CS2/CS:GO 分享码测试向量 | `Cs2CodesTest` 使用 [AkiVer/csgo-sharecode](https://github.com/akiver/csgo-sharecode/blob/dcf971554a8895dd648c2c7c1e67e85396aa5488/src/index.test.ts) 的向量；Copyright 2017-present AkiVer，MIT；[许可证副本](LICENSES/csgo-sharecode-MIT.txt)。该文件仅属测试源码，生产转码器未复制该项目实现。 |
| 上游代码谱系 MCModderAnchor/TACZ、Sh1roCu/TACZ-Refabricated、q14433686-arch/TaCZ_Refabricated_Unofficial、MUKSC/TACZ-1.21.1 | GPL-3.0 |
| 内置 LRTactical 代码与 Lua 逻辑（`me/xjqsh/lrtactical`，代码部分） | GPL-3.0 ← [`LesRaisins-Studios/LesRaisins-Tactical-Equipements`](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements)（Programmer: xjqsh，Artist: LeComte） |
| `com.maydaymemory:mae:1.1.4` | Mayday Animation Engine（Copyright 2024 MaydayMemory，MIT）：声明为实际运行时 Jar-in-Jar 依赖，替换不完整的 `Pose` / `DummyPose` 本地桩并提供粒子运行时的 `IEvaluationContext`；[MIT 许可副本](src/main/resources/META-INF/licenses/MaydayAnimationEngine-MIT.txt)。`df0f1df` CI 已核对 jar 中许可、依赖元数据及三个类；运行时 ABI 尚未验证 |
| `client/particle/bedrock/` 的 Molang 与粒子代码 | SimpleBedrockModel 71ad526，LGPL-3.0；[来源说明](LICENSES/SimpleBedrockModel.NOTICE.md)与 [LGPL 文本](LICENSES/SimpleBedrockModel-LGPL-3.0.txt)在源树和主资源 `META-INF/licenses/` 中保留，`df0f1df` CI 已核对 jar 内副本 |
| LR 占位 item model / particle JSON | 本移植代码资源；无对应 display 或撤回资源后使用的原版贴图/模型；被替换的占位文件另有可核验备份 |
| LRTactical 原作美术 | **Art Assets: All Rights Reserved，不转为 GPL**；依原作程序作者面向姊妹 Fabric 移植的非正式、不出售意见及用户确认的同样限制附带，不代表所有美术作者的正式授权，也不自动证明该意见涵盖本 NeoForge 仓库；仅随本移植附带，不单独提取或转发，须尊重作者异议并可撤回。来源、限制与移除流程见 [`LRTactical-Assets.NOTICE.md`](LICENSES/LRTactical-Assets.NOTICE.md)，逐文件清单见 [`LRTACTICAL_ASSETS.tsv`](LRTACTICAL_ASSETS.tsv)。 |
| 原版枪模资源（模型/贴图/音效） | CC BY-NC-ND 4.0（**非商业**、禁止演绎；随 jar 分发的默认枪包受此约束，故本 mod jar 整体按非商业再分发处理，与原版 TaCZ 同一约束）。默认包元数据亦标注该许可；本候选修改的四个 Lua 是否受此约束及其分发授权须单独人工核验，尚无结论。 |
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
| `libs/luaj-jse-3.0.1.jar`（`org.luaj.vm2`） | 枪包 Lua 脚本（开火/换弹/动画状态机） | MIT（LuaJ） |
| `libs/commons-math3-3.6.1.jar` | 后坐力样条插值 | Apache-2.0 |
| `com.maydaymemory:mae:1.1.4` | 粒子 Molang 求值上下文及第一人称动画 Pose ABI | MIT；CI 已检查 Jar-in-Jar 元数据和 3 个类，运行时加载待检查 |
| SimpleBedrockModel v1（源码 vendored） | 基岩版几何渲染 | GPL-3.0 ← [`MCModderAnchor/SimpleBedrockModel`](https://github.com/MCModderAnchor/SimpleBedrockModel) |
| SimpleBedrockModel 粒子 / Molang 移植源码 | 客户端粒子 | LGPL-3.0；`df0f1df` CI 已检查发布物中的许可和修改说明 |

## 可选 compile-only / 运行时兼容

这些 Mod 不会被打进 TaCZ jar；玩家按需单独安装。版本、artifact 与验证状态见
[`COMPATIBILITY.md`](COMPATIBILITY.md)。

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

公开源码合并本身也可能构成分发；默认包许可对四份修改 Lua 的适用范围和其他授权
仍未确认，合并或测试通过均不是授权证明。继续复制或分发前应由维护者核对权利人与
许可范围并保存依据。实际发布前仍需对最终解析到的 artifact 内许可文件做一次归档核对；
本文不是对第三方许可条款的替代。
