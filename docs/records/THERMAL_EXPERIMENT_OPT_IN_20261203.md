# 热成像光影深度补偿：默认关闭的实验选项（2026-12-03）

> **后续状态（2026-12-26 R1 重发布）**：本开关已改为**默认开启**（`RenderConfig`、Cloth、三语文案与测试同步）；本文保留 2026-12-03 初次引入时的默认关闭决策与遮挡风险记录。

## 决策与风险

在[姊妹热像复核](SISTER_263_THERMAL_AND_INVENTORY_20261203.md)明确展示合成遮挡反例后，用户选择将姊妹 `31ebae52ee49eabb89d0934503f70aa5e6caabba` 的方案作为**默认关闭、手动启用**的实验，而不是默认应用或声称安全。改动前本线基线为 `2aaa460`。

该选项可能改善光影下史莱姆/鸡等实体热像缺面，但**可能让遮挡物后的热源显示出来**；近距离薄遮挡、远距离及非地形遮挡均有合成反例。遮挡不是服务端权限或防透视保证。姊妹有 Vulkan + Complementary 玩家正面反馈，但本 NeoForge 候选尚无真实游戏、Iris、光影包、OpenGL、Vulkan 或物理 GPU 验收。史莱姆暗面**不能宣称已修复**。

## 使用

- 客户端的 `config/tacz-client.toml`，在 `[render]` 段设置：

  ```toml
  ScopeThermalExperimentalDepthCompensation = true
  ```

  默认是 `false`；设回 `false` 可回到原来的热捕获材质路径。也可在安装 Cloth Config 后，从 TACZ 配置的「渲染」页启用「热成像光影深度补偿（实验性）」；界面和 TOML 都有遮挡警告。游戏内界面及配置热重载尚未实测。
- 仍需镜具本身配置热成像，`EnableExperimentalScopeLens` 和 `EnableScopeThermal` 不能关闭。经典镜与符合条件的 PIP 镜共用捕获材质；PIP 的光影放行和其他配置是独立条件，不会由本开关自动打开。
- 以已有 `IrisCompat.isUsingRenderPack()` 为门禁：Iris 可查询且报告使用光影包时生效；如果没有 Iris、存在 Sulkan，则该门面按「Sulkan 存在」保守视作有光影，**不证明真的开启了某个包**。查询失败会按该门面原有逻辑视作未启用。该实验不检查 Complementary 或其具体选项。
- 成功使用实验材质时记录一次遮挡风险警告。配置值在每次热实体模型提交时读取；源码未要求重启，但是否实时读取用户编辑的配置文件仍取决于加载器与实际客户端行为。切换只影响新提交，不能声称已提交帧立即改变。

**默认关闭不等于完全没有深度偏移**：关闭时保留旧 `scope_body.vsh`、旧默认管线，以及本来就有的 `IrisThermalDepthBias` GL 路径；后者是否实际施加取决于 GL 上下文和 mixin 等条件，Vulkan 不从它获得等价补偿。该旧 GL 偏移也不是已验证的遮挡安全方案。

## 具体路径

`ScopeThermalCapture.recordSolid` 仍调用共同的 `ScopeThermalMaterial.coverage`；未取得 `Sampler0` 的非标准模型仍保留其原始 submit。对有纹理的模型：

| 开关 / 环境 | 选择 |
|---|---|
| 关闭，或门面未检测到光影 | 原 `scope_body` coverage；不构造实验管线 |
| 开启且检测到光影，普通模型 | 实验 shader 的 `THERMAL_DEPTH_NUDGE`，以及 `DepthStencilState` 坡度/常量 bias 均为 `2f` |
| 同上，`EntityRenderState.entityType` 为原版史莱姆或鸡 | 上述补偿再加 `THERMAL_FACE_SHIFT`，依据设备的 `isZZeroToOne()` 选择不同裁剪约定 |
| 无法读取史莱姆/鸡的设备裁剪约定 | 对该 submit 回退原材质并记录一次警告，下一次提交重试，不猜测设备范围；普通模型仍可选通用实验管线 |

生产 shader 的可执行行与固定姊妹 shader 相同：通用 `clip.z += 1e-6 * clip.w`，两种 face shift 为 `0.5 * 0.0003` 或 `0.0003`。仅去除了姊妹原注释中「远小于一格墙」等不适用于所有距离/遮挡场景的安全推断，并添加风险提示。与姊妹不同，本线不以异常时假定零到一裁剪范围；为避免同纹理在实体类型、开关或设备范围切换后复用错误材质，缓存键包含纹理与变体。

实验三管线未作为 NeoForge 启动必需管线登记：避免默认关闭时就编译实验 shader 或因其失败阻止启动；它们在选中后构造定义，依赖固定 MC `PipelineCache#get` 未命中时即时编译。旧 native 管线沿用原有未登记路径。即时编译可能发生在首次使用，真实 Iris/GPU 时序和失败恢复仍需验证；此选择不能根据源码自动判为运行成功。

## 检查与边界

