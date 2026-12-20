# 姊妹 26.3 全生产树路径清单与待验差异（2026-12-03）

> **结论：目前不能确认全量行为移植，也不能据此发布或合并。** 下表是文件路径与 Git blob 的机械比较，不是逐项功能验收；同名不同内容不必然缺失，改名或跨加载器替代也不必然等价。已有部分语义审计，仍有大量不同源码待逐项核对。真实构建、实际 jar 和游戏验证须单独报告。

## 范围与复现

固定姊妹 Fabric 树 [`1e7d2fa5b316109c5eba0a961ce436d3f99dbe28`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/1e7d2fa5b316109c5eba0a961ce436d3f99dbe28)，与本 NeoForge `d429ae8` 起点加当前工作树比较。`src/main/java`、`src/main/resources` 及 `src/lrtactical_assets/resources` 共 **6,371 个姊妹生产树 blob**，均以 GitHub 未截断的递归 tree 中的 Git blob ID 核验后比较。姊妹的 `build.gradle` 将其中部分可选集成源码排除编译；清单仍保留这些路径，不把它们自动当作可用功能。清单不包括构建脚本、测试、文档、构建依赖或运行期生成文件；要判断功能不能只看它。

| 区域 | 同路径相同 | 同路径不同 | 仅姊妹 | 仅本线 |
|---|---:|---:|---:|---:|
| Java | 683 | 477 | 173 | 79 |
| 主资源 | 4,725 | 31 | 8 | 28 |
| LR 独立资源根 | 273 | 0 | 1 | 0 |

共 797 条不同路径见 [`SISTER_263_FULL_PRODUCTION_1E7D2FA_20261203.tsv`](SISTER_263_FULL_PRODUCTION_1E7D2FA_20261203.tsv)。本表反映该清单生成时的工作树，不代替其后续变更的重算。

例如，取得固定快照与 Git tree 到仓库外后可执行：

```sh
gh api 'repos/q14433686-arch/TaCZ_Refabricated_Unofficial/git/trees/1e7d2fa5b316109c5eba0a961ce436d3f99dbe28?recursive=1' > /tmp/sister-tree.json
python3 scripts/inventory_sister_production.py --snapshot 1e7d2fa5 \
  --sister-dir /path/to/extracted-1e7d2fa5 --tree-json /tmp/sister-tree.json \
  --output /tmp/sister-production-diff.tsv
```

脚本保留 `31ebae52` 作为历史默认快照；最新快照必须显式选用 `--snapshot 1e7d2fa5`。它只接受预设提交、校验文件模式和 blob，拒绝符号链接；不连接网络。7 项脚本单元测试覆盖两个快照选择、独立资源根、篡改和异常模式，不测试源代码的运行语义。

## 已核对的部分，非全部结论

