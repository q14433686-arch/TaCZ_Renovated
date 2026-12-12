# 26.3 姊妹线后续差异核查（2026-12-03）

## 范围与证据级别

本记录相对本线 `4199b8857fa6b466ef3073b9d520b216d3737d7e`，比较固定的 Fabric 姊妹树
[`31ebae52ee49eabb89d0934503f70aa5e6caabba`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/31ebae52ee49eabb89d0934503f70aa5e6caabba)。
按两边的 Git tree 比对：姊妹 Java 1,297 个文件中，676 个共同路径 blob 相同、453 个共同路径 blob 不同、168 个姊妹独有；
姊妹 Java/shader 共 1,308 个下载文件均核对 Git blob SHA。路径相同并不等于运行语义相同；453 个不同路径**没有全部完成逐文件语义审计**，近似 diff 仅作导航。默认包 4,176 文件中 4,172 个 blob 相同，既有 4 个 Lua 差异另见[原同步记录](SISTER_SYNC_120_263_20261203.md)。

本轮围绕渲染、mesh、配置、资源重载、GUI、输入、网络清理和可选集成核查，并直接适配下面有具体依据的缺口；并非声称两条线已完全等价。所有标注为替身、源码审计或旧 CI 的结果，都不等于真实游戏、完整 NeoForge/Iris ABI 或 GPU 验收。

## 本次源码候选

