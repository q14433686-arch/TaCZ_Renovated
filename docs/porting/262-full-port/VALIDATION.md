# 26.2 本轮验证回执与实机矩阵

执行日期：2026-12-05。版本 `1.2.0+neoforge.26.2.R1`，MC 26.2 / NeoForge 26.2.0.64 / JDK 25。
本页只记本轮结果；[来源与范围](README.md)中的供体成绩不自动继承。

## 全量接入后的验证（不能沿用首批成绩）

- `4cb9405`：一致性检查成功；完整生产 Java 初次编译失败，真实 26.2 API 差异进入修复。
- `29f8029` / `c8913cd`：分别剩 15 / 12 个 javac 错误，均失败；没有上传通过 JAR。
- `9e2a6b8`：[compile-check 47520445099](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47520445099)
  **成功**，完整生产树编译；[build 47520445116](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47520445116)
  在 compileTestJava 的两个 26.2 测试签名处失败，没有 JUnit 执行成绩。
- `147c46f`：恢复本线 session / 独立暂停时钟后，compileJava 剩一个 dynamics reset 接口错误；已恢复完整线程安全实现继续验证。
- `f6f9d2a`：[compile-check 47521083997](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47521083997) 成功；
  [build 47521084031](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47521084031) 正式运行 **132 项，131 PASS / 1 FAIL / 0 skipped**。
  恢复的 OEM 3 项、新增材料分配 4 项、名称编码兼容 5 项、client clock 和 listener 各 1 项均通过。
  失败的动画 epoch 用例仍重置供体全局时钟，而生产实现已改用独立 ClientGunTime；下一提交改为触发真实客户端 epoch，保留原断言。
  **当前后续 SHA 构建待回执；下方首批 d3cc26d 的绿色不适用。**
- `4bdfdde`：[build 47521453319](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47521453319) 的 **build job 成功**，正式 JUnit **133/133，0 failed/errors/skipped**，JAR 审计通过。
  **整个 workflow 仍失败**：独立 isolated-contracts 在 core 131、YSM 9 和 5 个单列 XFAIL 后，因目标 Iris 门面新增的 RenderPipeline 替身缺失而中断；不能把未运行的组标 PASS。
  - 成品 `tacz-1.2.0+neoforge.26.2.R1.jar`，SHA-256 `83a219fb3f8d79a184ceb71728fdf3dbc66361e33b1a7a8a78dadc4a8522276f`。
  - artifact `TaCZ-Renovated-26.2-4bdfdde0c43424170286758e8af2800e00531d71`，ID `15933806518`（14 天）；诊断 ID `15933895720`。CDN 无法下载，没有本地二次复核。
  - 审计确认 8 个 mixin 配置 / 61 项编译 mixin、4185 个默认包文件逐字节、5 份许可文本/声明及 MAE/LuaJ/math3 三个嵌套库；不证明 mixin 启动、运行 ABI 或许可结论。
  - 后续工作树补 OEM 旧通道客户端回退及捕获掉落实体验证；以上成绩仅属于 `4bdfdde`。
- `71e1845`：compile-check `47521712927`、consistency `47521712951` 成功；build `47521713007` 的完整构建/正式 133 项/JAR 审计再次成功。
  isolated 已通过 core 131、YSM 9、生产 API 9、Molang 11（共 160 项），5 个 XFAIL 单列；最后 light 组因 26.2 `PoseStack.mulPose` fixture 签名缺失而编译失败，workflow 仍失败。下一提交修正替身并新增正式 dynamics reset/pause/finite 三项测试。
- **`a9dc5d8750d0e9a09c6bf970e5f6dac1de2ff054`：当前已取得全绿 CI 的全量源码候选。**
  [build 47521963653](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47521963653)、
  [compile-check 47521963661](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47521963661)、
  [consistency 47521963689](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47521963689) 均 success，日志首行已核对该 SHA。
  - 正式 Gradle JUnit **136/136、0 failures/errors/skipped**，包含 dynamics 新增 3 项。完整 build 与路径发现门禁通过。
  - 独立 isolated-contracts 五组 **131 + 9 + 9 + 11 + 30 = 190 PASS、零跳过/中止**；另 **5 个 XFAIL** 精确重现并单列，未修复。正式与隔离测试存在重叠，禁止相加声称 326 个独立集成测试。
  - JAR 审计通过，范围同 `4bdfdde` 的 8 configs / 61 mixins / 4185 resources / 三嵌入库。
  - `tacz-1.2.0+neoforge.26.2.R1.jar`，SHA-256 **`368b765db616cd985466a6a47cac6b0f36b8a0a45b8964bfb542187279a8e076`**。
  - artifact `TaCZ-Renovated-26.2-a9dc5d8750d0e9a09c6bf970e5f6dac1de2ff054`，ID **`15933318297`**；诊断 ID `15933752496`，14 天保留。哈希由上传前 CI 计算，本地未能下载 CDN 产物二次核验。
  - 后续仅文档记录提交不改变该源码候选；任何生产改动必须重新跑 CI。**没有专服、客户端启动、多人或 GPU 成绩，也未发布。**
