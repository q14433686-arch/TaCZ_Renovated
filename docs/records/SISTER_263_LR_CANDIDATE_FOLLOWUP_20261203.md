# 姊妹 26.3 LR 后续候选与验证边界（2026-12-03）

> **未发布、未完成、未实机验证。** 本记录描述 `d429ae8c6d43b98db4ed070684d572f0fb5feb16` 之后的工作树候选，对照固定 Fabric 快照 [`1e7d2fa5b316109c5eba0a961ce436d3f99dbe28`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/1e7d2fa5b316109c5eba0a961ce436d3f99dbe28)。它不是 505 路径的逐项完成清单，也不是等价性、正式构建或游戏通过证明。[全生产树路径清单及已知差异](SISTER_263_FULL_AUDIT_1E7D2FA_20261203.md)覆盖更大范围，仍不是全量语义验收。[前一阶段记录](SISTER_263_UPDATE_1E7D2FA_20261203.md)中的 553 项和“未导入资源”均是当时的历史结果。

## 源码候选

- 近战状态、输入、盾牌、易燃、投掷物终止、声音、震屏、粒子与 PAL 第三人称动画增加 NeoForge 接线。服务端仍决定视线、索敌与伤害；输入冲突、重绑定、连段/缓冲、切槽、死亡和部分重入有替身回归。投掷物测试只提取基类方法，三个子类的真实副作用接线、网络和世界未验证。
- 四类新增 S2C 反馈为自定义声音、近战动画、震屏和盾牌反馈；客户端处理检查来源 `Connection`。必需 LR registrar 从 `lr1` 升为 `lr2`，投掷物 spawn 数据中的可选粒子用布尔前缀与注册表感知 codec；双端须使用同构件。真实协商、序列化、断连竞态和多人未运行。
- 工作台使用 26.3 的 `id` / `minecraft:custom_data` 图标，并加入 `lrtactical:misc` 闪光盾页签；filter 使用本线 `lrtactical:default`。盾牌两条 3D 路径均选择半透明材质。静态检查不证明工作台 codec、配方合成或渲染；撤回资源后，前三个图标仍含原作 ID，当前仅检查它们可走项目占位模型，实际 UI 未验。
- PAL 移动层在配置片段缺失时停止旧动画，并区分停止已排队与仍在播放同一片段。7 项提取生产方法的替身测试覆盖停止、恢复、资源重载与玩家/层隔离；这不是加载真实 PAL。普通和闪光弹的 `FLASH` 保持姊妹的 `0xFFFFFF` 参数：其初始 ARGB alpha 为零，但 26.3 原版 `OverlayParticle.extract` 会重新设置 alpha，不能据此断言闪光不可见或声称修复了它。
- 爆炸的 `destroyMultiplier` **仍未生效**（原作 C4 配置为 2）；原作自定义爆炸作用于方块射线初始能量，而原版射线及阻力衰减不同。简单扩大半径不等价，未实施。易燃效果只保护原版两类 consume effect 的移除，不保护其他模组自定义解药；命令、直接移除及自然过期不应被保护，真实事件/mixin 尚未执行。

## 资源来源与可撤回范围

固定原作 [`cd7a39ccd681f15c5953f1b76d108458fc983e7c`](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements/tree/cd7a39ccd681f15c5953f1b76d108458fc983e7c) 资源保留 **All Rights Reserved**，非正式、非商业的意见并非全体作者正式授权，条件和署名见 [NOTICE](../../LICENSES/LRTactical-Assets.NOTICE.md)。

[`LRTACTICAL_ASSETS.tsv`](../../LRTACTICAL_ASSETS.tsv) 共 306 条：273 `ship`、6 `override-main`、3 `merge-main`、24 `skip`。独立资源根和主根覆盖合计 279 个产物；英语/简中各合并 70 键，声音合并 8 键；7 个配方调整 `c:leather` 为 `c:leathers`。原作 306 个源 blob、279 个产物和 148 个合并键经固定原作目录核对。选择性阶段清单所说 274 个独立文件是姊妹两棵快照的历史差异，不是本线当前分类。