- 18 个本线独有的 `test_*` 索引和配方是姊妹此次删除的旧测试数据；本线创造栏显式保留它们，以兼顾既有世界及测试流程。它们会使本线内容与姊妹不同，不能称逐文件全等；是否需要迁移或删除须结合既有世界兼容性决定。
- 姊妹独立根中唯一同路径缺失的 `flammable.png`，本线安装态在主资源根以相同 SHA-256 `f16ff403b1c824a0353809d5f6095859a6f8b81a1dc1440deb2fc625c70a7fca` 存放，记为账本的 `override-main`；撤回时恢复独立生成的占位图。其余独立根 273 个路径逐字节相同。
- 姊妹主资源独有 8 项中，Fabric 元数据、access widener 和 mixin 配置不应照搬到 NeoForge；MAE MIT 许可在本线以不同文件名保留；`tacz_ammo_query` 的三个语言文件所含键已在本线 `assets/tacz/lang/` 三种语言中提供。加速渲染的 Fabric mixin 配置和实现需按双方实际构建/禁用状态理解，而非按路径判等。
- 五个新增 LR Fabric mixin 的本线接点及易燃、背刺、盾牌的已知时序差异见[候选记录](SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md)。本线还保留有意不同的输入安全门禁；这些不是实机等价证明。
- 全树方法名机械筛查发现 GUI 路径需要额外复核。固定 MC 26.3 [`Screen` final 提取入口](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/gui/screens/Screen.java) 虚调用子类，旧本线基类注入无法覆盖子类调用 `super` 前后或不调 `super` 的部分；[`GuiRenderer` 的 PIP 准备](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/gui/render/GuiRenderer.java)发生在后续绘制阶段。[NeoForge `ClientHooks.extractScreen`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/client/java/net/neoforged/neoforge/client/ClientHooks.java) 的 Pre/Post 在 final Screen 外。本线候选包围常规 `Gui` 提取、final Screen 入口和延迟绘制，令手部/世界 GPU gate 共同识别作用域。14 项替身契约及 4 项静态接线检查通过；混合旧 GPU gate 的合成环境有 3 个反例失败，无作用域的 GUI 提取 wrapper 另有 3 项失败。`70a1c9b` CI 的 4 项目标形状测试从真实编译 classpath 读取客户端字节码通过；真实 Mixin 注入、客户端、PIP 和 GPU 尚未验证，见 [`MESH_LOADER.md`](../MESH_LOADER.md)。
- 正常世界调用链的源码核对：[`LevelRenderer.render`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/LevelRenderer.java) 先 `submitFeatures`，再 `prepareFrame` 和 `executeSolid`；本线枪节点提交时经上下文和 GPU gate 选表，正常绘制后清表，`GameRenderer.extract` 帧首也清表。预期的瞄具二次世界遍在主世界调用之前顺序执行。第三方真正嵌套世界渲染仍可能共享全局 `WORLD_DRAWS`，而 `insideLevelRender` 是 HEAD/RETURN 布尔标志：内层返回可提前清掉外层标志，异常也可能遗留到帧首清理。此路径没有被新 GUI 测试修复或实机验证。
- 姊妹 Iris 1.12 把裁剪 alpha/blend 和 add 的手部/世界用途拆成不同管线。本线仍共享对象，但对已成功指派的 HAND 管线在 `WorldRenderPass.overridePipeline` 按实际 phase 改键，并在 Iris 遍历映射时补预热另一 phase；这是不同实现，不是天然等价。3 项新增组合替身测试核对 alpha/blend/add 的共享、归属和阶段选择；临时禁用选择后其中 2 项失败。emissive/OIT 不由该 HAND 重映射覆盖；实际 Iris 发行 ABI、注入、创建时序及画面均未验，详见 [Iris 记录](SISTER_IRIS_112_FOLLOWUP_20261203.md)。
- 早于本次更新的姊妹生产差异与明确未回迁项（包括抗性作用时序、Iris catch-and-skip guard 和默认关闭的热像实验）见[加载器差异记录](SISTER_263_DIFF_FOLLOWUP_20261203.md)及[后续审计](SISTER_263_AUDIT_FOLLOWUP_20261203.md)。这些是未清零的行为差异，不能因为本次增量已经处理就宣称全量。
- `destroy_multiplier` 本线未实现，但姊妹最新源码也未实现，姊妹 README 明确注明；因此它是**相对原作**的已知缺口，不单凭此项判断相对姊妹漏移植。原作方块射线与 26.3 原版爆炸算法不同，扩大半径不是等价替代。
- 原作 issue 的请求针对姊妹 Fabric 移植，程序作者明确不是代表全部美术作者的正式授权。本线按用户要求照搬非官方、非商业、署名、All Rights Reserved、不可单独分发与可撤回条件；这本身不证明请求范围自动扩及此 NeoForge 仓库，见[原文和 NOTICE](../../LICENSES/LRTactical-Assets.NOTICE.md)。默认枪包四份不同 Lua 的许可范围仍需人工核实，不能伪称已获许可。

## 剩余门禁

尚需逐项审查不同/独有生产路径及外部 API 对应关系。`a95baec` 的 CI 已完成构建、正式测试与 jar 内容审计，最终 `clean test build`、许可确认及真实客户端、专服和多人验收仍未完成；须覆盖网络、LR 资源/撤回、工作台、盾牌、背刺、易燃、动画与渲染。隔离替身、CI、路径相等或姊妹实测均不能替代这些证据。五项弹源重入 XFAIL、热像遮挡风险及已记录的跨加载器行为差异仍开放；具体状态以对应记录为准。
