# 26.3 隔离契约测试（不是完整构建）

这是一条在 Gradle / Maven / 游戏依赖暂时不可达时可复现的**补充验证路径**。它运行
真实 JUnit Jupiter 5.12.2、仓库中的 LuaJ，以及明确列出的当前生产源码或方法；其余
Minecraft、NeoForge 容器、事件总线和模组注册由 `fixtures/` 等替身提供。它不能证明完整
工程可编译、NeoForge 运行正确、网络互通或 GPU 渲染正确，也不替代正式 JUnit、专服或实机验收。

## 运行

需要 Python 3.10+、JDK 25（`java` 和 `javac`）、本仓库已有的 `libs/luaj-jse-3.0.1.jar`，
以及项目指定版本的 8 个 JUnit/支持 jar 和 1 个 ASM jar。二进制不加入仓库，临时编译产物自动删除。

```bash
# 有 Maven Central 网络时，显式允许下载缺失的依赖到临时目录：
python3 scripts/run_isolated_tests.py --fetch-junit --with-static

# Maven 被阻断但 GitHub API 可达：可显式使用固定提交的第三方镜像，仍逐个验 SHA-512。
python3 scripts/run_isolated_tests.py --fetch-junit-github --with-static

# 离线：将 9 个指定名称的 jar 放在同一目录；不发出网络请求。
python3 scripts/run_isolated_tests.py --junit-dir /path/to/junit-jars --with-static
# 也可设置 TACZ_JUNIT_DIR。--java 和 --javac 可显式选择 JDK 25 可执行文件。

# 可选 converter 及档案/近战 JSON 契约：额外提供 Maven Central 的 gson-2.13.2.jar。
# 运行器先按固定 SHA-256 验证 jar；不会自动下载 Gson。
python3 scripts/run_isolated_tests.py --junit-dir /path/to/junit-jars \
  --converter-gson-classpath /path/to/gson-2.13.2.jar --with-static
# 也可明确传入 classes 目录，但无法验证其来源，会打印 unverified 警告。

# 将已知问题也作为失败门禁：当前会以退出码 2 结束。
python3 scripts/run_isolated_tests.py --junit-dir /path/to/junit-jars --fail-on-known-issues
```

两种下载选项都可配合 `--junit-dir DIR` 缓存依赖。默认不下载；明确选择后，只访问固定的
Maven Central 路径或固定提交的第三方 GitHub 镜像。所有 9 个 jar **运行前**按独立核对的
SHA-512 验证，已存在但不匹配的文件不会被执行或覆盖。HTTP 429/502/503/504 在同一选定地址
最多重试 3 次（间隔 5、15、30 秒）；`Retry-After` 支持秒数与 HTTP 日期，超过 60 秒或
无法解析时直接失败，不私自切换镜像，其他网络错误及校验失败不重试。针对 Actions 的
Maven 429，build workflow 显式选用 `--fetch-junit-github`，不是下载器暗中回退；本环境也从
该镜像下载并核验了全部依赖（ASM 另由 Apache Groovy 清单交叉核验）。脚本的 `--javac-classpath` 是给仅有
Java 运行时、另有 compiler 类的特殊环境使用；通常不需要。本次使用 `jdk4py` 25.0.5.1
运行时和从 npm 的 `@project516/java-web@0.1.3` 临时提取的 javac 25.0.5 类；分别校验
PyPI 元数据的 SHA-256 与 npm 元数据的 integrity，但不是对这些元数据的独立认证，也不是
完整 JDK 发行包。正常环境建议使用完整 JDK。

