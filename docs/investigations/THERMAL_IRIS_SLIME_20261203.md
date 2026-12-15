# 26.3 热成像与 Reimagined 史莱姆：未修复

**状态：未修复。** 用户同意撤回未验证的热成像实验，保留原实现；经典和 PIP 下的史莱姆暗面仍是已知问题。没有经游戏验证的修复或本轮可交付 jar。以下实验及测试均为调查记录，不是兼容性 PASS。

本轮恢复的是实验前的 `8fd4f7455113` 文件内容，不回退既有枪包修正或用户提供的 jar；不会向 Iris 实体程序注入本轮深度守卫。仅保留独立合成探针及其测试专用 shader 样本，二者不进入 mod 运行路径。原实现及其遮挡安全也未经本轮游戏内验证。

## 现象与证据边界

用户反馈启用 Complementary Reimagined r5.9.3 时，热成像内史莱姆正面发暗；经典和 PIP 模式均受影响。截图和日志都不能单独证明根因。

用户随后提供了 Iris、Euphoria jar 和进入世界后的日志。日志显示 Minecraft 26.3、TaCZ `1.2.0+neoforge.26.3.R1`、Iris `1.11.7+mc26.3`、Sodium `0.9.3-beta.1`、Euphoria `1.10.5-r5.9.3-neoforge`，选择 `ComplementaryReimagined_r5.9.3.zip` 的 HIGH profile，用户修改的光影选项为 0。机器为 Windows 11、AMD RX 7800 XT，报告的 OpenGL 驱动版本为 `26.11.2.261114`。日志中进入世界后出现光影下 6.5x PIP 第二次世界渲染，以及 1.75x/1.5x 的经典全屏回退；没有 thermal、heat 或 slime 的故障帧标记，**不能证明记录了该现象**。末尾三条 OpenGL HIGH 错误没有驱动细节；与本现象是否有关未知。原日志含用户路径，不放入仓库。

