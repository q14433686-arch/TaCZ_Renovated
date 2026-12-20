# 26.4 NeoForge：新线启动与全量移植教程

> **状态：取证时本仓没有 NeoForge `26.4` 长期分支；本文是方案，不是已建线、已构建或已支持。**
> 只有维护者另行授权后才在自己的工作环境建立目标线；本次会话不创建或修改其他分支。
> 必须同时参考[共用手册](README.md)、26.3 NeoForge 和 **26.4 Fabric**，而非只改版本号。

## 1. 固定参照与建线门槛

| 角色 | 快照和事实 |
|---|---|
| 候选起点 | NeoForge 26.3 [`6c5ddd3cf0e6197b90e978580f0015f427270980`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/6c5ddd3cf0e6197b90e978580f0015f427270980)，尚未发布、尚未完成实机/许可验收。它不是已经存在的 26.4 目标。 |
| 目标游戏语义 | Fabric 26.4 [`17dfe0e9feddff3a8065b5d6e67bb21ed355095f`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/17dfe0e9feddff3a8065b5d6e67bb21ed355095f)：Java 25、Loader 0.20.1、Fabric API 0.169.3+26.4、源码 `1.2.0+fabric.26.4.R2`。这些 Fabric 坐标不是 NeoForge 依赖。 |
| 官方源码线索 | NeoForge [`762aac73d39f3a003a047133560db6e4ae1bf906` 的 gradle.properties](https://github.com/neoforged/NeoForge/blob/762aac73d39f3a003a047133560db6e4ae1bf906/gradle.properties)写 MC 26.4、Java 25、其自身 ModDevGradle 2.0.150；这是源码参考，**不是确认任何目标发布构件 ABI 或指定本项目 pin**。 |

先重新核对本仓是否已有 26.4、目标 NeoForge/MC/依赖发行可用性、许可与维护权限；由维护者
明确选基线和目标构件、记录版本与哈希。未存在时，可用以下设置运行[只读三方盘点](README.md)：

```bash
# 仅规划：此时 TARGET 只是 26.3 起点，并非 26.4 目标 HEAD。
export TARGET_SHA=6c5ddd3cf0e6197b90e978580f0015f427270980
export SISTER_SHA=17dfe0e9feddff3a8065b5d6e67bb21ed355095f
```

得到授权并由维护者建立实际目标后，把 `TARGET_SHA` 换成该线真实 commit，重新盘点、
编译和验收。规划视图中，26.3 NeoForge 对应姊妹的相同 / 不同 / NeoForge 独有 /
姊妹独有分别为 Java `632 / 527 / 80 / 176`、主资源 `4721 / 35 / 28 / 8`、独立 LR
资源 `273 / 0 / 0 / 1`；不是移植完成量。对照 Fabric 26.3 的固定树，26.4 另有
141 个同路径不同的 Java blob、2 个 26.3 独有、4 个 26.4 独有；需逐项审而不是复制
Fabric 表面。清单包括被构建排除的类，具体是否参编需看对应 `build.gradle`。

## 2. 先底座，再资源/行为，最后渲染

1. **确定构建矩阵。** 选真正适配 MC 26.4 的 NeoForge artifact、MDG、JDK 25、Gradle、
   Mixin、Iris/JEI/REI/PAL 等可选依赖，记录下载来源和 SHA。先让生产入口、common/client
   分离、registry、AT、配置、旧档及空载专服在目标依赖上编译并启动；不把 Fabric Loom、
   access widener 或版本号搬入 NeoForge。版本、模板、README/CHANGELOG 与 strict 脚本
   由维护者按目标实际版本同步，不在教程里假装已经定版。
2. **包与网络。** 对比目标、26.3 和 Fabric 26.4 全部默认包、索引、recipe/loot、语言、
   着色器、转换规则及 overlay；姊妹转换器 `TARGET="26.4"`、`OVERLAY="compat_26_4"`，
   枪包 metadata 为 `[26.4]`。验证目录/ZIP、旧包转换输出、旧档、版本谓词和实际数据
   codec；复制之前先审四份修改 Lua 和 LR ARR 授权。审 payload 版本、分片、连接身份、
   上限、断连/重连、LR `lr2` 相容性及旧客户端的明确失败路径。
3. **玩法、方块、UI。** 按共用账本检查弹源事务/旧 addon ABI、动画/重生、展示柜、
   菜单、方块掉落、配方、LR 近战/盾牌/效果、HUD 和可选集成。26.3 的 5 项 XFAIL、
   吸收/铁砧事件时序、被动盾/另一手、背刺第三方事件和爆炸倍率仍 OPEN；在目标源码和
   实际总线重证，不能用“源码已编译”关闭。备份 HUD/用户存档后测试回退。
4. **针对 26.4 重做画面。** 固定 26.4 Fabric 的差异包含 `ScopePipRenderer` 中
   `RenderPipeline`/`RenderPipelines` 的包及 pass/pipeline 变化、预热两种合成管线；
   新增 `BorrowedScopeTextures` 避免把借用纹理交给会关闭所有权对象的注册表，reload/
   退世界需清理引用和目标。`PackParticleParser` 改以粒子 options codec 解码；审查包输入
   与错误路径。以上是**姊妹源码线索**，不是 NeoForge 目标 ABI：逐项核 MC 26.4 实际
   class、所有权、Screen/HUD/世界阶段，再按 NeoForge 接入。比较 mask/PIP、屏幕与嵌套
   世界、粒子/光照、手部、F5 和 Iris；GPU 实测前不宣称支持。

## 3. 已定位的 26.4 API 变化：先复核目标 artifact

- 固定官方源码 [`GuiLayer`](https://github.com/neoforged/NeoForge/blob/762aac73d39f3a003a047133560db6e4ae1bf906/src/client/java/net/neoforged/neoforge/client/gui/GuiLayer.java)
  的 `render(GuiGraphicsExtractor): void` 只有一个参数，源码推导 descriptor 为
  `(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V`；26.3 候选
  `ClientSetupEvent` 中已有 `(graphics, delta)` layer lambda，不能原样假定可编译。
  同一源码的 [`RegisterGuiLayersEvent`](https://github.com/neoforged/NeoForge/blob/762aac73d39f3a003a047133560db6e4ae1bf906/src/client/java/net/neoforged/neoforge/client/event/RegisterGuiLayersEvent.java)
  仍接受 `GuiLayer`。重新设计 tick/时序来源，核 HUD 隐藏、跨层顺序、screen 与延迟绘制；
  不能简单丢掉 delta 后宣称效果相同。
- 官方固定源码的 [`ResourceHandler`](https://github.com/neoforged/NeoForge/blob/762aac73d39f3a003a047133560db6e4ae1bf906/src/main/java/net/neoforged/neoforge/transfer/ResourceHandler.java)
  有 `size(): int`（源码推导 `()I`）及 `getAmountAsLong(int): long`（`(I)J`）；
  实际目标 jar、事务和泛型擦除均须 `javap -p -s` 和运行测试复核。
  `IMenuTypeExtension`、`IPlayerExtension` 的目标方法及 Mixin owner 同样必须取证。
- 这些是明确标注来源的**源码线索而非本项目已编译结论**。逐项记录目标 artifact、
  descriptor、线程/总线和运行时注入；屏幕/GUI 包围作用域不能因 HUD 注册成功而省略。

## 4. 新线 CI 与验收

新线当前没有自己的 CI 运行记录。维护者建线时检查 `.github/workflows/build.yml`、
`compile-check.yml` 的 push 分支过滤：26.3 快照只列 `arena/**`、`26.2`、`26.3`，
不能假定 `26.4` push 会触发；PR 路径过滤及 `workflow_dispatch` 也要实际检查。按授权
调整目标工作流并设置 JDK 25、最小权限、strict、混入/语言/双端静态检查、`clean build`、
真实 JUnit 非空、专属 jar 内容审计及产物 SHA，保留已有失败日志。目标 CI 运行的 SHA、
实际测试项和 jar 不得复用 26.3 / Fabric 的结果。

按[共用手册](README.md#4-每条线自己的-ci真实-jar-和人工验收)实施 L0–L3/L2.5、
单人/专服双客户端、经典/PIP、OpenGL/Vulkan/Iris/遮挡、资源 reload、可选 Mod 与许可回执；
真实目标构件或设备不存在就记 OPEN，不以建线或 CI 绿等同发布。