默认退出码 0 表示“通过项成功、且下列预期失败均被准确重现”，**不表示这些问题已修复**。
默认的 21 个通过集合分别要求发现 `SuiteLauncher` 中登记的 145、58、76、43、38、16、10、10、2、10、9、52、5、10、10、16、13、11、34、24、54 项
（共 **646 项**）；显式提供 Gson 后再运行 8 项 converter 与 6 项 JSON/磁盘契约（合计 **660 项**）。
各集合均不能跳过或中止；mesh 与其他同步集合共用一次替身编译。converter 的 Minecraft、
NeoForge codec、升级器、overlay 解析器和服务器均是替身，不等于执行了真实转换链。
官方 Gson 2.13.2 jar 的 SHA-256 必须为
`dd0ce1b55a3ed2080cb70f9c655850cda86c206862310009dcb5e5c95265a5e0`；
classes 目录只为显式试验保留，不检验内容，结果不能称为官方构件验证。
有意改变数量时须审查并更新清单计数。已知问题与通过项分开执行：每项必须因带 `XFAIL:`
的预期断言失败；跳过、其他异常或意外通过都返回 1，要求重新审查并将修复后的测试移入
通过集合。`--fail-on-known-issues` 在已知问题存在时返回 2。`--with-static` 额外执行三个
严格 block/recipe 检查、20 个变异/基线测试、32 个同步接线检查、6 个互动键标签
合成契约、7 个姊妹路径清单自检、4 个热像 UI/shader、3 个展示柜材质、3 个 HUD 语言
和 4 个 GUI 作用域静态接线检查；LR 资源严格检查、工作台 10 项、盾牌材质 3 项、
背刺接线及变异 3 项、临时副本撤回 6 项、Lua API 静态变异 7 项、资源移植 18 项及合成 jar 审计 21 项；
另有严格版本一致性检查。
完整撤回原作资源后，盾牌材质检查中的原作 display 引用项会明确跳过。
27 个测试运行器自检每次执行，包括限流/网关错误的同源重试、限时和拒绝不符摘要的合成用例。
标签契约不运行 Minecraft；`src/test` 下的真实 `TagLoader` 和 NeoForge 配置定义测试属于 Gradle 套件，不在隔离套件内。
姊妹原始 shader 与生产实验 shader 的可选 Vulkan 探针及已知遮挡反例见
[实验选项记录](../../docs/records/THERMAL_EXPERIMENT_OPT_IN_20261203.md)，不属于这个 JUnit 计数。

## 本次执行结果（2026-12-03 的源码候选快照）

本次以 Java 25 运行时、独立 compiler 类、校验后的 JUnit 依赖及 Gson jar
执行 `--with-static --converter-gson-classpath`：**660 个 JUnit 通过、0 跳过，另有 5 项既有 XFAIL**。
完整撤回资源的临时副本也执行相同集合，另有 1 项依赖原作盾牌 display 的静态测试跳过。
其中默认集合 646 项，可选 converter 8 项和 JSON/磁盘 6 项；Gson 2.13.2 来自第三方镜像，
匹配上述固定 SHA-256，但不是从官方发行源独立认证。HUD 和 LR 的多数集合使用
简化 Gson 树替身；可选 JSON/磁盘集合才使用显式提供的 Gson。`a95baec` 的 [CI build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50571309620)
独立隔离任务使用固定 GitHub 镜像并通过默认 646 项及已知问题探针；该 CI 未启用可选 Gson 集合。
详情、源码对照与未验清单见[LR 后续记录](../../docs/records/SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md)；
[选择性快照记录](../../docs/records/SISTER_263_UPDATE_1E7D2FA_20261203.md)是更早阶段。此前使用自编 Gson
的 498 项结果只属于旧快照，见[生产差异后续记录](../../docs/records/SISTER_263_AUDIT_FOLLOWUP_20261203.md)。

热像材质的 13 项编译生产 `ScopeThermalMaterial` 和三个 accessor，检查开关/光影门禁、
管线参数、裁剪范围、同纹理缓存、设备不可用回退和风险日志；设备、Iris、配置、模型和 GPU
均为替身。`--production` Vulkan 探针中的 10 个合成遮挡 XFAIL 另计，不能当作安全通过。