- `ScopeThermalMaterialContractTest`：13 项编译完整生产材质与三个生产 accessor，使用假设备、config、Iris、渲染管线和模型检查关闭/无包、普通和两种 face 变体、缓存切换、缺纹理、未知设备重试和警告。**没有真实 GPU、Mixin、Minecraft 或 NeoForge 配置**。隔离套件本地和 CI 均成功；本地通过项共 361，另有 5 个原有弹源重入 XFAIL。
- 本地对生产材质构造 8 个临时变异：忽略开关、忽略光影门禁、移除 bias、交换 clip 范围、漏选史莱姆、错误缓存键、缺纹理丢弃 submit、移除 nudge；8/8 均成功编译且被新增 JUnit 断言检出。不是对任意缺陷或 GPU 集成的证明。
- `ScopeThermalConfigTest` 使用实际 NeoForge 配置定义检查键路径、默认 `false`、无需重启声明和警告；`ScopeThermalPipelineTest` 检查实际 Minecraft 管线定义、shader 标识、bias 和宏。新代码对应的正式 build 成功，但这些测试不等于真实客户端读写配置、shader 编译或 GPU draw。
- `scripts/test_thermal_compensation_ui.py` 的 4 项静态检查覆盖三种语言、GUI 保存接线、经典/PIP 共用捕获和生产 shader 与固定 fixture 的可执行行一致。`scripts/test_release_jar.py` 用合成 jar 检查缺失或篡改热像 shader / 材质类会被 jar 审计器拒绝；实际 jar 以 CI 审计结果为准。
- `scripts/test_sister_thermal_depth.py --production` 在 SwiftShader 软件 Vulkan 的 64×64 合成场景中运行**本线生产 shader**（为了 Vulkan 测试改写 include、版本、绑定及模拟的另一种 clip 范围），深度比较/写入和 bias 由测试管线模拟，不是运行 Java 渲染链。两种范围均观察到正控可见区由 0 提升为 1,024 像素、墙与 alpha 孔保持 0；另各有 5 个已知遮挡反例（10 个 XFAIL）。默认返回 0 表示反例按预期重现，`--fail-on-known-issues` 返回 2。固定姊妹 fixture 独立运行观察相同；这不量化真实游戏的透出频率。
- 代码提交 [`aae7f87fe670fc4d579acd23366593154d9dc720`](https://github.com/q14433686-arch/TaCZ_Renovated/commit/aae7f87fe670fc4d579acd23366593154d9dc720) 的 [完整 build 和隔离任务](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48930800393)、[compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48930800359)、[consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48930800338) 成功；build 的正式 JUnit 汇总、实际 jar 内容审计和上传步骤均成功。产物 `TaCZ-Renovated-26.3-aae7f87fe670fc4d579acd23366593154d9dc720`（artifact `16597298702`）未在本地下载复核。该提交用 `[no-ci-log]` 防止 CI 回写，沙箱读取远端详细日志遇 CDN EOF，因此不在此推测本次正式测试具体数量或 jar hash。
- 包括 OpenGL 旧偏移与实验管线的状态交互、所有 pack/实体变体、GPU shader 编译、资源重载、经典/PIP 实际帧、远距离与近墙均未获实机验证。多模组兼容、专服和多人也未由本次图形测试证明。PIP 整屏放大根因仍未知。

## 固定 API 来源

- Minecraft 26.3 [`DepthStencilState`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/api/pipeline/DepthStencilState.java)：四参数构造 `(CompareOp, boolean, float, float)`；默认 `GREATER_THAN_OR_EQUAL`、写深度。 [`RenderPipeline.Builder#withDepthStencilState(DepthStencilState)` / `withShaderDefine(String)` / `build()`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/api/pipeline/RenderPipeline.java) 构造管线定义，不证明运行时或实际 GPU 成功。
- [`PipelineCache#get(RenderPipeline):CompiledRenderPipeline`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/blaze3d/pipeline/PipelineCache.java) 未命中时调用 `GpuDevice.compilePipeline`；[`ShaderManager#reload`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/ShaderManager.java) 收集 shader 源并预编译已登记管线。NeoForge [`RegisterRenderPipelinesEvent#registerPipeline/registerOptionalPipeline`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/client/java/net/neoforged/neoforge/client/event/RegisterRenderPipelinesEvent.java) 区分必需和可选注册；上述判断只依据固定源码。
- [`DeviceInfo#isZZeroToOne():boolean`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/api/device/DeviceInfo.java) 提供裁剪约定；[`GlRenderPipeline#bind():void`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/backend/opengl/GlRenderPipeline.java) 读取管线 bias 并设置 GL polygon offset。实验管线不额外发布裸 GL 调用；既有 GL 守卫仍存在，真实状态恢复未验。
- [`EntityRenderer#extractRenderState(Entity, EntityRenderState, float):void`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/entity/EntityRenderer.java) 将实体类型写入 state；[`LivingEntityRenderer#submit`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/entity/LivingEntityRenderer.java) 把 state 提交给模型。非标准第三方节点仍不能保证携带这一 state 或 `Sampler0`。
- 固定 NeoForge [`ModConfigSpec.ConfigValue#getDefault/getPath/getSpec/set`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/common/ModConfigSpec.java) 公开默认值、路径、重启类别及内存设置；该源码快照不等同已核验目标发行 jar 的每个版本。