撤回脚本先核对账本、备份和修改，拒绝已记录路径中的符号链接/特殊文件及独立根内未记录条目；账本和恢复元数据在读取前也会检查。然后只移除 `ship`、恢复 6 个占位、删除记录中的合并键。`--verify-withdrawn` 检查这些已记录条件，但 **24 个 `skip` 不会删除**，包括五个此前已存在且与原作相同的 Lua；其他命名空间或改名副本也不在检查范围，不能将检查通过当作完整法律清理。预检不是事务；并发修改或后续 I/O 错误仍可能导致部分变更，操作前应备份。

实际工作树仍保留原作资源。仅在临时副本执行过完整撤回→从固定原作重导入→核对→再次撤回，额外本地翻译被保留。撤回后低抛箭头改走几何提示，易燃图标使用可复现的独立占位；效果图标、原版烟雾定义及工作台占位只做文件/源码检查。构建配置加入资源根及 NOTICE/账本，**实际 jar 尚未构建或核验**。

## 姊妹新增 mixin 与 NeoForge 接点

以下五个 Fabric mixin 不以原名移入本线；源码对照找到替代接点，但并不代表逐行为等价或已运行：

| 姊妹路径 | 本线候选与差异 |
|---|---|
| `AvatarRendererArmPoseMixin` | 客户端为闪光盾注册 `IClientItemExtensions#getArmPose`：主手 `CROSSBOW_HOLD`、副手 `EMPTY`。NeoForge 的 AvatarRenderer 补丁在原版姿势之前查询该接口；注册与渲染均未实测。 |
| `AnvilMenuMixin` | `LrCombatEvents#onAnvilUpdate` 比较两个 LR 自定义物品，ID 不同时取消事件。NeoForge 在原版结果计算**之后**发事件，最终取消会清空结果和花费；姊妹在 `createResult` 开头拦截，因此事件观察顺序不同。 |
| `LivingEntityFlammableMixin` / `PlayerFlammableMixin` | 两者分别修改原版生物与玩家的伤害；本线统一使用 `LivingDamageEvent.Pre`。这是原作 NeoForge 的事件位置，但与姊妹并非严格等价：NeoForge 的 Pre 在吸收生命值**之前**，姊妹在吸收之后修改。无其他修改时，例如 4 点伤害、3 点吸收、倍率 2，本线流程会剩 5 点健康伤害，姊妹流程剩 2 点；真实伤害流程未运行。 |
| `PlayerAttackBackstabMixin` | 原版攻击使用 NeoForge `CriticalHitEvent`，LR 自定义近战也显式发该事件；本线沿用原作事件规则和 HIGH 优先级。NeoForge 原版攻击即使未满蓄力也会发事件，而姊妹的 `fullStrengthAttack && canCriticalAttack` 在未满蓄力时短路，故普通弱攻击的背刺条件不同。事件顺序、其他模组和实际伤害未验证。 |

新加的 8 项替身测试直接编译本线 `LrCombatEvents`、`BurnedEffect`、`Backstab`，检查取消条件、火焰倍率、方向、附魔缺失和注解；事件、实体及注册表是替身，不执行 NeoForge 总线、吸收流程或 mixin。姊妹已有的切换使用与盾牌格挡 mixin 在本线另有候选实现，同样尚未实际注入。

### 被动闪光盾的事件边界

`LivingEntityFlashShieldMixin` 在 `applyItemBlocking` 入口对适用的被动主手盾单独构造并发送 `LivingShieldBlockEvent`，初值 `getBlocked()==true`、`getOriginalBlock()==false`，后者表示这次**被动提议**不是通过原版主动盾组件路径得到的。监听器可以拒绝或调整格挡；候选代码将返回格挡量同时限制到事件容器和方法收到的伤害，避免监听器先增大容器后令原版相减为负。格挡提议和耐久使用同一份发事件前的栈引用，换手后不会误伤或禁用新盾；但若监听器移动旧栈后恰好使其破损，破损通知仍标记主手位置，尚需真实事件链验证。

这里的 `getOriginalBlock()==false` **不独立计算另一只手的原版盾是否本来也能格挡**。如果持闪光盾时副手正主动使用另一个带 `BLOCKS_ATTACKS` 的物品，NeoForge/原版后续仍可能调用那个副手物品的格挡音效或破防路径；第三方监听器也可能按 `getUseItem()` 猜测格挡物品。本线尚未决定是否改变姊妹的被动盾优先语义，也未证明这种组合安全。真实事件注册、监听器顺序、重入、玩家、世界、耐久与 mixin 注入均需验证。