下表描述当前隔离候选的测试边界。代码提交 `577a242` 的
[CI build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48988262402) 成功，
但日志下载 EOF、无法核对测试数量，且不包含后续实体数据持久化修改。
持久化提交 `a4d621e` 的 [完整 build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48990267342)
及战利品提交 `b0a5ab9` 的 [完整 build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48991552837)
在解析 NeoForge 依赖时失败，两者的隔离任务通过，不是正式编译或游戏集成通过。
之后 `57817a2` 的[完整 build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/49004518630)
和 [compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/49004518649) 成功：
真实依赖下 JUnit 154/154，实际 jar 内容核对通过；LR/客户端连接的 38 项集合仍使用替身。
| 检查 | 结果和边界 |
|---|---|
| 通过集合 | **661 个 JUnit 测试通过，0 跳过**：主集合 145、LR/PAL 与客户端连接 58、LR 战斗/输入/效果/投掷物 76、HUD 43、实体数据 38、同步键注册表 16、握手 10、战利品 10、REI 2、Controllable 10、YSM 9、生产 API/旧 Iris 52、惰性 Iris 5、WorldShader 10、HAND 材质 10、scope target 16、热像材质 13、Molang 11、光照 35、mesh 24、其他同步 54、可选 converter 8 和 JSON/磁盘 6；未传 Gson 时为 646。注册表/握手、最后两个同步/mesh 集合各自共用编译、分 JVM 执行；边界见下。 |
| 物理弹药 / 事务 | 21 个新方法，包括嵌套事务、箱子回写失败、非玩家 capability、部分弹源、掉落拒绝、弹匣 129 发、燃料/创造/虚拟弹及 250 组固定种子的卸弹守恒场景。背包/物品/世界均是替身；新增的 ephemeral server provider 在隔离集里也是占位实现，并未启动服务器。 |
| 配件 | 现有 8 个方法加 7 个新方法；包括 staging、副手与盔甲槽、toss 取消/实体拒绝、插入异常回滚及事务提交回调抛异常。事件和物品仍是替身，回调异常测试只是记录“提交后可能抛错”，不是重试安全保证。 |
| 配件内联脚本 | 8 项直接编译生产 `AttachmentScriptManager`，使用仓库 LuaJ 3.0.1 和 logger 替身，覆盖标准库初始化、受限全局、错误回退及独立 globals；LuaJ 的字符串元表仍是 VM 级共享，不能视为完全安全沙箱。 |
| 换弹、重生与 Lua | `ReloadContractTest` 24 项（含 1 项真实 Taurus 动画 Lua 与替身父状态机）、另有 25 项真实换弹 Lua 契约；从当前源码提取 21 个 script API 方法、`defaultReloadFinishing` 和动画 `hasAmmoToConsume`，并编译完整的 `PlayerRespawnEvent`。玩家、弹源、相机、组件和时钟均为替身。M870、M1897、Taurus、M4A1 的部分正常路径读取当前 JSON 的脚本名、容量、枪机与参数。 |
| 光照 / 展示柜 | 31 项使用生产 `WorldFlashFrame`、`SurfaceLights`、`RackSurfaceLight`、`SpillField` 和 `DisplayRackRenderer`；覆盖 96 条对象射线、96 条 rack 射线、16 个 rack、遮挡、嵌套/PIP/shadow **模拟**、清理/代次、延迟快照及剪枝植物模型四边形的全亮叠加。另外 4 项编译生产 `DisplayRackHighlight`，以替身交错提取、延后提交与变更柜体状态，检查每次回调捕获独立快照。世界、模型、事件、投影和 GPU 是替身；`NativeMuzzleEffects` 仅提取三个方法体。 |
| Poly mesh | 24 项编译生产法线解析、CPU snapshot/提交门面、光照策略、geo parse cache 和实际重载监听器，从生产源码提取 GPU 缓存及纹理预触碰方法体；覆盖缓存清理、屏障和失败重试，以及诊断开关、畸形法线、光照、VBO 延迟释放和 CPU 镜片裁切 gate。资源、JSON、矩阵、collector、执行器和 GPU 均是替身；不能证明真实视觉或 GPU 生命周期。 |
| GUI 提取/绘制作用域 | 主集合中的 14 项编译完整生产 wrapper 并手动调用其 handler，提取生产手部/世界 GPU gate，模拟 HUD、NeoForge 事件、子类调用/不调用 super、嵌套、异常、延迟 PIP 和世界 PIP。旧 GPU gate 在 3 个反例失败，无作用域的外层 GUI wrapper 在另 3 个反例失败；Screen、事件顺序、渲染器、MixinExtras 和 GPU 状态均为替身，未实际执行字节码注入或渲染。4 项静态检查核对挂点与接线；`70a1c9b` 的 4 项正式 class 文件形状测试从实际 Gradle 编译依赖读取目标并通过，不属于此隔离集合。 |
| Controllable | 10 项编译实际 facade、内部实现、枪械震动参数和射击模式；检查缺模组隔离、绑定注册、重绑定/断开/界面状态、配置和震动分支。控制器 API、事件仲裁、玩家及按键处理均为替身，不代表发行 jar ABI 或真实游戏兼容通过。 |
| LR、PAL 与客户端连接 | 58 项编译 LR 生产类及提取的事件/处理方法：检查 reload 顺序、Lua 查询、来源连接和玩家身份，实体数据/时间戳/库存包处理，`CombatData` 连段，4 类反馈消息及 PAL 工厂/移动层。新增 PAL 移动 7 项覆盖缺片段停止、停止排队后恢复、资源重载、层和玩家隔离；前两项先红后绿。PAL、Gson、碰撞、连接、世界、菜单和包均是替身，不验证真实 PAL、Netty 或游戏。 |
| LR 战斗、输入、效果、盾牌与投掷物 | 76 项：15 项编译生产 `CombatProperties` 并检查服务端视线、连段、缓冲、切换/死亡和重入；15 项编译生产输入类并用 SDL 值替身检查按键、重绑定及交互冲突；6 项编译效果保护和 mixin 处理方法，模拟移除事件与嵌套/异常；8 项提取投掷物基类方法，检查碰撞终止、引信与幂等；14 项编译战斗事件监听、易燃效果和背刺逻辑，其中 6 项检查蓄力门槛、自定义近战及事件身份重入，原逻辑在其中 4 项先失败；18 项分别提取闪光盾 mixin 的格挡事件回调与 `onBlocked` 副作用方法，模拟拒绝、限额、替换物品及破损，另编译完整盾牌 mixin 源码。盾牌事件的 4 个反例先失败后通过。玩家、注册表、物品、耐久、世界、Mixin 注入、事件总线和网络均为替身；不编译完整盾牌物品类及投掷物子类，也不验证真实伤害或多人。另有 4 项真实总线探针及 1 项 helper 字节码形状测试，在 `95324db` 的正式 CI 通过，不计入本集合；实体仍是未构造的探针，不执行真实攻击。 |
| HUD 分享、编辑和渲染 | 43 项编译生产 Screen、颜色选择器、规则选择器、渲染器、HUD1/2/3 分享、档案、窗口桥和外部转码器：5 项分享、3 项档案树、5 项桥、12 项转码向量、9 项几何/透明度/运动、7 项 Screen 回调和 2 项规则选择。透明度新增反例 29/32→32/32。GUI 控件、枪械索引/物品、Gson 树、配置、窗口、矩阵和绘制均为替身；不是 GPU 截图、真实剪贴板/字体/界面或真实账号存档。另有 3 项语言键静态检查。 |
| 实体同步数据 | 38 项编译生产 holder、provider、NBT 序列化器，并提取 Clone、tick、入世界、开始追踪、class-key 登记和类型匹配方法；检查保存标记、坏 serializer、旧数据导入、同 ID、死亡过滤、待发队列、`Entity` 基类、四种同步模式及 null 值比较。入世界模式反例 33/35→35/35，空值反例 35/38→38/38；NBT codec、实体、注册表、attachment 和网络全是替身，Clone 值仍可能浅共享；不执行真实 mixin、磁盘 I/O 或联网。`5079fdf` 另有 7 项真实 NBT/attachment 测试和 1 项注册表/NBT 测试通过，使用无世界实体或 headless 服务器；包括非法标识符返回 null 的比较，不属于此集合。 |
| 同步键注册表 | 16 项直接编译完整生产 `SyncedEntityData`、holder 和 serializer，检查 class/data-key 身份、映射和 NBT 形状；新增未知键、迭代异常、重复 ID/键、负 ID、注册及并发读取快照契约从 9/16→16/16。fastutil、NBT、NeoForge、实体和包仍是替身；`a408edc` 另有 1 项真实 fastutil/注册表/NBT 正式测试通过，包含追加的无效映射断言。单次读取看到完整快照，但跨多次读取和连接切换不是事务。 |
| 同步键握手 | 10 项提取生产处理及 decoder 方法并编译生产注册表，使用独立线程、排队调度器、连接和字节缓冲替身。第一组 0/4→4/4，断连 4/6→6/6，计数 7/9→9/9，重复映射应答 9/10→10/10；decoder 仅替换提取方法的类名。`a408edc` 的 3 项正式测试通过，使用真实接口、注册表和缓冲区，但调度/连接仍为模拟。不执行真实 Netty 事件循环或客户端/专服配置阶段；连接状态检查与映射更新不是原子操作。 |
| 枪包战利品 | 10 项运行生产 global loot modifier、注入器和提取的子表方法，模拟目标 ID、管理器替换、未知表、数量分割、禁用物品和失败回退。loader、codec、上下文、物品与原版 stack splitter 均为替身；不加载真实数据包或开箱。`5717c0b` 的 2 项正式注册表/JSON codec 测试通过，不属于此集合。 |
| REI | 2 项编译生产配方 display，用替身检查配方位置 ID、类别和材料输入；不加载真实 REI。 |
| 可选 Gson 测试 | 8 项编译真实转换器及相关源码，用显式提供的 Gson 和 codec、升级器、overlay、服务器替身执行合成包；另 6 项编译实际 `TuningProfileStore` 和 `CombatData.Deserializer`，使用临时文件与真实 JSON API 检查 HUD 旧档/坏档/账号及近战数据。最新 jar 来自第三方镜像，匹配固定 SHA-256 但未从官方发行源独立认证；游戏配置、标识符、碰撞等仍是替身，不覆盖真实目标 codec、游戏存档或资源重载。 |
| 抛壳 / 输入 / 相机 / 工作台 | 17 项：提取生产 shell 节点注册、相机后坐力应用及工作台 `renderLeftModel`，检查名称/索引、玩家旋转增量与诊断开关、外层 scissor 交集及完全不相交时不提交；编译生产输入门禁和相机监听器，检查 32 种输入上下文、缺鼠标及诊断异常回退。GUI、模型解析、玩家、曲线和动画数学均为替身，不是游戏输入或画面验收。 |
| 靶矿车 | 3 项从生产方法提取 `shouldSourceDestroy`，对可控父类替身检查非爆炸委托、爆炸返回 false 及虚调用不影响其他矿车。相关回归先红后绿；不执行真实 `VehicleEntity.hurtServer`、伤害累积或游戏测试，也不证明对爆炸完全免疫。 |
| 生物跨维度 | 4 项从当前生产类提取生物/玩家处理方法和 mixin 回调，检查返回的新实体、null/非生物/不持枪、玩家排除和玩家独立处理；实体、事件和 Mixin 回调均为替身，不执行真实传送或 Mixin。静态接线在旧代码上先失败后通过；这四项行为测试在修改后新增。另在临时 LaunchWrapper 中将生产 mixin 应用于合成目标并测成功/失败/取消/同维度，见[源码记录](../../docs/records/SISTER_263_DIFF_FOLLOWUP_20261203.md)，仍非 NeoForge 游戏测试。正式 JUnit 的描述符测试不属于此隔离集合；它在 `6b65cd7` CI 中通过，但不证明 Mixin 命中。 |
| 子弹抗性别名 | 2 项编译生产 `ModAttributes`，在简化注册表替身中验证本线 ID、属性值域及姊妹 ID 指向同一属性；缺别名反例先红后绿。隔离集合未运行真实事件总线或 codec；`6b65cd7` 的另两项正式 JUnit 在真实注册表和 JSON 属性 codec 上通过，不等于 NBT/游戏验证。 |
| 条件工作台配方 | 14 项编译生产 `TableRecipeManager`，用合成资源、注册表判断、条件回调、Gson 树和父类检查新旧目录覆盖、native 条件门禁、注册表异常失败关闭、包装体及双缓存；缺少 NeoForge 条件门禁的反例先红后绿。这不是实际注册表、Gson 解析或重载；`df82797` 的正式 JUnit 另有 6 项真实条件 codec/合成上下文测试，和 1 项使用临时数据包文件、实际注册表及 staged tag 的资源加载链路测试，均通过。后者不覆盖数据包发现、玩家同步或真实世界，详见[记录](../../docs/records/SISTER_263_DIFF_FOLLOWUP_20261203.md)。 |
| 物品名称 | 4 项分别提取枪、弹药、配件和工作台物品的公共 `getName` 方法，检查有效键原样返回、缺失或空白名称使用错误翻译键、缺索引或 POJO 时委托父类。缺名和空 POJO 替身反例先红后绿；后者只是防御性场景（正常索引工厂不接受空 POJO）。索引、物品、翻译组件均为替身，未启动专服，也未验证真实资源同步。 |
| Iris scope 预热恢复 | 10 项直接编译生产 `IrisScopePipelineCompat`，对模拟的 Iris/Voxy 管线管理器测成功和切换后抛错、目标维度缺失、Voxy 异常、恢复失败、双重失败诊断、阴影钩子回执及固定 scope ID 跨维度缓存。真实源码的 `PipelineManager.preparePipeline` 可以在改变当前管线后调用其他代码；替身模拟这种失败和缓存形状，但不能证明实际错误发生或恢复必然成功。mixin 是否接线只做静态检查，未加载真实 Iris jar/GPU。 |
| 同步 / CPU 渲染算式 / 其他 | 5 个 gzip 分块/乱序/尺寸检查；已有时间、调度、版本谓词、准镜 hull、距离作用域、光晕与第一人称投影算式测试；`DisplayBake` 原类的现有 2 项及 1 项新增并发测试。向量是替身，没有真实 `FriendlyByteBuf`、协议协商、GPU 或 mixin。 |
| YSM / 生产 API | 实际 `YsmCompat` 对独立 MC/NeoForge 替身测 9 项；再将该门面与真正的 `IGun`、`IGunOperator`、`IClientPlayerGunOperator`、`ReloadState`、`FireMode` 一起编译并测 5 项（下层游戏/索引类型仍为替身），包括 `NoOp.unloadAmmo()` 和真实方法描述符。未加载 YSM 发布 jar，不能证明跨模组 ABI 或运行效果。 |
| 光影阶段 / GL | `ShaderCompat` / `IrisCompat` 分 JVM 使用旧 `INSTANCE` 和惰性 `instance` 替身，测同帧阶段、透明性、创建/销毁重建和失败回退；12 项 `IrisThermalDepthBias` 替身测试覆盖未启用 pack、Vulkan、未知后端、无当前上下文、嵌套/异常/线程隔离及 OpenGL 状态恢复。GL 不是真正的 native/GPU 调用，capabilities 存在也不能证明 native context 正确。未加载 Iris 发布 jar，不验证 PIP 或真实 phase attachment。 |
| Iris WorldShader / phase | 生产 GLSL scanner 对跨 stage 冲突、宏/续行和不明确 `main` 保守回退；生产 binding 对 10 项假纹理/假 Iris 测试检查 per-draw、失效/外部 view、marker 和登记失败。HAND 材质集合新增 3 项组合检查：裁剪 alpha/blend/add 共享材料与生产阶段选择器的关系，以及非 HAND/emissive 不被选择器认领；临时禁用阶段选择后 2 项失败。API 集合另测 phase 枚举、时间退避与 ASM 合成 class 形状；Java 25 class 头的回归在旧 ASM 9.7.1 下先红、换为 9.9.1 后通过，仍不是实际 Iris class。三生产 mixin、plugin 和桥另用临时模拟加载器及合成目标做正负检查，不能证明目标发行 ABI 或 GPU。 |
| Iris HAND 材质登记 | 10 项中的原有 7 项一起编译生产协调器、反射门面与四组材质登记，替身覆盖 12 个 HAND 管线的失败重试、其他组续跑、外部已有 assignment、对象身份和成功去重。两项先红后绿验证 extract 注册请求不直接触发 `touch()` 编译、异常后恢复及下个有效 tick 处理；编译器、Iris 和 GPU 仍为替身，不证明真实线程安全或首帧已预热。 |
| Scope target 生命周期 | 16 项直接编译生产 `ScopeMaskTarget` / `ScopeMaskTextureHandle`，用替身纹理、view、窗口和更接近 MC 行为的注册表检查首次清零、帧中延迟 resize、下一帧替换、登记释放后恢复、前/后登记异常、缺失 view 回退、分配/清屏失败及旧资源销毁失败。三个回归先红后绿；活动 pass 内首次清屏会失败并禁用 mask。一个测试**刻意记录**构造中途失败可能留有未关闭的纹理，并非资源安全通过。帧起始钩子和上一帧标记复位由静态规则检查；未运行完整 `ScopeMaskRenderer`、真实 TextureManager、GPU 或异步命令，也未证明嵌套 extract / 跨帧借用安全。 |
| 粒子 Molang | 67 个实际 Molang 源文件、粒子上下文和环境以真实 ASM、上游 MAE 接口源码及实体替身测 11 项。未加载 MAE 发布 jar，也未测试粒子渲染。 |
| 已知问题 | **5 个预期断言失败**单独输出，见下表；不计入上述通过项。严格已知问题模式按预期返回退出码 2；另有 scope 构造中途潜在资源泄漏等未实机验证风险。 |
| 静态与脚本检查 | 27 个运行器自检、20 个 block/recipe、32 个同步接线、6 个标签、7 个清单、4 个热像、3 个玻璃模型、3 个 HUD 语言及 4 个 GUI 接线检查；安装状态下 LR 工作台 6、盾牌 3、背刺接线 3、撤回临时副本 6、Lua 7、资源移植 18 及合成 jar 19 项通过；严格版本和静态门禁通过。完整撤回副本的盾牌原作引用项跳过；撤回测试只检查复制的资源和源码形状；合成 jar 不是当前真实构件。另行运行的 CI 日志脚本与策略静态测试为 19/19。 |

