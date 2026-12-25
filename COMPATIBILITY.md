# TaCZ: Renovated 26.3 / 26.2 兼容矩阵

当前候选：`1.2.0+neoforge.26.3.R1`（未发布；代码提交 `a6e5784` 已通过 CI，实机验收未完成）。
下方既有逐 Mod 表格仍是 **26.2 线历史快照**，不表示 26.3 可安装性或兼容性通过。
TML / PIP 专项说明见根 README §2 与 [`docs/MESH_LOADER.md`](docs/MESH_LOADER.md)。

历史矩阵适用构建：`1.1.8+neoforge.26.2.R2`（**R2 期快照**）。
游戏 / 加载器：Minecraft 26.2 / NeoForge 26.2.0.64  
核验日期：2026-08-22（2026-09-02 补：Iris 行实机反馈）

> **状态纪律**：下表的“API 已核”表示发布文件、坐标与源码签名已核对，**不等于游戏内
> PASS**。旧 L0-L3 回执覆盖 LR 合入前的 26.2 核心候选；26.3 当前候选必须重新
> 构建、专服与多人验收。26.1.2 的 LR 单机/专服 PASS 也不自动继承到 26.3。

## 26.3 当前候选增量

- **Iris 1.12 / Vulkan：兼容候选，未验收**。已适配新旧 hand singleton、限制 thermal
  裸 GL 的后端/上下文、提前处理 scope target resize，并接入 WorldShader 掩码桥与自有
  HAND 映射的实际 pass 选择候选；部分材质提前登记并有限退避重试。注入点不匹配时
  跳过新钩子；源码、替身或模拟 mixin 测试都不能证明发行 ABI 或 GPU 行为。
  开镜、开火或粒子仍可能触发 attachment 崩溃或裁切失效；NeoForge + Iris 启动、首帧、
  OIT、重载及资源生命周期均未验证。详见[增量记录](docs/records/SISTER_IRIS_112_FOLLOWUP_20261203.md)。

- **Iris 热成像已知问题（未验修复）**：用户报告使用 Iris 与 Complementary Reimagined r5.9.3 时，史莱姆正面发暗；经典和 PIP 均受影响。旧候选已撤回，后续有姊妹深度补偿选项（R1 重发布起默认开启，可手动关闭），但合成测试发现遮挡反例；本 NeoForge 候选的真实画面与遮挡安全均未验证。见[旧调查](docs/investigations/THERMAL_IRIS_SLIME_20261203.md)和[实验记录](docs/records/THERMAL_EXPERIMENT_OPT_IN_20261203.md)。

- **1.2.0 同步**：JEI observer 与 REI 定向刷新、Iris/vanilla scope/PIP、粒子及
  非玩家弹药 capability 已随本轮代码提交通过 CI 编译，仍未实机验证。双查看器回退会避免触发全局资源重载；
  JEI 钩子不可用时条目可能陈旧。CI 已解析并编译 pin 的 REI 坐标，但未验证运行时 ABI。
  详见 [同步记录](docs/records/SISTER_SYNC_120_263_20261203.md)。
- **YSM**：TaCZ 状态门面和可选显式渲染握手已接线；已核 ModernYSM 源码自行反射原 API，
  未证明调用握手。发布构件与跨模组实机均未验收，详见 [YSM 状态](docs/YSM_COMPAT.md)。
- **KubeJS**：本线 TaCZ→KubeJS 事件镜像为 no-op，插件/脚本桥未实现；原生
  TaCZ/NeoForge 事件不受该门面影响。这不是 KubeJS 支持或发布构件不可用的结论。

- **Carry On 2.12.0（26.3）**：上游 branch/tag source commit
  `168f3fb28fd7ff48d342483142469c3023c54ec0` 已核。`PickupHandler#tryPickUpBlock`
  保存方块与 BE 数据后清除 BE、再以 `removeBlock(pos, false)` 移除根方块；本仓在可达性/通用条件检查后才重定向到匹配 root，并拒绝孤立 companion，保留完整放置空间预检。**仅做源码核对，未实机验证**；
  需验证两种摆向/三种工作台、拾取/完整放置、空间受阻失败不清数据，以及携带模型/BlockId。