18 项隔离测试分别提取实际事件回调及 `onBlocked` 方法：11 项检查事件提议、拒绝、数值、来源栈和嵌套容器，7 项检查合成耐久、换手、音效/反馈及破损通知；另编译完整的盾牌 mixin 源码。事件总线、实体、物品和世界都是替身。被动事件标记、监听器扩大容器、回调换手，以及合成实体两次取手持物品得到不同引用这四个反例先后失败、修改后通过。它们不编译完整盾牌物品类，不运行真实 `tryBlock`、NeoForge 或 mixin 注入。

## 固定源码证据（不是发行 ABI 或运行结果）

- NeoForge 26.3 源码 [`AnvilMenu` 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/world/inventory/AnvilMenu.java.patch) 在 `createResultInternal()` 后调用 [`CommonHooks#onAnvilUpdate(AnvilMenu, ItemStack, ItemStack, Container, String, Player): void`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/common/CommonHooks.java)；事件取消时该 hook 清空结果、经验和材料花费。
- 同一提交 [`Player` 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/world/entity/player/Player.java.patch) 在计算原版 critical 后调用 `CommonHooks#fireCriticalHit(Player, Entity, boolean, float): CriticalHitEvent`；[`LivingEntity` 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/world/entity/LivingEntity.java.patch) 和 Player 覆写在吸收前调用 `CommonHooks#onLivingDamagePre(LivingEntity, DamageContainer): float`。[`LivingDamageEvent.Pre`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/event/entity/living/LivingDamageEvent.java) 也明确记载吸收在之后处理。MC 26.3 [`Player#canCriticalAttack(Entity): boolean`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/entity/player/Player.java) 是 private，描述符 `(Lnet/minecraft/world/entity/Entity;)Z`；本仓已有 AT 开放它，但候选尚未在真实转换后 classpath 编译。
- NeoForge [`LivingEntity` 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/world/entity/LivingEntity.java.patch) 添加嵌套 `damageContainers`，并在原版主动盾组件存在时调用 `CommonHooks#onDamageBlock(LivingEntity, DamageContainer, float, boolean): LivingShieldBlockEvent`；[`LivingShieldBlockEvent`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/event/entity/living/LivingShieldBlockEvent.java) 暴露独立的 `getOriginalBlock`、`setBlocked`、`setBlockedDamage`、`setShieldDamage`，[`DamageContainer#setBlockedDamage(LivingShieldBlockEvent): void`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/common/damagesource/DamageContainer.java) 标为内部 API。本线被动路径手动投递同类事件并使用该内部接口，因此有上游变更风险。
- [`ItemStack` NeoForge 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/world/item/ItemStack.java.patch) 增加 `hurtAndBreak(int, ServerLevel, @Nullable LivingEntity, Consumer<ItemStack>): void`；原版只有第三参数为 `ServerPlayer` 的同形重载。闪光盾依赖的是 NeoForge 重载。[`BlocksAttacks` 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/world/item/component/BlocksAttacks.java.patch) 展示原版盾损坏时的装备与玩家破损通知；本线被动盾不主动停止另一只手正在使用的物品。
- [`AvatarRenderer` 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/client/renderer/entity/player/AvatarRenderer.java.patch) 调用 [`IClientItemExtensions#getArmPose(LivingEntity, InteractionHand, ItemStack): @Nullable ArmPose`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/client/java/net/neoforged/neoforge/client/extensions/common/IClientItemExtensions.java)；[`RegisterClientExtensionsEvent#registerItem(IClientItemExtensions, Item...): void`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/client/java/net/neoforged/neoforge/client/extensions/common/RegisterClientExtensionsEvent.java) 属客户端 mod 总线。
- MC 26.3 固定源码 [`ResourceProvider#getResource(Identifier): Optional<Resource>`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/server/packs/resources/ResourceProvider.java) 支撑箭头资源存在性检查；[`ParticleTypes.STREAM_CODEC`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/core/particles/ParticleTypes.java) 是注册表感知的 `StreamCodec<RegistryFriendlyByteBuf, ParticleOptions>`。[`FireworkParticles`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/client/particle/FireworkParticles.java) 的 FlashProvider 初始设置颜色/alpha，而 OverlayParticle 在 extract 中再次设置 alpha。
- 原作固定提交 [`CustomExplosion`](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements/blob/cd7a39ccd681f15c5953f1b76d108458fc983e7c/src/main/java/me/xjqsh/lrtactical/util/CustomExplosion.java) 的方块射线与 MC 26.3 [`ServerExplosion`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/level/ServerExplosion.java) 不是同一公式；不能用半径缩放代替倍率。