CI 提交消息含 `[no-ci-log]` 时仅禁止 arena 推送任务把诊断日志写成新的分支提交，
不会跳过 push 或 PR 检查；编译日志另作为 Actions artifact 保存，完整 build 与隔离
套件的输出仍在 Actions 日志中。它用于避免 CI 写回改变已审计的 PR HEAD，不改变默认
未加标记时的日志回推行为。策略测试是静态检查，不代替实际 Actions 运行。

编译器只接收 [`scripts/run_isolated_tests.py`](../../scripts/run_isolated_tests.py) 明列的
生产/现有测试源码及隔离测试源码，并使用空 sourcepath；不是全工程类型检查。
`ModernKineticGunScriptAPI`、`ModernKineticGunItem` 和 `GunAnimationStateContext` **不是整类
编译**：每次提取指定方法体放进临时 fixture 类，fixture 自己提供字段、绑定、相机、时钟和缓存。
提取器遇到签名变化、重复、未闭合或 text block 会失败。LuaJ 使用从
`ScriptManager.secureStandardGlobals` 提取的当前方法及真实 `ReloadState` 的 ordinal；
默认 JSON 由独立的 JSON-with-comments 解析器生成 fixture，不是生产 Gson 资源加载流程。
真实 Taurus 动画脚本使用替身父状态机和音画回调，不代表真实客户端时序。