- `tacz:target` 与 `tacz:statue` 仍保留现有 Carry On 黑名单；本次不改变其对象抓取策略。


## 内置 LRTactical

| 范围 | 本仓接入 | 当前状态 |
|---|---|---|
| 物品与投掷行为 | throwable / melee / detonator / consumable；explode / sticky / smoke / stun / effect-cloud | 26.3 候选改动尚未正式构建或实机 |
| 闪光盾和新增战斗逻辑 | 被动格挡、闪光、推击、背刺及易燃效果 | 源码候选；NeoForge 事件、专服和多人均未验 |
| 数据与网络 | index/data/recipe/filter/Lua；独立 `lr2` payload；登录/重载同步 | 与旧 `lr1` 不兼容，双端须同构件；未实机 |
| 客户端反馈 | tooltip、HUD、冷却、声音、震屏、动态物品与 PAL 动画 | 源码候选；GPU、可选 PAL 和真实连接未验 |
| 原作资源 | 独立资源根与少量主资源覆盖，打包配置已接入 | ARR、不重新授权、非商业；作者意见和撤回机制见 [NOTICE](LICENSES/LRTactical-Assets.NOTICE.md)，实际 jar 未核 |

来源与 descriptor 证据见
[`docs/records/LR_R1_SYNC_26_2_20260822.md`](docs/records/LR_R1_SYNC_26_2_20260822.md)。

## 依赖钉选

> **26.3 增量（2026-09-30，详见 CHANGELOG「姊妹仓 26.3 线增量同步」与
> PORTING_STATUS「26.3 后续修复」）**：REI `26.3.823`（+Architectury `22.0.3`，
> maven.shedaniel.me / maven.architectury.dev）与 SSR `26.3-5.2.0+neoforge`
> （Modrinth maven）已恢复参编；Cloth `26.3.159`；JEI 维持 `31.0.0.5`
> （jei-26.3-neoforge）。后续发现 Controllable 已发布 `0.26.2+26.3` NeoForge 版：
> 本线已恢复可选桥的源码接线，用户需自行安装 Controllable 和其所需 Framework
> `0.13.27+26.3`；尚未实机验证手柄、绑定及震动。构件、API 和测试边界见
> [审计跟进](docs/records/SISTER_263_AUDIT_FOLLOWUP_20261203.md)。下表为 26.2 历史证据。

| Mod | 26.2 NeoForge 构建 | 本仓接入 | 当前状态 |
|---|---|---|---|
| Cloth Config | `26.2.155`，`me.shedaniel.cloth:cloth-config-neoforge:26.2.155` | T 键 / Mods 配置页；缺失时下载提示 | 坐标与 API 已核；未实机 |
| Player Animation Library (PAL) | `1.2.6+26.2` merged Fabric+NeoForge，Curse file `8674798` | 第三人称枪械动画 | 源码 API 已核；未实机 |
| Controllable | `0.26.1` NeoForge 26.2，Curse file `8403602` | 手柄绑定、连射轮询、开火震动 | 源码 API 已核；未实机；运行时另需其 Framework 依赖 |
| Shoulder Surfing Reloaded | `5.0.7` NeoForge 26.2，Curse file `8445037` | v5 plugin event、双手枪械 adaptive aim、准星 | plugin/API/发现机制已核；未实机 |
| JEI | `30.24.0.176`，`mezz.jei:jei-26.2-neoforge:30.24.0.176` | 工作台、配件/弹药查询、subtype、native recipe-sync lifecycle | 30.24 source/API 已核；未实机 |
| REI | `26.2.820` NeoForge，Curse file `8271756` | 工作台、配件/弹药查询、subtype、native recipe-update lifecycle | source/API 已核；未实机 |
| Architectury API | `21.0.2` NeoForge | REI 26.2.820 的编译/运行依赖 | 按 REI 26.2 source 原始 pin |
| Iris | `1.11.2` NeoForge 26.2 | 反射 API、HAND/HAND_TRANSLUCENT、shadow、`ShaderCreator#link` 内 fragment `createShader` 直拦截、per-program mask sampler | Iris 26.2 common source/descriptor 已核；Fix-A 的 [`compileJava` + full build CI 已通过](docs/records/REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md)，`HAND_ONLY` / `ALL` / `OFF` **运行期**矩阵待跑。2026-09-02 用户反馈只证明旧桥当时的 PIP/mask 行为，**不是**本次 Fix-A 的 NeoForge PASS。 |
| Carry On | `2.11.0` NeoForge 26.2 | 多格工作台 root/companion、放置预检、携带模型 BlockId | 2.11.0 descriptor 已核；未实机 |
| First-person Model | **无 NeoForge 26.2 文件**；2.7.2 只有 Fabric 26.2，NeoForge 止于 26.1.2 | 反射 ActivationHandler 已按 2.7.2 API 预留 | 当前不列为可安装兼容；桥保持 dormant |
| Not Enough Animations | **无 NeoForge 26.2 文件**；1.12.4 的 NeoForge 文件止于 26.1.2 | 直接手臂提交 guard 已按 1.12.4 API 预留 | 当前不列为可安装兼容；桥保持 dormant |
| Punchy! | 有 NeoForge 26.2：`2.7d`，Curse file `8697217` | 可选 `@Pseudo` mixin 走 Punchy 既有 blacklist / 让出路径 | API/target 已核；未实机。无 Punchy 时 plugin 不应用 mixin |

