# 26.3 隔离契约测试（不是完整构建）

这是一条在 Gradle / Maven / 游戏依赖暂时不可达时可复现的**补充验证路径**。它运行
真实 JUnit Jupiter 5.12.2、仓库中的 LuaJ，以及明确列出的当前生产源码或方法；其余
Minecraft、NeoForge 容器、事件总线和模组注册由 `fixtures/` 替身提供。它不能证明完整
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

# 将已知问题也作为失败门禁：当前会以退出码 2 结束。
python3 scripts/run_isolated_tests.py --junit-dir /path/to/junit-jars --fail-on-known-issues
```

两种下载选项都可配合 `--junit-dir DIR` 缓存依赖。默认不下载；明确选择后，只访问固定的
Maven Central 路径或固定提交的第三方 GitHub 镜像。所有 9 个 jar **运行前**按独立核对的
SHA-512 验证，已存在但不匹配的文件不会被执行或覆盖。本环境从 GitHub 镜像下载并核验了
全部依赖（ASM 另由 Apache Groovy 清单交叉核验）。脚本的 `--javac-classpath` 是给仅有
Java 运行时、另有 compiler 类的特殊环境使用；通常不需要。实际测试采用 Java runtime
25.0.2 / javac 25.0.5，后者从公开 npm 包中的编译器类临时提取，非完整 JDK 发行包。

默认退出码 0 表示“通过项成功、且下列预期失败均被准确重现”，**不表示这些问题已修复**。
四个互相隔离的通过集合分别要求发现 `SuiteLauncher` 中登记的 102、9、9、11 项（共 131 项），
且不能跳过或中止；有意改变数量时须审查并更新清单计数。已知问题与通过项分开执行：每项
必须因带 `XFAIL:` 的预期断言失败；跳过、其他异常或意外通过都返回 1，要求重新审查并将
修复后的测试移入通过集合。`--fail-on-known-issues` 适合严格门禁：只要预期失败还存在就
返回 2。`--with-static` 额外执行三个严格 block/recipe 检查、20 个变异/基线测试、15 个
同步接线检查和严格版本一致性检查；12 个测试运行器自检每次执行。

## 本次执行结果（2026-12-03，源码候选）

| 检查 | 结果和边界 |
|---|---|
| 通过集合 | **131 个真实 JUnit 测试通过，0 跳过**：主集合 102（含 42 个 `src/test` 方法）、YSM 替身集合 9、生产 API/光影替身集合 9、粒子 Molang 替身集合 11。每个集合独立编译与运行。 |
| 物理弹药 / 事务 | 21 个新方法，包括嵌套事务、箱子回写失败、非玩家 capability、部分弹源、掉落拒绝、弹匣 129 发、燃料/创造/虚拟弹及 250 组固定种子的卸弹守恒场景。背包/物品/世界均是替身；新增的 ephemeral server provider 在隔离集里也是占位实现，并未启动服务器。 |
| 配件 | 现有 8 个方法加 7 个新方法；包括 staging、副手与盔甲槽、toss 取消/实体拒绝、插入异常回滚及事务提交回调抛异常。事件和物品仍是替身，回调异常测试只是记录“提交后可能抛错”，不是重试安全保证。 |
| 配件内联脚本 | 8 项直接编译生产 `AttachmentScriptManager`，使用仓库 LuaJ 3.0.1 和 logger 替身，覆盖标准库初始化、受限全局、错误回退及独立 globals；LuaJ 的字符串元表仍是 VM 级共享，不能视为完全安全沙箱。 |
| 换弹与 Lua | 9 个 Java 换弹/重生方法和 11 个 Lua 契约通过；使用当前源码提取的 17 个 script API 方法、`defaultReloadFinishing`、Lua 全局环境初始化，完整的 `PlayerRespawnEvent` 和默认包原 Lua。其中 3 个正常路径使用当前 M870、Taurus 和 M4A1 默认 JSON 中的脚本名、容量、枪机与参数；玩家/弹源/组件仍是替身，时钟不是游戏 tick。 |
| 同步 / CPU 渲染算式 / 其他 | 5 个 gzip 分块/乱序/尺寸检查；已有时间、调度、版本谓词、准镜 hull、距离作用域、光晕与第一人称投影算式测试；`DisplayBake` 原类的现有 2 项及 1 项新增并发测试。向量是替身，没有真实 `FriendlyByteBuf`、协议协商、GPU 或 mixin。 |
| YSM / 生产 API | 实际 `YsmCompat` 对独立 MC/NeoForge 替身测 9 项；再将该门面与真正的 `IGun`、`IGunOperator`、`IClientPlayerGunOperator`、`ReloadState`、`FireMode` 一起编译并测 5 项（下层游戏/索引类型仍为替身），包括 `NoOp.unloadAmmo()` 和真实方法描述符。未加载 YSM 发布 jar，不能证明跨模组 ABI 或运行效果。 |
| 光影阶段 | 实际 `ShaderCompat` / `IrisCompat` 对反射 Iris 替身测 4 项，包括实心/半透明真值表及回退；静态检查配置默认接入原有阶段过滤。未加载 Iris 发布 jar，不验证 mixin、PIP 或 GPU。 |
| 粒子 Molang | 67 个实际 Molang 源文件、粒子上下文和环境以真实 ASM、上游 MAE 接口源码及实体替身测 11 项。未加载 MAE 发布 jar，也未测试粒子渲染。 |
| 准镜策略 | 4 项 CPU 真值表覆盖不可用、shader 不安全、低倍准星开关和高倍路径；不证明 GPU mask 时序或图像。 |
| 已知问题 | **6 个预期断言失败被复现**，单独输出，见下表；不计入 131 个通过项。 |
| 静态检查 | 12 个运行器自检、20 个 block/recipe 变异/基线及 15 个同步接线检查通过；三个严格源码门禁和严格版本一致性通过。静态扫描不是运行时检查。 |

编译器只接收 [`scripts/run_isolated_tests.py`](../../scripts/run_isolated_tests.py) 明列的
生产/现有测试源码及隔离测试源码，并使用空 sourcepath；不是全工程类型检查。
`ModernKineticGunScriptAPI` 和 `ModernKineticGunItem` **不是整类编译**：每次从工作树
提取指定方法体并放进临时 fixture 类，fixture 自己提供字段、绑定、时钟和缓存。
提取器遇到签名变化、重复、未闭合或 text block 会失败，避免悄悄测试旧副本。
LuaJ 使用从 `ScriptManager.secureStandardGlobals` 提取的当前方法及真实
`ReloadState` 的 ordinal，但没有运行完整的资源管理器或游戏脚本生命周期。默认 JSON
正常路径由测试运行器的独立 JSON-with-comments 解析器读取基本字段并生成 fixture；
这不是生产的 Gson 资源加载流程，不证明加载/继承/配件绑定正确。六个已知失败以这些
参数为基础，另人为改变容量、状态、弹源或配置（并显式选用一次旧脚本），不是实机重现。
另在临时稀疏副本上做了四项门禁变异：将 `MagazineCapacity.accepted` 强制返回 0，
以及把默认 M870 的脚本引用改为旧脚本，均由真实 JUnit 使运行器退出 1；将一个已知
失败的断言人为改为通过、或去掉一个 `@Test` 而保留同类其他测试时，运行器也退出 1
要求审查。四项变异均未写入工作树。

### 已知失败：真实 Lua + 合成状态，不是实机重现

| 断言 | 本次观察 / 适用范围 |
|---|---|
| 当前 M870 的弹匣容量从 8 缩到 5，而旧 reload cache 仍按 8 装填时应守恒 | 合成 10 发场景结束剩 7；`m870_unload_gun_logic.lua` 不检查 `putAmmoInMagazine` 的剩余量。实际配件/换弹交错能否触发仍需联机测。 |
| Taurus 在相同合成容量变更时应守恒 | 10 发剩 7；脚本也忽略装填剩余量。默认 Taurus 各扩容容量均为 8，测试中人为改变容量，不能声称默认枪必然出现该状态。 |
| xmag 空仓流程遇到已满枪膛时不应再次送料 | 合成状态中 2 发剩 1；空仓收尾无已满枪膛检查，状态可达性待实机验证。 |
| 旧 `m870_gun_logic.lua` 遇到声称有弹但实际返回 0 的自定义弹源时不应凭空上膛 | 0 发变 1；默认 `m870_data.json` 当前使用 **`m870_unload_gun_logic.lua`**，不是此旧脚本。当前脚本对该零返回场景的隔离测试通过；旧脚本仍可被其他配置引用。 |
| 当前 M870 缺少时间参数时应安全结束 | 直接调用 Lua 抛 `LuaError`（先乘 nil 后检查）；默认参数齐全。此测试绕过真实 `GunScriptGuard`，不推断实际客户端/服务器是否崩溃。 |
| Taurus 的 `reload.infinite=true`、无备弹时应装填 | 合成配置中 0/8 未填充；默认 Taurus 不启用 infinite。 |

这些问题尚未通过改写默认包解决；默认包保持与姊妹快照逐字节一致。当前任务不把
预期失败改写为通过测试，也不把固定种子或替身测试当作安全证明。

## NeoForge 事务来源

`vendor/neoforge` 中仅有 `Transaction`、`TransactionContext`、`TransactionManager`、
`SnapshotJournal` 四个上游源码文件及 LGPL-2.1-only 许可证。原样取自官方 NeoForge
[26.3.x commit `4dfee609`](https://github.com/neoforged/NeoForge/tree/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/transfer/transaction)，
与 2026-10-05 发布日前的官方 commit
[`6edb30da`](https://github.com/neoforged/NeoForge/tree/6edb30da05fe980f03cb205f390f3c7a719faeb6/src/main/java/net/neoforged/neoforge/transfer/transaction)
对应四个文件逐字节相同。我们**没有**拿到或检查 pin 的 `26.3.0.51-beta` 发布 jar，
因此不声称它们与该发布构件必然相同。库存 wrapper、事件、`ItemResource` 等仍是测试替身。
这些文件只在 `tests/isolated`，不在 Gradle 主源码/资源集合；实际 jar 打包仍未验证。
上游 `TransactionContext.java` 的 Javadoc 有一处行尾空格；为保持原样，仅该 vendor 目录
通过 `.gitattributes` 排除行尾空白检查，不改变源码字节。MAE 上游 MIT 许可末行也有
尾随空格，两份原样保存的副本同样仅按文件排除该检查。

六个 JUnit 文件的 SHA-512 和大小与独立的
[`junit-bom-5.12.2.buildinfo`](https://github.com/jvm-repo-rebuild/reproducible-central/blob/3e75beb6ff1281941db691b3b7ec9f3b16204a69/content/org/junit/junit5/junit-bom-5.12.2.buildinfo)
一致；`opentest4j` 和 `apiguardian` 与独立的
[LibertyBans 校验清单](https://github.com/A248/LibertyBans/tree/master/.mvn/artifact-checksums/org)一致；
ASM 9.7.1 与 [Apache Groovy 的验证清单](https://github.com/apache/groovy/blob/1c8fa48c92e8e172a335b34b334c14a42b987146/gradle/verification-metadata.xml)一致。
GitHub 下载选项使用[第三方镜像的固定提交](https://github.com/thimiraprashan/it3030-paf-2026-smart-campus-group26/tree/5cbef1a9f91e6593c2a1d3a5ff9bfa2a871ba8e6/.m2-temp)，
镜像本身不作为可信来源，下载文件必须匹配上述独立 SHA-512。

粒子测试的 `molang-vendor` 仅含 MAE 官方源码 commit
[`c41838d4`](https://github.com/286799714/MaydayAnimationEngine/blob/c41838d4da5c1b0f74d4e8347217f92acab34a18/src/main/java/com/maydaymemory/mae/basic/IEvaluationContext.java)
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
131 项隔离测试中。隔离任务成功不是正式构建或游戏集成通过。