原先六个 Lua 合成失败现为普通通过回归：默认 M870 缩容、Taurus 缩容、xmag 已占枪膛、
旧 M870 零弹源上膛、默认 M870 缺 timing、Taurus infinite 无备弹。当前默认包相对姊妹 `820a1065` 有且仅有四个不同的 Lua 文件：
`m870_unload_gun_logic.lua`、`m870_gun_logic.lua`、`taurus943_gun_logic.lua`、
`xmag_reload_logic.lua`；其余 4,172/4,176 文件逐 Git blob 相同。xmag 新调用
`finishMagazineReloadFromReserve`，脚本必须与含该方法的候选代码一起分发，不能假设它可在
旧版模组单独使用。已扣弹的缩容溢出保留在原枪，可能暂时超过容量；这不是任意弹源的事务保证。
重生自动换弹在生存模式下即使 `reload.infinite=true` 仍消耗备弹，保留姊妹 respawn 语义；
普通换弹的 infinite 不扣备弹，两者差异已用替身测试而非擅自合并。姊妹客户端与本线旧代码的
动画备弹查询均未检查 infinite；新候选对有效枪栈检查 infinite，并对未绑定/已空栈返回 false。
隔离测试对默认 Taurus 动画脚本配置 infinite/无备弹作了先红后绿的分支验证；默认 Taurus
枪械 JSON 中这一选项缺省为 false，不能称为默认配置的游戏内复现。