## 源码证据

- **PAL 1.2.6+26.2**：tag `v1.2.6+26.2` →
  `7d2a480808962608018ea77b23fdebe9baaa3ea8`。已核
  `PlayerAnimationFactory.FactoryHolder#registerFactory`、
  `PlayerAnimationAccess#getPlayerAnimationLayer`、controller/fade/adjustment/loader API。
- **Controllable 0.26.1+26.2**：tag `v0.26.1+26.2` →
  `7333428d29464db914750eac2a039c22102e3e65`。已核 `ButtonBinding` 构造器、
  `InGameContext` protected 构造器、`OnPressAndReleaseHandler#create`、
  `Controllable#getBindingRegistry/#getController`、`Controller#isButtonPressed/#rumble`。
- **Shoulder Surfing 5.0.7**：tag `26.2-5.0.7` →
  `ab65e01733dbe1ae70fba90bc2744c1682018539`。已核
  `IShoulderSurfingPlugin#register(IEventBus)`、
  `ComputePlayerAimStateEventHandler` 与 NeoForge `PluginLoaderNeoForge` 对
  `shouldersurfing_plugin.json` 的扫描。
- **JEI 30.24 source line**：commit
  `886b3644c62f4c18ffa22a23a0de0e1130e2f507`（`specificationVersion=30.24.0`）。
  本仓 34 个 JEI import 均在 26.2 source 存在；NeoForge 端继续通过
  `RecipesReceivedEvent` 启动/刷新。
- **REI 26.2.820**：branch commit
  `2be20928abd9f1164fd9fd251268041c036b580f`。本仓 REI import 均存在；额外
  `me.shedaniel.math` 类型由 Cloth/REI 依赖提供。REI 的 native recipe-update
  START/END 生命周期已核；不再调用内部的 `reloadPlugins(MutableLong,ReloadStage)`，避免
  与其异步任务竞争。该 source 明确 pin Cloth `26.2.155`、Architectury `21.0.2`。
- **Iris 26.2 / 1.11.2**：Iris `26.2` branch commit
  `48d0c259895487b281651de1bc058bf7d6814daa` declares `MOD_VERSION = "1.11.2"`.
  Its shared `common` `ShaderCreator#link` invokes
  `createShader(String, ShaderType, String)` for the fragment source; the exact
  target descriptor is
  `(.../ShaderCreator;createShader(Ljava/lang/String;L.../ShaderType;Ljava/lang/String;)I)`.
  This is the loader-neutral target used by the NeoForge optional mixin. The release
  asset itself was not used as a byte-hash assertion; compile and runtime remain separate
  gates. Full port/disposition and test protocol:
  [`docs/records/REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md`](docs/records/REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md).