- 本地再次执行三个 strict block/workbench 静态检查；logging 7、JAR auditor 11、isolated runner 12、sister wiring 15 项均通过，文档相对链接和 diff-check 通过；沙箱依然无 JDK，所有 Java 执行来自目标 CI。

## 首批历史本地执行（不是当前全量树的测试总数）


| 命令 | 结果 | 边界 |
|---|---|---|
| `bash scripts/check_release_consistency.sh` 及 `--strict` | PASS | 版本与元数据占位符，不是构建 |
| `python3 scripts/test_ci_logging.py` | 7/7 | shell 返回码、日志、workflow 策略与 XML 汇总的 Python 测试 |
| `python3 scripts/test_release_jar.py` | 9/9 | 合成 ZIP 的审计器变异测试，不是真实 mod JAR |
| `python3 scripts/test_port_inventory.py` | 5/5 | 清单输入完整性与双向差异，不是语义等价 |
| `python3 tests/test_sister_block_sync.py` | 5/5 | Python 方块生命周期模型，不是游戏 |
| `python3 tests/test_sync_guards.py` | 13/13 | 静态门禁变异测试 |
| `python3 tests/test_default_pack_refit_resources.py` | 6/6 | 资源引用检查 |
| `python3 scripts/verify_sister_recipe_sync.py` | 4/4 | 当前 26.2 配方接线静态检查 |
| `python3 scripts/verify_block_drops.py --strict` | PASS | 静态 |
| `python3 scripts/verify_block_entity_persistence.py --strict` | PASS | 静态 |
| `git diff --check`（含新增文件的暂存检查） | PASS | 不替代 Java 编译 |
| `./gradlew clean build`、10 个新路径 JUnit 场景、原有 Java 夹具 | NOT RUN（本地） | 沙箱无 Java，且目标 Maven 不可达；新增用例的源码存在不等于执行 |

Python 合计 **49 项通过**，其中审计器输入是合成 ZIP；没有在本地生成生产 JAR 或测 GPU。

## CI 参考与当前回执

参考固定供体 `b0a2e0aa15669f03c4967f659421772e317bb536` 的
[build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47501892114)、
[compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47501892125)、
[consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47501892107)
三工作流；2026-12-05 API 查询结论均 success，但只属于该 26.3 提交。
实机流程参考供体交接单 §5，并使用本线
[DEDICATED_SERVER_TEST.md](../../DEDICATED_SERVER_TEST.md) / [COMPATIBILITY.md](../../../COMPATIBILITY.md)。
没有在固定供体树里找到 `runtime-smoke.yml`，不把仓库其他分支的同名 workflow 当作本线自动实机证据。

### 首批历史目标 CI（已执行，不代表当前全量源码）

构建源码提交：`d3cc26d4ccd60696c11377c35ccde2b7f64e069a`。

- [完整 build 47518448809](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47518448809)：
  **success**。`./gradlew clean build`、原有 Java 夹具与两个正式 JUnit 类执行通过；
  JUnit **13/13**、0 失败/错误/跳过（OEM 3，新路径 10），路径零发现门禁实际执行通过。
- [consistency 47518448811](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47518448811)：success。
- [compile-check 47518448794](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47518448794)：success；
  三工作流均核到当前源码提交的完成状态，不把完整 build 的编译结果冒充独立 run 的结果。
- 成品：`tacz-1.2.0+neoforge.26.2.R1.jar`。CI 上传前 SHA-256：
  `c171422c493555a1f91c1eec55bba82bfda79eaf3038fb64c811b3f06e5fd76e`。
