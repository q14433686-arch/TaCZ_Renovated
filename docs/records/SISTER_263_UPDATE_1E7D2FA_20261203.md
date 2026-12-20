# 姊妹 26.3 后续更新：选择性回迁记录（2026-12-03）

> **历史范围**：本记录冻结选择性阶段的观察和测试。之后工作树已继续引入原作资源与
> LR 新功能源码；下文“未搬/未打包”等只描述当时，不代表当前状态。资源条件见
> [NOTICE](../../LICENSES/LRTactical-Assets.NOTICE.md)；后续工作仍待正式构建和实机验证。

## 快照和范围

本线起点是 NeoForge `d429ae8c6d43b98db4ed070684d572f0fb5feb16`；将此前对照的
Fabric [`31ebae52ee49eabb89d0934503f70aa5e6caabba`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/31ebae52ee49eabb89d0934503f70aa5e6caabba)
与固定新树 [`1e7d2fa5b316109c5eba0a961ce436d3f99dbe28`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/1e7d2fa5b316109c5eba0a961ce436d3f99dbe28) 比较：新树 ahead 44、behind 0。GitHub compare 的文件列表有截断，故另用两棵**未截断的递归 Git tree**比较 blob，得到 505 个路径：新增 340、修改 125、删除 40；新增 blob 共 9,357,053 字节。88 个为主 Java、67 个为主资源、274 个为独立 `lrtactical_assets` 新增文件。

[完整路径清单](SISTER_263_UPDATE_INVENTORY_20261203.tsv)是**姊妹两次快照之间的路径差异**，不是本线缺陷数或已逐行完成的移植清单；`A/M/D` 分别是新增/修改/删除，大小是新 blob 的字节数，删除记 0。未机械覆盖本线的网络、同步、战利品、默认枪包 Lua 或加载器防护。姊妹的后续版本与 tag 不改变本线未发布候选的版本。

## 已选入的源码候选

| 项目 | 处理与边界 |
|---|---|
| 展示柜玻璃 | 17 个 `display_case_glass_*` 模型的纹理槽改为带 `force_translucent` 的材质对象，沿用原贴图。静态检查在修改前对 17 个模型报错，修改后 3 项通过（含缺字段、旧字符串和错误值反例）；没有运行本线 Minecraft 或 Iris。姊妹热修中的闪光盾不在本线，未复制其渲染改动。 |
| PAL 工厂 | 对 `Avatar` 工厂只为 `AbstractClientPlayer` 创建动画控制器，其他 Avatar 返回 null；两项提取生产方法的替身检查覆盖本地/远程客户端玩家、普通 Avatar 和服务端玩家，LR 集合先为 39/40、修后 40/40。没有加载 PAL 发布 jar，也未在游戏里召唤展示人偶或测试集成服务端。 |
| HUD3 和外部准星 | 移入 HUD3、旧 HUD1/HUD2 读取、可调描边、四段弧、外线和 CS2/CS:GO/Valorant 近似转换；外部代码按当前窗口尺寸一次换算，不是完整复刻其他游戏。NeoForge 的 `ModConfigSpec`、GUI render-state/scissor 和本线 Screen 接口保留。英、简中、繁中各新增 67 键，另更新分享提示，保留本线其他键。 |
| 独立透明度 | 姊妹和最初移入的渲染代码在主透明度为 0 时提前返回，导致独立外线或描边被跳过；外线填充为 0 时也跳过其描边。本线在设计器中分别处理三者，纹理模式仍在主透明度为 0 时不绘制。新增三项替身反例从 29/32 到 32/32；此行为有意修正姊妹快照，而不是声称姊妹已修。 |
| 近战索引 | `CombatData.getAttackInfo(action, index)` 对非空配置用 `Math.floorMod` 循环，包括负数或整数溢出后的安全索引；空或缺失动作仍返回 null。对直接调用者而言，越界不再返回 null，属于可见的 API 行为变化。4 项真实类、替身依赖的测试使 LR 集合 41/44→44/44。**本线正常攻击路径目前只取第 0 段**，不能把姊妹第二击无伤故障说成本线已复现；也未实现多段连击、服务端 5 tick 缓冲、客户端 3 tick 缓冲、按住连击或切槽同步。 |

