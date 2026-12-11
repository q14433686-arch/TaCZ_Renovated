# 26.3 NeoForge ← 姊妹 Iris 1.12 / Vulkan 增量跟进（2026-12-03）

## 范围与结论

- 基线：本线 `26.3@b0a2e0aa15669f03c4967f659421772e317bb536`（PR #70 squash）；姊妹
  [固定比较 `820a1065...31ebae52`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/compare/820a1065e26a85703c21ee01ac5cfa8f5be9037f...31ebae52ee49eabb89d0934503f70aa5e6caabba)，36 个提交、33 个变更路径。姊妹的 `d99ce274` 已发布 Fabric `1.2.0+fabric.26.3.R1-hotfix2`；**本线版本未变，本记录不是发布或验收**。
- [姊妹固定移植单](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/blob/31ebae52ee49eabb89d0934503f70aa5e6caabba/docs/lineage/26.3-backports/R1_HOTFIX_IRIS_VULKAN.md)报告真实机器 Vulkan / Iris 1.12.3 的反馈；这不是 NeoForge 的运行结果。这里只择取可论证的防护，保留本线不同的手部阶段策略，不把 Fabric 入口、CI 日志或版本号直接复制过来。
- **本轮不是完整 Iris 1.12 移植**：光影下镜片桥、带混合材质的 phase 拆分、出错恢复与热成像都未完成；目前不能把 Iris 1.12 + OpenGL/Vulkan 描述为支持通过，尤其开镜、开火和粒子仍可能崩溃或裁切失效。

## 本轮候选

| 姊妹增量 | 本线处理 | 验证边界 |
|---|---|---|
| `9c69602`：懒 `HandRenderer` | `IrisCompat` 缓存**字段句柄**而非实例；兼容旧公开 `INSTANCE` 和新私有 `instance`，每次读取当前实例，分别解析阶段方法。只观察字段，不调用可能创建 GPU 资源的 `getInstance()`；无实例或解析失败沿用本线原来的回退。保留按物品透明度选择 solid/translucent 的 NeoForge hand gate，未改为姊妹的固定 solid。 | 旧/新同名类分 JVM 的替身测试，覆盖实例销毁与重建；非真实 Iris/NeoForge、mixin 或渲染验收。私有字段在实际模块访问受限时可能解析失败，日志会说明降级，回退不保证防崩。 |
| `0acfec9` → `b69f62f`：Vulkan 无 GL 上下文 | `IrisThermalDepthBias.begin()` 只有在 shader pack 活跃、设备报告 `OpenGL` 且当前线程有 LWJGL capabilities 时才进入裸 GL。重放状态改为线程局部并支持嵌套；apply/close 重新核对同一个 capabilities，发生变化则不调用 GL，无法恢复时告警。 | Java 替身覆盖防护、嵌套、线程和 GL 状态恢复，未发起 native GL 调用；capabilities 存在/相同也不保证 native context 正确。Vulkan 不施加等效 bias；原 OpenGL slope=2 的近遮挡安全未证，热成像问题仍未修复。 |
| `23babfb`：已关闭 mask view | `ScopeMaskTarget` 把既有 target 的尺寸检查提前到 `GameRenderer.extract` HEAD，新纹理先清黑、已注册 wrapper 先换指向再销毁旧 target；帧中发现尺寸变化延迟到下一帧。更换/失效时不再把上一帧的 mask、PIP 及视模裁切标记当作新纹理内容。首次仍惰性分配。 | 生产 target/wrapper 的内存替身测试覆盖正常次序与分配、清屏及旧资源销毁失败，静态检查帧入口；**不是 fullscreen/GPU 实测**。实际 mixin、无 extract 的第三方路径、嵌套/重复 extract、异步 GPU 生命周期和已缓存 draw 仍未证，不能宣称消除了全部 closed-sampler 崩溃。分配/清屏失败时禁用新选择并保留旧 view 供已有引用，资源保留到显式清理；销毁旧资源抛错则可能泄漏。显式 `close()` 本身仍须调用方保证没有待用 view，目前生产代码没有调用它。 |