- 上传 artifact：`TaCZ-Renovated-26.2-d3cc26d4ccd60696c11377c35ccde2b7f64e069a`，
  ID `15932051702`；14 天保留。诊断 artifact ID `15932360992`，包含 XML 与日志。
  API 已确认上传完成，未在沙箱下载并独立复核 CDN 上的产物；artifact ZIP 摘要不是上述 JAR 摘要。
- 上传前审计：modId/版本/依赖范围、7 个 mixin 配置和 52 个编译 mixin 条目、AT、
  默认包 **4,185 文件逐字节一致**、GPL 文本、两个嵌入库的元数据/模块 manifest/指定哨兵类通过。
  这些不是运行时 ABI、游戏资源加载或许可合规证明。
- 两轮失败也保留：`b87d536` 的
  [47517962420](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47517962420)
  在报告门禁中执行期读取 `layout`，违反 Gradle 配置缓存；`4ec4509` 的
  [47518224325](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47518224325)
  因 JUnit 默认参数化名称仅为 `[1] false` / `[2] true`，未匹配方法名门禁。
  前者改为配置阶段捕获 provider；后者给五个方法显式稳定测试名，**没有放宽或跳过门禁**。
  两轮正式 JUnit 同样 13/13，但 build 均失败，均未上传 JAR。
只可使用 `arena/070c995f-tacz-renovated`，不得为运行 CI 切换/推送其他分支。
全量 CI 已改用供体正式 JUnit 与现代 strict guards，旧替身夹具不再作为等价证明；路径测试零发现门禁保留。供体 isolated suite 的 XFAIL 不算本线成绩。
`clean build`、JUnit 发现门禁或 JAR 审计任何一步失败，都不得上传为通过构件。

## 生产与实机矩阵：全部 OPEN

每项填写：**commit / JAR 文件名 / JAR SHA-256 / MC、NeoForge、JDK / 可选 Mod 版本 /
GPU 与驱动（画面项）/ 操作与预期 / 实际结果 / 日志或截图位置**。OPEN 不能改写为 PASS；
确实不适用时写 N/A 及机制原因。

| 项目 | 操作与最低验收 | 状态 |
|---|---|---|
| L0 / L1 | 无可选 Mod 的生产客户端启动、默认包、旧档退出重进；无缺类/混入/注册错误 | OPEN |
| L2 | 用同一生产 JAR 启动真正专服，不加载客户端类；不能只跑开发 `runServer` | OPEN |
| L2.5 / L3 | 两客户端、目录和 ZIP 包、服务端 `/reload`、断线重连、换服、旧/新通道及超限/损坏分片 | OPEN |
| 本批非法路径 | 目录与 ZIP 都放合法配方和带空格/大写副本；带 overlay、不同包同 namespace；合法项可用，坏项 WARN 且原文件不变 | OPEN |
| 路径优先级 | 同 ID 的 base/overlay/其他包、旧 `recipes/` 与新 `recipe/`；列举与直接查找一致，ZIP reopen/reload 不关闭别人的 mount | OPEN |
| 玩法与弹源 | 装卸、FUEL、infinite、枪膛占用、缩容、切枪/销毁、重生、第三方 provider；服务端计数与客户端动画分开记 | OPEN |
| 方块与内容 | 工作台掉落一次、Carry On、标靶/雕像持久化；展示柜/挂板/弹药库已进入源码，需逐项验收 | OPEN |
| 渲染 | GL、Iris 分别测第一/第三人称、经典瞄具/PIP、mesh、镜片遮挡、枪口光/烟、粒子、换世界；Vulkan 单独记录 | OPEN |
| 可选 Mod | 缺席能启动；JEI 和 REI 分别安装、配方晚同步及重载；SSR/PAL/Controllable/LR 等按兼容矩阵 | OPEN |
| 许可与资源 | 默认包修改、Lua 权利范围、代码及第三方声明、最终 JAR 内容与 source 对齐 | OPEN |

当前 JAR 审计已替换为完整供体版本，包含 MAE/Molang、GUI atlas、许可证和对应哨兵；按 26.2 元数据调整，不删除功能审计来取得绿色。历史两 JiJ 成绩不能套用。
本批把根 GPL 文本打进 `META-INF/licenses/TaCZ-GPL-3.0.txt`，只证明文本存在与字节匹配，不是法律合规认证。