HUD 的默认隔离集合现有 43 项：5 项分享迁移、3 项档案树迁移、5 项窗口桥、12 项姊妹转码向量、9 项几何/透明度/运动、7 项 Screen 回调及 2 项规则选择契约。它编译**生产** Screen、`HudAssignments`、`TuningColorPicker`、`GunCrosshair`、`RingBand`、分享码、档案和转码类；控件树、枪械索引/物品、配置、窗口、Gson 树、矩阵、模型输入和绘制接口是替身。几何测试按姊妹记录的 96 个 CS2 截图坐标，对 1–6 倍 GUI 缩放做 CPU 像素中心采样；这不是本线游戏截图或 GPU 光栅化结果。Screen 测试模拟剪贴板、字段验证、颜色选取、外线运动、枪械覆盖和保存回调；持久化入口、字体排版和真实输入事件仍是替身。

提供额外 Gson classpath 时，另有 6 项编译生产 `TuningProfileStore` 与 `CombatData.Deserializer`，实际在临时目录读写 JSON，检查旧档升级、坏档保护、账号/覆盖和单段/数组解析；游戏、配置、标识符及命中区域仍是替身。这次 Gson 是从固定的 [2.13.2 源码 `686fad78`](https://github.com/google/gson/tree/686fad782d969d8f15c7581a5435a208b810caa7) 用本地编译器构造的 classes，另补三种编译期注解和版本常量、未使用 module-info，**不是校验过的官方 Gson jar**。官方 jar 的独立 SHA-256 验证选项仍保留在运行器里。

### 配置与回退注意

- 已保存的 HUD1/HUD2 账号默认、分类和枪械覆盖会把旧描边设为 1 GUI 像素黑色，透明度等于旧主透明度；另有使用上述自编 Gson 与临时文件的读写测试。保存后写 HUD3，旧版可能无法读取；回退前应备份 `config/tacz/view-profiles/`。
- **尚存的旧 TOML 种子差异**：没有账号档案时会用共享配置种子，而旧 TOML 没有新的 `OutlineOpacity` 字段，新配置默认值为 230。若旧配置启用了描边且主透明度不是 230，新档案的描边透明度不一定沿用旧值；需要手动调整。不能仅凭默认值区分旧文件和用户有意设为 230，因此本轮没有静默覆盖新的显式配置。
- 描边、内线/中心和外线的透明度是独立的：只将其中一项设为 0 不会自动隐藏其他启用的部分。导入/导出时提示部分已识别的未转换项或采用的默认值；未知字段可能被忽略而不产生提示，不能保证清单完整。原版 PNG 图像本身不随 HUD 码分享。

## 未搬与许可

姊妹新增的第三人称 LR/PAL 动画、闪光盾、燃烧瓶、背刺、切换使用、爆炸震屏、声音/粒子和相关交互仍需逐项分析 NeoForge 的注册、事件、权限、网络与资源生命周期；不是本轮已支持功能。尤其近战多段和缓冲要连同客户端输入、权威服务端冷却/伤害、动画、同步及切槽一起适配，不能只接一个索引。现有测试枪包/测试物品也未随姊妹的原作资产一起删除。

姊妹独立资源目录新增的 274 个文件共 7,789,740 字节（108 个 OGG、101 个 JSON、63 个 PNG、2 个 Lua），**没有带入本线**。[原作者 issue #28](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements/issues/28) 的非商业移植意见明确不是正式授权，也不能代表多位美术作者；不能因姊妹现已打包而推定本线可分发。内置 LR 程序代码与美术边界仍以 `LICENSES.md` / `COMPATIBILITY.md` 为准。CS2 测试采用 AkiVer 的公开向量，MIT 许可副本和来源已记在 `LICENSES.md`；不把该项目的实现代码当成本线实现。

姊妹交接文件还提出针对其 **26.4 / 1.21.11** 目标线做客户端烟测并更新交接账本；这些是其他分支的工作，不在本次 NeoForge 当前分支执行范围，未改动那些分支或其账本。

## API 证据

- Minecraft 26.3 [`Material.CODEC`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/resources/model/sprite/Material.java) 的对象形式读取 `sprite` 和 `force_translucent`；[`TextureSlots`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/resources/model/sprite/TextureSlots.java) 解析纹理槽，[`MaterialBaker`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/resources/model/sprite/MaterialBaker.java) 传递该标志。这是反编译源码依据，不是本线资源加载或视觉测试。
- PAL [`PlayerAnimationFactory.invoke(Avatar): IAnimation`](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary/blob/c1773867d2e4b5593e5d0534fce6904fff1d32a4/minecraft/src/main/java/com/zigythebird/playeranim/api/PlayerAnimationFactory.java) 可返回 null，`FactoryHolder.registerFactory` 包装 null，`prepareAnimations` 跳过 null。MC [`AbstractClientPlayer extends Player`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/player/AbstractClientPlayer.java)，[`Player extends Avatar`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/entity/player/Player.java)。这些是源码，不是加载器/发行 ABI 实测。
- 固定 NeoForge [`GuiGraphicsExtractor` 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/client/gui/GuiGraphicsExtractor.java.patch) 的 `submitGuiElementRenderState(GuiElementRenderState): void` 和 `peekScissorStack(): @Nullable ScreenRectangle` 是本线 RingBand 提交/剪裁接口；[MC `GuiElementRenderState`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/state/gui/GuiElementRenderState.java) 规定 `buildVertices(VertexConsumer): void`。
- 详情文案对应 [MC `Font.split(FormattedText, int): List<FormattedCharSequence>`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/gui/Font.java) 和 [`GuiGraphicsExtractor.text(Font, FormattedCharSequence, int, int, int, boolean): void`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/gui/GuiGraphicsExtractor.java)。[Screen](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/gui/screens/Screen.java) 提供 `rebuildWidgets(): void` 和泛型 `addRenderableWidget(T): T`；[EditBox](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/gui/components/EditBox.java) 提供 `setResponder(Consumer<String>): void`、`setValue(String): void`。这些是源码签名证据，不把替身编译当成 NeoForge ABI 或实际 UI 验证。

## 本次执行与待验

- `python3 scripts/run_isolated_tests.py --java <临时 Java 25> --javac-classpath <临时 compiler classes> --junit-dir <9 个已校验 jar> --converter-gson-classpath <上述自编 Gson classes> --with-static`：**553 项 JUnit 通过、0 跳过，另有 5 项既有重入 XFAIL**。其中默认集合 539，额外 converter 8 和 JSON/磁盘 6；XFAIL 不是通过项。展示柜静态检查 3/3、三语言 HUD 键静态检查 3/3，含负控。详细范围见[测试说明](../../tests/isolated/README.md)。
- Java 来自 `jdk4py` 25.0.5.1 运行时，编译器是从 npm `@project516/java-web@0.1.3` 提取的 25.0.5 classes；包完整性按其元数据校验，但二者都不是独立认证的完整 JDK。9 个 JUnit/support/ASM jar 在运行前按仓内固定 SHA-512 校验。
- 本次单独尝试 `./gradlew test --no-daemon`：wrapper 下载 Gradle 9.2.1 时 SSL EOF，**未进入配置或编译**；临时运行时也不是完整 JDK。`d429ae8` 的已有 CI 成功只属于旧源码，不包含这里的未提交改动；本次没有正式 Gradle、真实 NeoForge 依赖编译、jar 或 CI 结果。
- 尚需正式 JDK/依赖下 `clean test build` 与 jar 审计；再用本线构件分别测展示柜无光影/Iris、PAL 人偶和本地/远端玩家、HUD 保存重启/两种 GUI 缩放/开镜/F1、旧配置及坏档，按专服测试清单覆盖专服与双客户端。真实枪包、多人、PAL、GPU、光影和加载器事件均未验。5 项已知弹源重入 XFAIL 与热像实验遮挡风险仍未解决。本次不发布、不打 tag、不合并。