- **Carry On 2.12.0（26.3）**：branch/tag source commit
  `168f3fb28fd7ff48d342483142469c3023c54ec0`。已核 reach / 通用条件早于 `getCarryData`，
  随后保存方块实体数据、移除方块实体并调用 `removeBlock(pos, false)`；本仓在该调用点后
  重定向有效 companion 并拒绝孤立半边。placement 的方块/方块实体顺序也已核；本次仅源码核对，
  **未作本 mod 的游戏内兼容验收**。
- **Carry On 2.11.0**：tag `v2.11.0` →
  `b82a8ccfe8b4a9af98b7485826c2162e8faaae81`。已核：
  `PickupHandler#tryPickUpBlock(ServerPlayer,BlockPos,Level,BiFunction)`、
  `PlacementHandler#tryPlaceBlock(ServerPlayer,BlockPos,Direction,BiFunction)`、
  `CarryRenderHelper#getRenderItemStack(Player)->ItemStackTemplate`，以及
  `CarriedObjectRender#drawBlock` 紧接 `.create()` 的调用点。
- **FPM / NEA API**：FPM 2.7.2 tag
  `eef8f91206c9f0ad1681111235c0d802349f986a` 的
  `FirstPersonAPI#registerPlayerHandler(Object)` / `ActivationHandler#preventFirstperson()`；
  NEA 1.12.4 tag `dd7e5e191839de8044b8bc942304e2b1ead7950f` 的
  `NEAnimationsLoader.INSTANCE.playerTransformer` /
  `PlayerTransformer#renderingFirstPersonArm(boolean)`。当前只是未来兼容预留，因为无
  NeoForge 26.2 发布文件。
- **Punchy! 2.7d NeoForge 26.2**：本体 ARR、无公开源码，未下载/反编译 jar。class/method
  目标由公开兼容层交叉核对：姊妹项目
  `TaCZ_Refabricated_Unofficial` 的 Punchy `@Pseudo` mixin、Scorched Guns NeoForge
  `top.ribs.scguns.mixin.client.compat.punchy.*`，以及 Epic Fight Compat
  `dev.khanhtimn.efcompat.mixins.punchy.*`（直接 import `punchy.client.render.PunchyArmRenderer`、
  `punchy.client.state.HandEquipStateMachine`、`punchy.client.state.MovementStateMachine`，
  并 wrap `wasItemBlacklisted` / `renderFirstPerson`）。本仓只取“持 TACZ viewmodel 时让出”
  的游戏语义，不复制 Fabric API 表面。`@Pseudo + require=0`：目标改名时无 Punchy 实例不崩，
  有 Punchy 时仍需按矩阵复测。

## 图形后端边界

| 后端 | 状态 |
|---|---|
| OpenGL（无 Iris） | 阶段边界离屏 ocular mask 已接入；GPU 未实测 |
| OpenGL + Iris 1.11.2 | 双写入点（`trySetup` RETURN + `iris$setupState` RETURN）、斜率空间凸包 mask 与 per-draw reset 保留；Fix-A 另在 `link` 的 fragment `createShader` 调用用 `@ModifyArgs` 直接取得 name+source，默认只改名含 `hand` 的程序。`IrisScopeMaskInjection=HAND_ONLY` / `ALL` / `OFF` 由 Cloth Config 提供；每 program 扫描 active sampler 分配空闲 unit、无空闲即 mode=0、并在 debug 时输出 sampler/validate 证据。**CI compile/build 已过，但本线新代码未 GPU 实测**；2026-09-02 用户反馈是旧实现的 PIP/mask 行为确认，不外推为 Fix-A PASS。见 [同步记录](docs/records/REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md)。 |
| Vulkan | `earlyWindowControl=false` 后用户启动 PASS；低倍准星 containment 报告 FAIL，已拆分 reticle-only/full-viewmodel mask 修复，当前 HEAD 待复测 |
| 其他 shader replacement / Aperture | 没有已核 bridge 时走普通未掩码回退；未作为硬依赖接入 |