## 本次验证与后续门禁

- 安装原作资源的工作树和完整撤回资源的临时副本分别执行 `scripts/run_isolated_tests.py --with-static --converter-gson-classpath ...`：早前各 **637 个 JUnit 通过、0 跳过**，另有 **5 个既有 XFAIL**；撤回副本另有 1 项原作盾牌 display 静态检查跳过。资源移植脚本测试、临时撤回和合成 jar 审计也通过；符号链接和 FIFO 反例在修复前失败。后续 GUI 作用域及 Iris 组合测试增加后，安装态与新鲜撤回副本各为 **654/654**，仍有 5 XFAIL，撤回态仍有 1 项 Python 静态检查跳过。隔离测试范围见[测试说明](../../tests/isolated/README.md)。
- 使用临时 `jdk4py` Java 25 runtime、从 npm 提取的 javac classes、核验后的 9 个 JUnit/support/ASM jar 和从固定 Gson 2.13.2 源码自编的 classes；后者不是已校验的官方 jar，也不是完整 JDK/真实 NeoForge ABI。
- 本地 Gradle wrapper 下载仍因 SSL EOF 未进入正式编译。首次推送候选 `92b9d20` 的 GitHub [compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50501666545) 与 [consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50501666518) 成功；[build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50501666553) 的隔离任务成功，但完整 Gradle 在任务图构建时报 `processResources -> processResources` 循环。原因是带配置闭包的多源 `from(...)`；改为两个单源 CopySpec 并加静态防回归。
- 修订 `8f1a343` 的真实 [完整 build、JUnit 汇总、实际 jar 审计与上传](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50501945321)、[compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50501945158) 和 [consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50501945145) 全部成功；Actions 中的 jar 内容审计通过，不是合成 jar。该构件上传为 artifact `17315167352`，API 返回的是 **artifact 压缩包** SHA-256 `d0d583515bf8827441470addea80188e7f81e0418fbbf414b75398cb39cc30a1`，不是内层 jar 的哈希。
- `ceda4a4` 的 [build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50502468875)、[compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50502468935) 和 [consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50502468823) 也成功。CI XML 汇总经 check annotation 报告 **177 tests、0 failures/errors/skipped**，其中工作台图标与 consume effect 各 2 项可见；较长 annotation 被 GitHub 截断，粒子测试的逐套结果未在该 annotation 内显示。实际 jar 审计报告内层 jar SHA-256 `f27515f0d17ff67f9347f39926488f1c69a376e1d932f1635299e98e1489bc4b`；artifact `17315901041` 的压缩包 SHA-256 为 `827850d5d709902e0a8fdbba9c86ebb904442966c0469b9f1a4cdac9c6d82ae0`。
- 随后的 `618cbc8` 将注解分块；[build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50502861846)、[compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50502861835) 和 [consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50502861832) 均成功。**177/177** 正式测试中，粒子 options 3 项、consume 2 项和工作台图标 2 项均已从未截断的注解确认。内层 jar SHA-256 同为 `f27515f0d17ff67f9347f39926488f1c69a376e1d932f1635299e98e1489bc4b`；artifact `17316090583` 的压缩包 SHA-256 为 `da5c2d9bba1e7fa94ecf1294a7efe2b0ca74a09b332f535566c0397aac874f6c`。日志/附件存储网络不可达，未独立下载复核。此 CI 不覆盖后续 GUI 作用域修改；构建与单元测试不等于游戏启动、GPU、多玩家、网络或许可验证。
- 发布前仍需完整 JDK/Gradle `clean test build`、真实 jar 审计，确认授权和默认包 Lua 分发条件；再逐项验证工作台、盾牌、输入、效果、粒子/声音、PAL、撤回后的占位、数据包重载、专服 L0–L3/L2.5、两客户端及 GPU。五个弹源重入 XFAIL、热像实验遮挡风险、爆炸倍率以及上述跨加载器语义差异仍开放。