两个用户 jar 位于[上传提交](https://github.com/q14433686-arch/TaCZ_Renovated/commit/7c763923e10a3df1392a25871c042634fe7d9b5a)：Iris SHA-256 `2260506334a17ac566ea30169ab491201208f55c1c7212bb987bc0c7c59a8d93`，Euphoria SHA-256 `fe64a1fad6b6f39a95f22ea6ba9506b712e36b96c46b80f1cf38fe144900a4b2`。ZIP 完整性和版本元数据已核对。日志称 Euphoria 已安装并向 Iris 添加 defines，但选中的文件仍以原 Reimagined ZIP 名称显示，不能据此认定该 ZIP 已被补丁或得知其字节。Euphoria jar 的 BSDIFF 不是完整 shader；没有取得与补丁元数据匹配的基础 TAR，不得将不同基底套用结果当作用户实际 shader。用户不能提供光影包，不再要求该文件。

下文链接的固定 Iris 源码为 **1.11.6，不是用户的 1.11.7**；[1.12.1 快照](https://github.com/IrisShaders/Iris/tree/f614a94bc4207d7bed401ad6deb69e60a0f4f1cb) 的 shader 创建路径又有重大变化。已对用户 1.11.7 jar 的部分 class 做字节码/反编译对照，范围见下节；这不证明 mixin 运行时命中、顺序或最终 GPU 行为。

## 可复现的假说，不是根因结论

1. TaCZ 复制场景深度，再重放实体模型到私有热覆盖目标，fragment 以贴图 alpha 判定覆盖。模型重放与场景写入的深度不一致时，可能出现自遮挡。
2. 固定的 [Reimagined r5.9.3 `entity.properties`](https://github.com/ComplementaryDevelopment/ComplementaryReimagined/blob/54ae23a44dd21dcf1c8fe70b4f0683d973b34cd0/shaders/entity.properties) 将 slime/chicken 映射到 ID 50084；[实体顶点程序](https://github.com/ComplementaryDevelopment/ComplementaryReimagined/blob/54ae23a44dd21dcf1c8fe70b4f0683d973b34cd0/shaders/program/gbuffers_entities.glsl) 的 `FLICKERING_FIX` 对该 ID 执行 `gl_Position.z -= 0.00015`，`SHADOW_QUALITY == -1` 时还可能按 alpha 执行另一深度操作。固定版 [Iris `DepthTransformer#transformPosition`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/pipeline/transform/transformer/DepthTransformer.java) 随 clip convention 转换深度。zero-to-one 情况下，前者会使该实体场景 reverse-Z 深度相对未修正重放增加约 `0.000075 / w`。
3. 原版固定源码的普通/半透明程序、默认/POTATO 四组，经过自行展开 include 和 Jcpp 1.4.14 **近似**预处理后匹配候选签名；注入前端源码与对应 fragment 在独立 glslang 的 **Iris AST 变换之前**链接通过。Euphoria 的实际改动、Iris 真正生成的源码、驱动和用户环境均不在此验证范围。
4. 直接把光影的 clip-Z 偏移加到重放会在远距离穿过近墙；只移除场景偏移又可能受到投影往返浮点舍入影响。不能仅凭把某个现象变白就认定修复。

## 已撤回的实验候选与原因

曾尝试仅对识别出的源码和独占 ID 添加默认关闭的场景顶点 uniform，逐观察到的 draw 写入/回读并恢复；收到确认后以匹配投影重放。匹配重放限制为普通 vanilla `RenderType` 的缓存实例。以下问题未解决，因此候选已撤回，**不是修复**：

- `require=0` 的源码、链接和 draw hook 可能未命中；一条 pipeline 的一次成功握手不能证明后续每次目标 draw 都被观察到。必须在实际版本验证 mixin、GL program、对应 pass 和逐 draw 覆盖。
- Iris 将实体 ID 放在逐顶点数据中，同一 pipeline 可合批；uniform 按批作用。与已捕获目标同 ID 的黑名单、未捕获或不同材质实体可能同时改变场景深度。独占 ID 只排除了其他实体类型，**不排除这些实例**。
- reset 失败会重试，但持续失败可能泄漏 uniform 状态。shader reload、异常路径、阴影、PIP 窄/宽两遍、世界切换及手部合成均需实际验证。
- 用户 Iris 1.11.7 的 submit 在创建时保存实体、方块实体及物品 ID，prepare 时恢复，之后清零；当时新建的重放 submit 没有复制该 metadata。bypass、GL 状态及其运行后果未验证。固定版普通实体的默认变换及 Sampler0 静态形状不能证明所有实体、材质相同。
- 合成测试中普通重放 `slope=2` 在斜面近墙时泄漏，`slope=0` 又能导致普通斜面自遮挡。即使取消 slope、常数 bias 和光影偏移，zero-to-one 的**场景投影往返**在一个小间隙反例中仍可先于更近的遮挡物写入深度，roundtrip 重放随后也透出；详见下节。不能把 Vulkan bias 等同 OpenGL `glPolygonOffset`，也不能把合成阈值外推到用户显卡。
- 撤回前，候选没有完成正式 Gradle 编译、jar 审计或 GPU/游戏内验收；旧提交的 CI 和 jar 不属于本轮候选。

## 用户 jar 对照（静态，不是游戏验收）

- 1.11.7 的 `ShaderCreator#create` 调用候选针对的 `TransformPatcher.patchVanilla`，并调用 `link(String, String, String, String, String, String, VertexFormat, boolean): PartialShader`；`PartialShader#program(): int` 是 public。返回 program ID 不等于链接和后续 draw 已成功，`require=0` 也可能静默漏注入。
- 1.11.7 的 `IdMap#getEntityIdMap()` 返回 `Object2IntFunction<NamespacedId>`，已解析的 ID map 实际实现为不可修改的 map；`NamespacedId#toString()` 为 `namespace:name`。`ShaderPack#getProgramSet(NamespacedId)`、`getIdMap()`、`Iris#getCurrentDimension()` 和递归 `ProgramFallbackResolver#resolve(ProgramId)` 与候选的读取形状相符。各实体 pipeline 的实际 shader key 仍会随手部或方块实体阶段变化。
- 1.11.7 的 `IrisVertexFormats` 将实体 `iris_Entity` 定义为 `RGBA16_UINT`；`MixinBufferBuilder` 在普通 `addVertex` 返回时将当前实体、方块实体、物品 ID 写为 16 位，并将第四个分量写零。`EntityPatcher` 在 shader 中声明的却是 `ivec3 iris_Entity`，将前三个分量传递为 `iris_entityInfo`。因此 50084 不能按有符号 short 推断为负值，第四分量也不能在现有 shader 声明中直接读取。
- 用户 jar 的 `ModelToEntityVertexSerializer#serialize(long, long, int): void` 字节码在每个目标顶点先复制 36 字节，再仅向偏移 36、38、40 写入三个 ID；没有在此方法写偏移 42（第四分量）。[Iris 1.11.6 同名源码](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/vertices/sodium/ModelToEntityVertexSerializer.java) 同样如此。它**可能**由其他代码初始化，但不能假定总为零、直接作为安全标记使用；是否实际走该 serializer、各路径缓冲区初始内容及其他写入路径尚未运行验证。
- `MixinModelStorageTrigger` 对普通 model submit 调用上下文捕获，`MixinModelFeatureRenderer#prepareModel` 周围恢复该上下文。只凭 pipeline 名无法识别同批的具体实体实例，也不能据此证明目标 submit 被 guard 覆盖。
- 用户 jar 的 `MixinGlCommandEncoder` 在 `setupDraw` 中可为 custom pass 取消原流程并改写 GL 状态；其实现清空 `lastProgram`，而查阅的 1.11.6 源码清空 `lastPipeline`。不能仅按 descriptor 推断它与 TaCZ 注入的执行顺序或覆盖范围。
- 1.11.7 的 `MixinLevelRenderer` 在透明绘制前关闭旧 pass，依次调用 `beginHand`、绘制 solid hand、调用 `beginTranslucents` 并重开 pass；`RenderTargets#copyPreHandDepth()` / `#copyPreTranslucentDepth()` 均从当前深度源复制。这些快照不是地形专用，不能直接用作地形遮挡证据。reload 会先置空当前 pack 并销毁 pipeline，不能把旧 program ID 当作有效。
- CFR 进程在输出目标类后被系统终止；部分方法（包括 `DepthTransformer` 的 geometry 分支）反编译不完整。以上只引用已核查的局部方法/描述符，不代表完整反编译或运行时复现。Euphoria [补丁实现](https://github.com/EuphoriaPatches/EuphoriaPatcher/blob/4bdb0ad288f562b3505b7e32f57c742d4b71e87b/common/src/main/java/com/euphoriapatches/euphoria_patcher/services/ShaderPatchingService.java) 先规范化并校验基础 TAR 后应用差分；独立 patch 不能推知用户选中 ZIP 的内容。

## API 与调用链证据（均固定版本）

- [MC 26.3 `LevelRenderer#render(GraphicsResourceAllocator, boolean, CameraRenderState, GpuBufferSlice, Vector4f, boolean, boolean)`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/LevelRenderer.java)：在世界渲染内先 submit/prepare features，再执行帧图。`executeSolid(ChunkSectionsToRender, PreparedFrame, RenderPass)` 在调用方打开的 pass 内画不透明地形和 features。NeoForge `AfterOpaqueBlocks` 处 pass 仍打开；[前端 encoder `copyTextureToTexture(...)`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/frontend/FrontendCommandEncoder.java) 在 pass 内拒绝复制，因此不能在该事件里直接另开 pass 或走前端复制。
- [MC 26.3 `RenderTypes`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/rendertype/RenderTypes.java)：`entitySolid(Identifier)`、`entityCutoutCull(Identifier)`、`entityCutout(Identifier, boolean)`、`entityTranslucentCull(Identifier)`、`entityTranslucent(Identifier, boolean)` 返回缓存的普通材质；相应默认 setup 没有额外 layering/texture transform。[`SlimeOuterLayer#submit`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/entity/layers/SlimeOuterLayer.java) 使用 `entityTranslucent`。特殊 Z-offset、包装类型及其他材质不包含在此结论中。
- [Iris 1.11.6 `ShaderCreator#create` 与 `#link`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/pipeline/programs/ShaderCreator.java)：前者调用 `TransformPatcher.patchVanilla(String, String, String, String, String, String, AlphaTest, boolean, boolean, boolean, ShaderAttributeInputs, Object2ObjectMap, Set)`；后者为 `link(String, String, String, String, String, String, VertexFormat, boolean): PartialShader`。[`PartialShader#program(): int`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/pipeline/programs/PartialShader.java) 返回 GL program ID。这不是用户 1.11.7 的 API 保证。
- [Iris 1.11.6 `EntityPatcher`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/pipeline/transform/transformer/EntityPatcher.java) 将 ID 从 `iris_Entity` 顶点属性取得；[`MixinModelSubmit`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/mixin/entity_render_context/MixinModelSubmit.java) 与 [`MixinModelFeatureRenderer`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/mixin/entity_render_context/MixinModelFeatureRenderer.java) 保存和恢复 submit 的上下文。
- [MC 26.3 `GlCommandEncoder#setupDraw(GlRenderPass): void`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/backend/opengl/GlCommandEncoder.java) 在直接、多 draw 和间接 draw 前调用；[`GlProgram#getProgramId(): int` / `#getDebugLabel(): String`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/backend/opengl/GlProgram.java) 为 public。固定 [Iris override](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/mixin/MixinShaderManager_Overrides.java) 复用原前端 pipeline 名字。
- [Iris 1.11.6 `Iris#getCurrentPack()` / `#getCurrentDimension()`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/Iris.java)、[`ShaderPack#getProgramSet(NamespacedId)` / `#getIdMap()`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/shaderpack/ShaderPack.java)、[`IdMap#getEntityIdMap()`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/shaderpack/IdMap.java)、[`ProgramFallbackResolver#resolve(ProgramId)`](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/shaderpack/programs/ProgramFallbackResolver.java) 是候选反射读取路径；自定义维度可能按 skybox 回退。

## 合成遮挡反例（调查记录）

`scripts/test_thermal_depth_render.py` 在 64×64、D32 float、SwiftShader Vulkan 上模拟直接投影的墙/遮挡物与光影式场景；它并不加载 Minecraft 或真实光影包。被撤回的投影代码仅作为 [`tests/thermal/fixtures/roundtrip_candidate.vsh`](../../tests/thermal/fixtures/roundtrip_candidate.vsh) 测试样本保留，不是生产 shader。这里的“距离”和“间隙”都是合成探针的参数，不是用户世界测量值：

1. 把场景和重放都按光影偏移，并额外用片段着色器检查**人造的解析地形深度**：90 个平面地形/实体斜面组合没有漏墙，但距离 160、与非地形遮挡物间隔 0.1 时，zero-to-one 与 minus-one-to-one 两种裁剪模式各漏出 1024/1024 像素。光影偏移后的目标可以先覆盖该遮挡物；仅有地形深度无法识别它。这里没有复制、采样真实地形深度纹理，也没有真的画 Minecraft 实体。
2. 抑制光影偏移、完全关闭 depth bias，但保留候选的 forward/reverse 投影往返：zero-to-one、距离 160、与遮挡物间隔 0.005 时，合成场景 draw 已覆盖较近的遮挡物；随后候选重放在该区域也产生 1024/1024 个热像素。探针以白色场景 draw 和直接投影的黑色控制 draw 观察场景先获胜，不只是凭热图猜测。该反例与精度/运算路径有关；它不证明用户的 OpenGL 驱动、深度格式或某个间距会产生同样结果。
3. 两个同 ID 模拟实体被放入**同一个 draw**：一者假定被捕获，一者未捕获。开启已撤回候选式逐 draw uniform 后，两个实体的场景深度都变化；分别以两种裁剪模式观察，未捕获一侧各改变 2048/2048 像素的遮挡判定。另用测试专用、虚构的逐顶点标记对照可只改变一侧，但这不证明可安全使用 Iris 实际属性或写入路径。
4. 作为纯研究对照，将目标场景 draw 改成**直接反向投影**，重放普通项目顶点着色器，完全关闭 bias：150 个理想化平面、斜面和额外遮挡物用例通过。场景是测试专用 shader，model-view 为单位矩阵，遮挡物也使用同样的直接公式；未实现 Iris shader 替换、真实地形、批次隔离或跨程序位置不变性。这只是进一步研究方向，**不是修复或安全保证**。

三条遮挡和两条同 ID 合批反例在探针中明确打印为 XFAIL；默认退出 0 仅表示预期反例被复现，不表示候选可用。加 `--fail-on-known-issues` 会在反例复现时返回 2；若反例发生改变，探针返回 1 并要求重新审查。运行需要 Python `vulkan==1.3.275.1`、Vulkan loader/device 和 `glslangValidator`，例如：

```bash
python3 scripts/test_thermal_depth_render.py --validator /path/to/glslangValidator
python3 scripts/test_thermal_depth_render.py --validator /path/to/glslangValidator --fail-on-known-issues
```

隔离同 ID 实例的一种尚未实现的设想是为**仅已捕获的 model submit**提供独立材质/管线，使其不与未捕获的实例合批，再验证 Iris 能对每个真实 draw 正确选择和复位。静态参考：MC 26.3 `ModelFeatureRenderer.Submit#batchKey()` 返回 `RenderType`；`RenderTypeFeatureRenderer.Group` 还会依据 `PreparedRenderType` 合并 draw；用户 Iris 1.11.7 的 `IrisPipelines#copyPipeline(RenderPipeline, RenderPipeline): void` 复制原有 ShaderKey 映射。新的管线仍需完全保持原材质状态和原 outline/OIT 行为，保证 Iris metadata、排序、热捕获记录和原节点一一对应；PIP 会保留提交节点给宽视野，阴影、重载、异步编译和失败恢复也须证明安全。以上静态路径不证明 mixin 顺序、可行性或最终效果；读取 `iris_Entity` 第四分量作为捷径同样不安全。

## 撤回前验证（2026-12-03）

- 当时的 Java 25 隔离套件：131 core、9 YSM、9 API、11 Molang 通过；6 个既有已知问题按 XFAIL 单独报告。撤回时删除了其中 29 个仅针对候选的测试并恢复原套件清单；当时的 160 项结果不是当前套件计数。隔离测试不编译全部生产代码或材质接线。
- `scripts/test_thermal_depth_render.py`：撤回前的 SwiftShader Vulkan 运行中，62 项**合成**深度/覆盖测试、90 项解析平面地形实验和 150 项理想化直接投影实验通过；另有 3 个遮挡、2 个同 ID 合批 XFAIL。旧 slope bias 斜面近墙控制泄漏 128/2048 像素，普通 slope=0 在部分斜面可见像素从 1024–1088 降至 0。默认模式返回 0、严格已知问题门禁返回 2。**这些结果不代表修复**；该测试不运行 Minecraft、Iris、真实光影、OpenGL、真实地形深度复制或用户 GPU。
- `scripts/test_release_jar.py` 的 11 项和 `scripts/test_ci_logging.py` 的 5 项曾通过；它们是审计脚本本身的测试，不代表本轮已生成或审计 jar。

原有 OpenGL 实现的 slope=2 bias 已随回退保留；上述 Vulkan 斜面近墙反例提示遮挡仍需专项研究，**不能将其等同用户显卡的 OpenGL 结果，也不能宣称原实现没有穿墙风险**。若以后继续修复，需同时验证经典/PIP、非目标实体、近墙遮挡、重载及异常恢复。用户已提供其能提供的 mod 和日志，不要求上传光影或其他文件。不得将回退、旧 artifact 或合成测试表述为修复。

## 回退后核对（2026-12-03）

- 除本调查状态所需的两处文档更新外，实验前 `8fd4f7455113` 所有已跟踪文件与工作树内容逐字节一致；无缺失。枪包修正和两个用户 jar 均保留。
- 恢复后的隔离套件及静态检查通过：131 个 JUnit 测试（102 core、9 YSM、9 API、11 Molang），另外分别报告 6 个原有 Lua 预期失败。这不是完整 Gradle 编译或游戏内验证。
- 保留的独立 Vulkan 探针改为读取测试样本后重新运行，62、90 和 150 个合成用例通过，另有 3 个遮挡及 2 个同 ID 合批 XFAIL；默认退出 0，严格模式退出 2。这不是对恢复后热成像实现的 GPU 验证。
- 相对实验前基线的本轮受控文档无空白错误；相对当前分支 HEAD 的全量 `git diff --check` 仍报告两个既有默认枪包文件的尾随空白/空行，已核实文件内容与实验前基线一致，未擅自修改。