## 其他兼容层

- **ImmediatelyFast**：26.2 已没有旧 `ImmediatelyFastApi#getBatching` 接口；Feature
  Rendering 下不需要手动断批。本仓 hook 是有意 no-op，不应描述成“修复/加速支持”。
- **Accelerated Rendering**：没有已核的 26.2 Feature Rendering API；加速路径强制关闭，
  普通渲染不受影响。
- **Zoomify**：没有 NeoForge 26.2 构建，hook 为 no-op。
- **TaCZ Tweaks（`tacztweaks`）**：第三方 addon，本仓不接入、不依赖。
  `2.14.2+neoforge.26.2.Beta-1`（源码 `q14433686-arch/TaCZTweaks_Unofficial` 分支
  `26.2-neoforge`）已逐文件核对：不含任何渲染 / 光影 / 掩码代码，也没有 Iris mixin。
  它自己不含渲染代码，但进入 mod 列表会改变 mixin config 应用顺序，
  而本仓的镜内裁剪原先在该顺序上是脆的（Iris 与本仓都在 `trySetup` RETURN 注入），
  故「装上它才坏」是真实因果链、只是不经过它的代码。已改为与顺序无关，取证见
  [`docs/records/SCOPE_MASK_HULL_SLOPESPACE_20260827.md`](docs/records/SCOPE_MASK_HULL_SLOPESPACE_20260827.md)。
- **Carry On**：`tacz:target` / `tacz:statue` 仍在黑名单；多格工作台不在黑名单，依赖
  optional mixin 做原子 root/companion 处理。

## 必须执行的用户矩阵

1. 无可选 Mod：客户端、专服、进服、枪包同步、工作台。
2. Cloth only：T 键、Mods 配置页、保存；无 Cloth 的提示回退。
3. PAL only：第三人称持枪、切枪、趴姿→站立、淡出重复。
4. Controllable + Framework：绑定、按住连射、换弹/近战/瞄准、各 fire mode 震动。
5. Shoulder Surfing 5.0.7：双手枪判定、adaptive aim、free-look、准星。
6. JEI only / REI only / JEI+REI：默认包的 24 条 ammo 工作台配方、TaCZ Ammo Query、第三方包、远程同步后刷新、工作台 catalyst；并用缺失/`null` materials、`[null]`（及尾逗号解析失败）、有效空数组验证整条拒绝/空数组保留、服务端不向旧客户端同步非法 JSON，以及 JEI/REI 不构造坏 recipe。专服端不安装 viewer 的场景也要分别验证。
7. Iris 1.11.2：无光影/有光影、HAND solid/translucent、shadow、mask mode 泄漏、水/粒子/云；光影下依次验证 `HAND_ONLY`、`ALL`、`OFF`，每次改档重载 shader pack，并保存 debug sampler/validate 日志。不要把别的 NeoForge 版本或 Fabric 分支的结果外推到本线。
8. Carry On 2.12.0（26.3）：A/B/C 工作台任一半格搬起，超出 reach 时保持失败，验证两种摆向的 root/companion 校验、孤立 companion 拒绝、权限回调位置、完整放下、阻挡时原子失败及 BlockId 模型。Carry On 2.11.0（26.2）另行按对应运行环境回归。
9. Vulkan：阶段边界 target 切换、mask debug 预览、无 device loss、镜身/准星/火光裁剪。
10. LRTactical：单机与专服分别验证 tooltip/HUD、投掷/近战/消耗品、烟雾/闪光、
    index 同步、实体 tracking、分类冷却及至少一个 LR 内容包。
11. Punchy! 2.7d：普通工具动画仍由 Punchy 控制；枪/刀/手雷无第二套手臂、无
    walk/sprint/camera-lag 叠层，右手贴在枪上；收起后恢复。另测开镜灵敏度与无
    Punchy 时同量级。光影目镜裁切不在本轮修复范围内。

完成上述测试前，只能写“API/坐标已核”，不能写“兼容 PASS”。