临时独立变异审计在工作树外生成源码和脚本副本：恢复四个姊妹 Lua、移除已扣弹保留或
重绑检查、绕过默认/重生助手、改变 infinite 及动画判断、移除光照清理/恢复/PIP/延迟绘制
保护，共 **21/21 个变异被 JUnit 断言捕获**。变异脚本是临时审计工具，不进入仓库或 CI；
这只说明现有替身测试能检测这些特定改动，不能代替实机或证明任意错误均能检出。

本次另外在临时目录对 Iris/生命周期做了 12 项变异：只支持旧单例、缓存失效实例、移除
GL 门禁、帧中立即重建 target、嵌套重放丢失外层状态、错误上下文、跳过纹理清零、
分配失败时销毁仍被引用的 view、声称替换纹理保留了上一帧像素、使用陈旧登记标志、
发布时重复读取可能失败的 view、误接受缺失的 view；**12/12 被对应替身断言捕获**。这些不是对渲染集成的验证。

### 已知失败：合成重入，不是游戏内复现

| 测试 | 本次观察 / 边界 |
|---|---|
| `reentrantSourceDestroysGunAndRejectsRefund` | 弹源在扣除时销毁原枪栈且拒绝退回：1 发不再可访问。 |
| `reentrantSourceFillsIntCounterAndRejectsRefund` | 弹源重入将枪内 `int` 填到上限且拒绝退回：期望总量 2,147,483,648，实际 2,147,483,647。 |
| `reentrantFuelSourceRemovesAllCapacityDuringDebit` | 默认 FUEL 收尾的扣物品回调把容量改为 0：消耗 1 件燃料但装填 0。 |
| `reentrantFuelSourceRemovesAllCapacityDuringRespawnDebit` | 重生自动补弹的 FUEL 路径发生相同合成反例。 |
| `reentrantDirectInventoryReloadLosesPaidOverflow` | 故意绕过正常换弹入口，直接调用 INVENTORY 收尾并在扣弹时缩容：5 发剩 2。真实 `canReload` 与客户端/服务端入口拒绝 INVENTORY 的正常换弹；此测试显式设置替身的 `useInventory`，不能据此证明第三方直接调用安全。 |