| 范围 | 实现及边界 |
|---|---|
| poly_mesh 法线与配置 | 增加镜像绕序、优先包法线、法线反转三个诊断项及 Cloth 入口，均默认关闭，改变后需资源重载；保持默认平面法线和旧绕序。退化面或不可用包法线改用有限非零回退。渲染是否符合具体枪包仍需实机验证。 |
| poly_mesh 光照与缓存 | CPU snapshot 发光骨骼与 cube 使用同一个 `IlluminatedRealSky` 策略；GPU 以量化环境光、发光结果和模式快照作为 key。开关/光影有效模式变化立即重烘，普通跨光档仍按原来的 1 秒节流；旧 hand buffer 与 world buffer 一样延迟释放。此开关默认关闭，**不是日月亮度问题已修复的证明**；真实 GPU 生命周期仍未验。 |
| poly_mesh 第一人称裁切 | 主枪及附加弹匣 CPU cutout 使用本线既有 `clipForViewmodel` gate：只有第一人称并满足实际 mask/clip 状态才换材质，translucent 保持原材质。scope 在 `BedrockGunModel.submit` 中先提交并登记 ocular。本项不覆盖声称全部配件、低倍率、GPU 或画面均已验证。 |
| geo 资源重载 | 客户端索引重建前主动交换 `PolyMeshSupport` parse cache；另保留原独立 reload listener。替身中的并发测试证明旧进行中解析只能写入旧 map；实际多个 listener 的顺序、重复失效可能导致的重新解析、活动模型和资源生命周期仍待游戏验证。 |
| 展示柜、抛壳、输入与诊断 | 描边回调捕获本次不可变 cell 列表，交错提取不再覆盖；`ShellRender` 注册真实节点名/索引。输入门禁在保留 player、鼠标捕获和无 screen 的同时检查无 overlay、窗口活跃。`RecoilDebug` 在相机写入、初值、视模相机和玩家旋转增量处增加默认关闭探针，不改变正常动画计算；逐帧日志仅用于短时诊断。 |
| 工作台预览 | 通过 NeoForge `peekScissorStack()` 将工作台预览与外层 scissor 求交；无交集时不提交，不能把 `null` 当作空矩形传给 PIP（`null` 的含义是无 scissor）。固定 [NeoForge patch](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/client/gui/GuiGraphicsExtractor.java.patch) 和 [MC `ScreenRectangle`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/gui/navigation/ScreenRectangle.java) 为源码证据，不是目标发行 jar ABI 检查。 |
| 靶矿车伤害 | 与固定姊妹 `TargetMinecart#shouldSourceDestroy(DamageSource)` 一致，爆炸在该钩子返回 false，非爆炸委托 `super.shouldSourceDestroy(source)`，不再无条件强制销毁。固定 [MC `VehicleEntity#shouldSourceDestroy(DamageSource)Z` 和 `hurtServer(ServerLevel,DamageSource,float)Z`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/entity/vehicle/VehicleEntity.java) 是源码依据；三项方法提取测试先红后绿，未运行游戏伤害或实体同步。此钩子之外仍有伤害累积/其他销毁路径，**不是爆炸完全免疫**。 |
| 物品名称 | 枪械、弹药、配件和工作台物品的公共 `getName` 仍使用 common 索引；对存在索引但名称为 null、空串或纯空白时使用现有 `custom.tacz.error.no_name` 翻译键，保持非空名称原文与缺索引时父类回退。对缺失 POJO 也防御性委托父类：正常索引工厂原本就要求 POJO 非空，此路径仅由替身模拟。固定姊妹四类方法均有同样的缺名提示；4 项实际方法提取测试中的缺名与空 POJO 反例先红后绿，另做无 client 索引静态检查，但没有运行专服或真实资源同步。 |
| 生物跨维度 | 姊妹在实体切换世界后初始化新非玩家实体；旧本线却在 NeoForge 可取消的传送前事件中重置旧实体。现改为在 `Entity#teleportCrossDimension` 返回时，对返回的持枪非玩家生物初始化；返回 null、不持枪或非生物不处理，玩家仍走原有传送后事件。失败或取消时不再提前重置对应原实体，同维度不触发该初始化；乘客若已单独成功传送则另算。该结论有源码、静态接线及合成替身测试，但没有游戏实测，也不覆盖第三方完全覆写 `teleport` 的路径。 |
| Iris scope 预热 | 已知真实维度时，即使 scope 的 `preparePipeline` 在切换当前管线后抛错，也尝试在 `finally` 恢复真实维度；无恢复目标时不切换。恢复本身失败会记录错误，不保证管线恢复。固定 [Iris `PipelineManager`](https://github.com/IrisShaders/Iris/blob/40ce065d3791c50ba14cafcab99ffa84a14da720/common/src/main/java/net/irisshaders/iris/pipeline/PipelineManager.java) 在赋值当前管线后仍执行其他逻辑，替身模拟了该异常顺序；**没有证据把它认定为用户整屏放大的根因**。其他 mod 的维度/管线状态、嵌套和真正恢复失败仍待验证。 |
| 阴影比例诊断 | 移植姊妹 `require=0` 阴影钩子的回执：仅在可确认 scope 管线先前不在 Iris 缓存、确实请求缩小且构造窗口未见钩子时告警；已有缓存、无缩小需求或缓存状态未知不告警。告警只说明可能失效，也可能是光影包无阴影；不是证明实际阴影尺寸。未搬销毁/重建管线的热更新，UI 明示新比例须等该管线重建，并删除“切换维度必然重建”的未经证实说法；性能描述只说明 texel 面积，不保证按面积节省帧耗。 |

固定 [Iris `IrisRenderingPipeline`](https://github.com/IrisShaders/Iris/blob/40ce065d3791c50ba14cafcab99ffa84a14da720/common/src/main/java/net/irisshaders/iris/pipeline/IrisRenderingPipeline.java) 的构造会读取阴影分辨率，固定 `PipelineManager` 可以在赋值后继续执行重载及 DH 检查；这些是固定源码形状，不是本机发布 jar 验证。该管理器按 ID 缓存管线：本线使用固定 `tacz:scope_pip` ID，主世界换维度不等于该条缓存必然销毁。新增替身契约重现跨维度复用与替换整张缓存后的重新构造；它没有实际重载 Iris 或验证阴影尺寸。

跨维度的①级源码依据：固定 [MC `Entity#teleport(TeleportTransition)`、`teleportCrossDimension(ServerLevel,ServerLevel,TeleportTransition)` 和 `restoreFrom(Entity)`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/entity/Entity.java)；后者通过保存/读取数据复制，非持久化的 `LivingEntityMixin` 普通 `ShooterDataHolder` 字段不会由此自动复制。旧接线在可取消的 [NeoForge `Entity` patch](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/world/entity/Entity.java.patch) 首行运行，取消或新实体创建失败时可能已重置原实体。实际新实体持枪时，本线首个服务端 tick 会补初始化，故不能声称旧实现导致生物永久无法开枪。本次 mixin 的目标描述符为 `teleportCrossDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/world/entity/Entity;`；它在原版方法完成添加目标世界和 `postTeleportTransition` 之后返回时运行，兼顾两个返回点的 null。它不覆盖第三方替换/覆写整个传送流程，取消后对已有乘客等副作用也不作事务保证。固定 [MC `ServerPlayer#teleport(TeleportTransition)`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/server/level/ServerPlayer.java) 自行覆写；对应 [NeoForge `ServerPlayer` patch](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/server/level/ServerPlayer.java.patch) 在实际换维度后发布 `PlayerChangedDimensionEvent`，玩家既有接线不变。上述为固定源码而非已检查目标发行 jar 的证明，`defaultRequire=1` 意味着实际目标漂移可能导致启动失败；新增正式 JUnit 描述符测试待新 HEAD CI，无法代替真实 Mixin/游戏运行。

## 不机械移植的部分

- 姊妹 `CommonNetworkCacheEvent` 对 Fabric 异步断连回调检查当前连接，并在 memory connection 提前返回。本线 NeoForge `LoggingOut` 从世界清理路径同步发送：本线已清客户端缓存/索引，唯独对共享的内置服务器 `CommonAssetsManager` 避免过早清除；枪包安装也已有当前连接身份检查。未证明相同的陈旧异步注销竞态，不照搬会削弱单机清理的 Fabric early-return。事件时序依据[固定 NeoForge patch](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/client/Minecraft.java.patch) 与 `NeoForgeClientHooks`，实际切服、断线与专服依然待测。
- 固定姊妹树虽保留 KubeJS、Accelerated Rendering、旧 player animator 和 OptiFine 源码，但其固定 `build.gradle` 的 `sourceSets` 仍明确排除这些硬依赖实现。不能把未参与构建的源码当作已可用功能移植；本线 KubeJS 事件桥仍为 no-op，不声称支持或断言外部项目没有发行版。本线已有自己的 REI/JEI 兼容接线，不用 Fabric 包装类覆盖。
- 固定姊妹 `TaczFeatureRenderers.register()` 虽注册了 `GunModelFeatureRenderer`，但所检索的 Java 实码没有 `FeatureRenderCompat.submit` 调用；`BedrockModel.submit` 走 snapshot 提交而非该原型入口。`GunPackProgressScreen` 在所检索的姊妹 Java 实码中亦没有构造/引用调用方。不能把这些独有源码仅凭存在当成当前在役的玩家功能；这里的源码检索也不证明所有反射或外部扩展都不存在。
- 固定姊妹 [`tacz.fabric.mixins.json`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/blob/31ebae52ee49eabb89d0934503f70aa5e6caabba/src/main/resources/tacz.fabric.mixins.json) 实际注册了四个 Punchy mixin。四个对应的本线文件除包名与注释外主体一致，NeoForge 元数据通过 `tacz.punchy.mixins.json` 及加载列表插件注册；本线第五个 LookInput 为额外 `require=0` 软钩子。比较了源码和注册，未加载 Punchy 发行版，**不证明任一钩子在具体版本命中**。
- 姊妹用接口及 mixin 使靶矿车不可乘坐；本线同名 `tacz$canBeRidden` 没有接线，但固定 [MC `AbstractMinecart#isRideable()Z`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/entity/vehicle/minecart/AbstractMinecart.java) 的父类默认即为 false，本线靶矿车未覆盖它，故不需要为相同行为照搬 Fabric mixin。其他 mod 对矿车的改写未测。
- 姊妹的 scope 管线空闲释放及阴影比例即时重建依赖销毁 Iris/Voxy GPU 资源；它是未结案问题的实验路径，本线未能证明在资源仍被使用、嵌套和其他 mod 下安全，故没有引入。当前比例在下一次自然构建时使用。
- 未照搬 Iris catch-and-skip guard：异常前 pass 可能已改变状态，直接吞异常不证明下一次 draw 安全。HAND 与 OIT、粒子 clipped 管线需要成套、按实际 pass 和 attachment 验证；现有相位门禁和预热替身不等于这些场景通过，详见 [Iris 调查](SISTER_IRIS_112_FOLLOWUP_20261203.md)。
- 用户同意撤回的热像候选有近遮挡及同 ID 合批反例，未引入姊妹 bias/nudge/face-shift；经典和 PIP 热像史莱姆暗面问题仍未解决。持续整屏放大目前仅有用户反馈暂时消失、没有控制对照；既有 FOV 单帧滞后和 scissor 合成反例都不能证明该持续故障根因。原日志调查保留在上面的 Iris 记录中。

## 本地验证（候选快照）

- Java 25 运行时与单独编译器类运行 `scripts/run_isolated_tests.py --with-static`：**332 PASS、0 跳过，另有 5 个单独报告的既有 XFAIL**。其中 mesh 20、描边 4、抛壳/输入/诊断/工作台 17、靶矿车 3、scope 预热 10、物品名称 4、跨维度回调 4；矩阵、实体、事件、资源、JSON、GUI、连接、父类、Iris/Voxy 与 GPU 等依赖为替身。详细计数和限制见[隔离测试说明](../../tests/isolated/README.md)。
- 运行器自检 13/13、同步静态接线 28/28、block/recipe 变异与基线 20/20、版本一致性通过；CI 日志脚本 10/10、release-jar 审计脚本的**合成 jar**测试 11/11。生物传送静态接线检查在旧代码上先失败、改后通过；四项方法提取测试在改后新增，不能称为先红后绿。工作台裁切和 scope 预热的相关反例均先红后绿，不能据此推断实际 GPU 画面。
- 额外临时合成加载实验把生产 `EntityMixin` 和 `TravelToDimensionEvent` 原类应用到同描述符的替身实体：成功、返回 null、取消、同维度、玩家路径及既有 tick 钩子均按合成断言通过；故意改名目标时 `defaultRequire=1` 导致预期注入失败。使用 Fabric 分发的 Mixin `0.17.3+mixin.0.8.8`、LaunchWrapper 和 Java 25，日志警告 LaunchWrapper 不支持该兼容级别；不是 NeoForge 的运行环境，也不是目标游戏字节码。正式 JUnit 新增 `EntityTeleportTargetTest`，准备在 Gradle 测试运行时反射核对真实目标描述符；本地只用替身编译执行过，待新 HEAD CI，不证明 mixin 命中。
- 本地 `./gradlew build` 在下载 Gradle 9.2.1 时遇到 SSL EOF，未进入工程构建。已推送的 `7813960` 在 GitHub [完整 build、正式 JUnit、实际 jar 内容核查和上传](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48916154895)、[compile](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48916154834) 和 [consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48916154855) 成功；该快照包含相机增量探针与靶矿车判断，但不含之后的维度缓存测试、文案订正、物品名称修正与生物跨维度接线。后续 `e466cd6` 的 [build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48918380167) 和 [compile](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48918380073) 失败、隔离套件和 consistency 成功；日志附件下载遇 EOF、原失败注释被长堆栈截断，原因暂未知。本轮先为 `run_logged.sh` 增加有界错误摘要（相关脚本测试先红后绿）以便重跑定位。沙箱无法访问 artifact 下载的重定向存储，未另行本地核验实际 jar 哈希；真实游戏和 GPU 组合仍需验收。
- 需要按 OpenGL/Vulkan、Iris 1.11/1.12、光影开关、第一人称/世界、GPU mesh 开关、多个倍率和不同枪包测试；尤其检查重新加载、切服/单机重进、PIP 最终图像、热像近遮挡、HAND/OIT、预热异常、阴影比例和资源释放。当前没有这些实测。