此前的 `ScopeMaskTextureHandle.syncToMaskTarget()` 注释声称必须先画掩码；实际可以在 submit 先绑定 view，之后 prepare 取该 view，再由阶段边界写其像素。正常流程候选将 resize 移到快照之前，但**不证明其他调用方不会更早/更晚取快照**。帧内 resize 延迟可能有一帧尺寸不匹配，需实机观察。

## 未移植与风险

1. **WorldShader 桥 `e5ab6d2` / `de3b7a1`**：Iris 1.12 移除了本线旧桥依赖的 `ShaderCreator.link` / `ExtendedShader.iris$setupState`。`tacz.iris.mixins.json` 的 `defaultRequire: 0` 意味着目标缺失可能静默；当前没有新桥，不能宣称 Iris 1.12 scope mask 或 PIP 正常。姊妹桥依赖 Iris 内部描述符；若 sampler 注册失败，[Iris `ExtendedShader`](https://github.com/IrisShaders/Iris/blob/40ce065d3791c50ba14cafcab99ffa84a14da720/common/src/main/java/net/irisshaders/iris/pipeline/programs/ExtendedShader.java) 的 WorldShader 转换还可能把未登记 sampler 回退到 albedo。GLSL 各 define 组合、无纹理/注册失败的显式关闭、apply 异常清理与真实 jar ABI 均须先验证，不盲搬。
2. **phase 拆分 `2991a0a` / `c2765f1`**：本线裁剪火光管线同时被手持火光和世界粒子使用，且目前固定指派 `HAND`。固定 [MC `SubmitNodeCollection`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/SubmitNodeCollection.java) 将带 blending 的 custom geometry 归 translucent；固定 [Iris `ShaderKey`](https://github.com/IrisShaders/Iris/blob/40ce065d3791c50ba14cafcab99ffa84a14da720/common/src/main/java/net/irisshaders/iris/pipeline/programs/ShaderKey.java) 的 `HAND_CUTOUT` 只支持 opaque、`HAND_TRANSLUCENT` 支持 translucent，`findBestMatch(HAND)` 没有按 blending 自动选择后者；[Iris `IrisPipelines.assignPipeline`](https://github.com/IrisShaders/Iris/blob/40ce065d3791c50ba14cafcab99ffa84a14da720/common/src/main/java/net/irisshaders/iris/pipeline/IrisPipelines.java) 安装固定映射，不像原版部分材质的动态映射。姊妹实机已报告类似 attachment crash，**本线存在风险且本轮未修**。需分清 hand 的 `renderAllFeatures` 与世界 pass，拆分共享材质并逐一覆盖普通/发光/粒子/OIT、shadow 和资源重载；不能简单把全部 blended 材质改成 HAND_TRANSLUCENT，也不能强制所有枪进 solid。
3. **catch-and-skip safety net**：固定 Iris `WorldRenderPass#setPipeline` 在找 attachment 失败前已改动部分状态，单纯捕获异常不保证恢复；pass 身份、直接/间接/多 draw、嵌套与异常都须测试。姊妹 guard 是降级策略而非根因修复，本轮未移植。
4. **热成像 `b3ee261` / `f9cff37` / `d16cd4e`**：用户问题经典及 PIP 均存在；先前候选因近遮挡和同 ID 合批反例撤回。姊妹的 Vulkan 玩家反馈有价值，但不能推出本线的近墙/其他遮挡安全；不能以“偏移小于一格墙”证明安全。详细反例、旧 OpenGL bias 的限制和研究方向见[调查记录](../investigations/THERMAL_IRIS_SLIME_20261203.md)。没有移植 slope/nudge/face-shift，未修复史莱姆暗面。
5. **其他 GL 入口**：`IrisScopeMaskState` 的 GL 函数由 `backend.opengl.*` 目标 mixin 调用，但这不证明所有组合均无上下文错误；本轮未重构。thermal replay 的线程局部、嵌套及上下文变化仅经 Java 替身测试；上下文丢失时无法恢复旧 GL 状态，需关注警告并实机验证。
6. 默认枪包本轮无变动；沿用上轮四份 Lua 语义差异，`CC BY-NC-ND 4.0` 对修改/分发的授权仍须人工确认。未触及既存用户 jar、日志或构建报告。

## 来源和类型证据

- Iris [旧 `671a5c8` HandRenderer](https://github.com/IrisShaders/Iris/blob/671a5c87747d33983d7ed659461a64f46dfcb1f0/common/src/main/java/net/irisshaders/iris/pathways/HandRenderer.java) 使用公开 `INSTANCE`；[新 `40ce065d` HandRenderer](https://github.com/IrisShaders/Iris/blob/40ce065d3791c50ba14cafcab99ffa84a14da720/common/src/main/java/net/irisshaders/iris/pathways/HandRenderer.java) 使用可关闭、重建的惰性 `instance`。均为固定源码，不是对用户发布 jar 的断言。
- 固定 [MC `Minecraft.renderFrame`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/Minecraft.java) 先 extract 再 render；[`RenderSetup`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/rendertype/RenderSetup.java) prepare 时读取 view，[`PreparedRenderType`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/renderer/rendertype/PreparedRenderType.java) 保存并在 draw 绑定。[`CommandEncoder#clearColorTexture(GpuTexture, Vector4fc)`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/api/commands/CommandEncoder.java) 的 [frontend 实现](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/renderpearl/frontend/FrontendCommandEncoder.java)要求不在 pass 内且纹理可用于渲染和 copy-dst；[`RenderTarget#createBuffers`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/com/mojang/blaze3d/pipeline/RenderTarget.java)分配的颜色纹理 usage 为 15。实际 .51-beta 发行 ABI、第三方渲染顺序、提交后 GPU 资源寿命未核。
- 固定 MC 源码设备名为 `OpenGL` / `Vulkan`；[LWJGL 3.3.6 `GL.getCapabilities()`](https://github.com/LWJGL/lwjgl3/blob/3.3.6/modules/lwjgl/opengl/src/main/java/org/lwjgl/opengl/GL.java) 为线程局部，可返回 null 或抛异常。测试替身不能证明 driver/context 行为。
- `IrisCompatMixinPlugin` 仍使用本线既有 FML LoadingModList 早期检测；[`12.x` 固定源码](https://github.com/neoforged/FancyModLoader/blob/3e5644349890a764e200e26508fe1f0c890ae036/loader/src/main/java/net/neoforged/fml/loading/LoadingModList.java)含相应查询 API，但没有检查目标 `.51-beta` 发行 jar。新 `WorldShader` mixin 尚未引入，不能因源码可查便假定可用。

## 本地验证与仍需的门禁

- Java 25 替身隔离套件：**215 JUnit 通过、0 跳过，另有 5 个已知合成重入 XFAIL**；默认 0 只表示反例如期重现，`--fail-on-known-issues` 按预期退出 2。`--with-static` 的严格版本和源码门禁、12 项运行器自检、20 项 block/recipe 变异/基线、16 项同步接线通过；另有 CI 日志脚本 7/7、release-jar 审计脚本的**合成**测试 11/11、Markdown 链接与 `git diff --check` 通过。细项见[测试说明](../../tests/isolated/README.md)。额外临时源码变异 9/9 由对应替身断言捕获，仅说明这些反例能被检测。
- 沙箱无法连接 Gradle 分发站（SSL EOF），这些测试不是完整 Gradle 构建、正式 JUnit 或发布 jar。基线 `b0a2e0aa` 合并后 build/compile/consistency Actions 已成功；当时 JUnit 汇总与 jar 检查步骤成功但具体数无法从 CDN 取回，**不适用于本轮改动**。
- 需要在本线候选逐项核验真实 NeoForge + Iris 1.11 / 1.12、OpenGL / Vulkan、无光影 / 光影、solid 与 translucent 手持、世界与手部混合粒子、持续开火、镜片/文字/手臂裁切、首次开镜、resize/全屏、资源及光影重载、PIP 与影子/OIT；异常应检查 pass 状态及下次 draw。热像另测经典/PIP、近墙/非地形遮挡、非目标实体、同 ID 合批及多种距离。专服、双客户端、枪包许可与发布检查也仍开放。