上述弹源不是原子事务，测试中的退款拒绝也不意味着实现曾成功尝试回滚；栈销毁、原位变更
枪 ID、饱和、FUEL、回调重绑又恢复或第三方直接调用仍不能保证守恒。反例的实机可达性和
实际 provider 行为需要验证。旧六项已改为通过回归，不是把当前五项失败计作成功。

## NeoForge 事务来源

`vendor/neoforge` 中仅有 `Transaction`、`TransactionContext`、`TransactionManager`、
`SnapshotJournal` 四个上游源码文件及 LGPL-2.1-only 许可证。原样取自官方 NeoForge
[26.3.x commit `4dfee609`](https://github.com/neoforged/NeoForge/tree/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/transfer/transaction)，
与 2026-10-05 发布日前的官方 commit
[`6edb30da`](https://github.com/neoforged/NeoForge/tree/6edb30da05fe980f03cb205f390f3c7a719faeb6/src/main/java/net/neoforged/neoforge/transfer/transaction)
对应四个文件逐字节相同。我们**没有**拿到或检查 pin 的 `26.3.0.51-beta` 发布 jar，
因此不声称它们与该发布构件必然相同。库存 wrapper、事件、`ItemResource` 等仍是测试替身。
这些文件只在 `tests/isolated`，不在 Gradle 主源码/资源集合；隔离测试不验证发布依赖 jar。
`5717c0b` 的 CI 另检查了实际打包及 MAE 类/元数据哨兵，但不等于 ABI 或许可证审核。
上游 `TransactionContext.java` 的 Javadoc 有一处行尾空格；为保持原样，仅该 vendor 目录
通过 `.gitattributes` 排除行尾空白检查，不改变源码字节。MAE 上游 MIT 许可末行也有
尾随空格，两份原样保存的副本同样仅按文件排除该检查。

六个 JUnit 文件的 SHA-512 和大小与独立的
[`junit-bom-5.12.2.buildinfo`](https://github.com/jvm-repo-rebuild/reproducible-central/blob/3e75beb6ff1281941db691b3b7ec9f3b16204a69/content/org/junit/junit5/junit-bom-5.12.2.buildinfo)
一致；`opentest4j` 和 `apiguardian` 与独立的
[LibertyBans 校验清单](https://github.com/A248/LibertyBans/tree/master/.mvn/artifact-checksums/org)一致；
ASM 9.9.1 与 [Apache Groovy 的验证清单](https://github.com/apache/groovy/blob/1c8fa48c92e8e172a335b34b334c14a42b987146/gradle/verification-metadata.xml)一致。
GitHub 下载选项使用[第三方镜像的固定提交](https://github.com/thimiraprashan/it3030-paf-2026-smart-campus-group26/tree/5cbef1a9f91e6593c2a1d3a5ff9bfa2a871ba8e6/.m2-temp)，
镜像本身不作为可信来源，下载文件必须匹配上述独立 SHA-512。

粒子测试的 `molang-vendor` 仅含 MAE 官方源码 commit
[`c41838d4`](https://github.com/286799714/MaydayAnimationEngine/blob/c41838d4da5c1b0f74d4e8348217f92acab34a18/src/main/java/com/maydaymemory/mae/basic/IEvaluationContext.java)
的接口与 MIT 许可；测试没有使用或验证正式 `mae:1.1.4` jar，不能证明其解析、打包或 ABI。
`molang-fixtures` 是注解和游戏实体替身；YSM 集合独立使用 `ysm-fixtures`；生产 API
集合将其中五个接口/状态替身替换为当前主源码，并补充 `api-fixtures`（含 Iris 反射
替身）。它们均不进入主源码/资源集合，不能代替真实依赖或产物检查。

## 尚需的真正验收

1. [`1cdf554` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47155627278)
   已执行 `./gradlew build`，正式 JUnit 116/116，核对了 jarJar、许可文本、元数据与
   mixin 文件/类是否打包；其中枪包非法路径/ZIP 和配方代理测试 8/8。尚未独立执行
   `clean test build`、运行时 mixin 应用或发布许可审核。不把隔离测试或过去 Actions
   的结果当作其他新改动的验证。
2. 按 [`docs/DEDICATED_SERVER_TEST.md`](../../docs/DEDICATED_SERVER_TEST.md) 的当前 26.3 提示，
   先执行 L0/L1，再执行生产 jar 的 L2、枪包 L2.5 和双客户端 L3；记录 commit、NeoForge
   版本、服务端及双方日志、开关、包和结果。该文件内 26.2 示例要替换为真实 26.3 产物。
3. 用真实事件总线/Transfer、配件 slot/GUI/第三方 `IGun` 及断连重入测丢弹与重复；真实
   NBT 和旧/新 payload 双向编解码、协商与切服；JEI/REI 与专服 side loading；
   GPU 上的 scope/PIP/Iris/粒子、光照抽取与世界切换。当前粒子 submit 阶段读取可变状态
   的 extraction 契约问题仍未解决。

`.github/workflows/build.yml` 的独立隔离任务在提交 `e72b7f0` 的
[Actions 运行](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47134321342)中成功，
包含新增的 8 项配件脚本测试；同一运行的完整 Gradle build 失败。后续 `3f98706`
的隔离任务失败、原因未知，完整 Gradle `:test` 在注册表冻结后注册进度触发器时启动
失败。后续 [`ee62262` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47137460029)
的隔离任务通过；`0e199bf` 的正式 JUnit 中 15 项 ItemStack 测试因 components
尚未绑定失败，两项粒子测试因 Molang 生成构造器查找失败。[`596596b` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47140567098)
接入官方临时服务器后，15 项 ItemStack 测试与两项真实注册表测试通过；107 项中仍有
4 项 Molang 构造器失败。将动态类移到保留包后，[`6174b1f` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47142057198)
完整 Gradle build 与正式 JUnit 通过；后续 `df0f1df` CI 的正式 JUnit 为 108/108，jar
内容检查通过。枪包非法路径修正后的 `1cdf554` CI 为 116/116；其资源路径测试使用真实
Minecraft 资源管理器，但不启动世界。隔离 provider 仍只是替身；真实注册表测试不包括在
348 项隔离测试中。隔离任务成功不是正式构建或游戏集成通过。
