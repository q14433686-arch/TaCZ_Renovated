# 姊妹 1.2：自定义弹药源与退弹边界（NeoForge 1.21.11）

对照固定供体 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9) 的 `AmmoSource`、`AmmoSourceProvider`、`AmmoSourceRegistry`、`ClientAmmoCount` 和快捷卸弹中的来源约定。本批只接入自定义来源与已有配件更换的安全退弹；**快捷卸弹按键、服务端动作、Lua API 等仍未移植**，不能称完整 1.2。

## 选择与兼容

- NeoForge addon 在两端的公共初始化中各进程调用一次 `AmmoSourceRegistry.register(AmmoSourceProvider)`，而非 Fabric 的 `EVENT.register`。按实际注册顺序取第一个非空来源；它即使无弹或拒绝退弹，也不再尝试后续来源或无关的普通库存。全部返回空时才使用本线已有玩家库存；非玩家默认无库存，但可被 provider 接管。注册采用线程安全快照；并行初始化的不同 addon 之间谁先注册没有额外优先级保证。
- provider 查询须无副作用，并在一个同步游戏线程动作内保持来源稳定；`hasAmmo`／可选计数只读，消费或退弹只修改来源、不修改枪栈，实际返回值须与其原子提交相符。注册回调是进程级对象，不应持有玩家或世界。框架仅将报告的消费／退弹数限制在请求范围，**不能撤销不遵守合同的 addon 已经做出的修改或异常**。
- `AmmoSource.returnAmmo(...)` 是默认拒绝的接口方法，旧的两方法实现不需要重编译；新增的 NeoForge 可选 `getAvailableAmmoCount(...)` 默认未知，供能提供精确同步数量的 addon 使用，不是供体接口。客户端未知数量显示 0／1；连发预测对“有弹但数量未知”乐观执行至连发上限，以免只显示一发却抑制服务器后续连发效果，可能比实际服务器射击多播放本地效果。服务器仍负责实际扣弹。若只有服务端安装或同步该 addon，客户端不能推断其库存，可能误判或显示不同。
- 本地第一人称渲染副本会先映射到实际主手枪栈再查询 provider；缓存同时检查主手栈对象、组件快照、库存版本和 50ms 时限。同组件的旧渲染副本仍无法凭值区分；外部来源不随玩家库存版本变化时，显示可最多滞后该时限。

## 已有配件变更的退弹

扩容弹匣更换／卸载包处理器在改变配件之前同步快照来源，旧来源退回多少就从枪内扣多少；拒收部分保留在枪内（可能暂时超过新弹匣容量），绝不因为拒绝而生成普通弹药。原来是普通库存、新装配件才选择自定义来源时，仍按原普通库存路径退弹。快照只覆盖当前线程的同步操作，支持嵌套及异常清理；其他主动调用者若先改枪再调用旧 `dropAllAmmo`，需自行在完整变更外使用 `withRefundSourceSnapshot`。无限换弹的自定义来源不退款，避免把免费装填转换为真实资源。原有创造、虚拟备弹、燃料和背包直读分支保留其既有优先级；自定义来源的退弹只在服务端结算。

快照不是子弹来源的持久化溯源：如果 provider 在进入配件操作前已经改变或卸载，现有枪栈无法识别历史来源；addon 需让所有已装弹期间的来源归属稳定。第三方 `IGun` 对 `dropAllAmmo` 的完全重写也需自行遵守退弹合同；此批只实现本线 `AbstractGunItem` 路径。

原闭膛直读流程对“查询有弹，但实际提取为零”仍直接上膛。现在标准 `AbstractGunItem` 路径仅在真实提取成功或不消耗的情况下上膛；保留公开的旧 `void consumeAmmoFromPlayer(...)` 调用和重入保护。旧子类若完全覆盖此 void 钩子而不调用父实现，无法报告扣弹结果，继续保留旧行为；新实现可覆盖 `consumeAmmoForChamber(...)` 显式报告结果。这是兼容折中，不是对任意 addon 的防作弊保证。

## API 证据

- 1.21.11 游戏源码 [`Entity#level()`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/world/entity/Entity.java) 返回 `Level`，[`Level#isClientSide()`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/world/level/Level.java) 返回逻辑侧；自定义来源退弹使用这两个方法。配件网络包仍在既有 `IPayloadContext#enqueueWork` 内运行。有限箱的 NeoForge `IItemHandler#getStackInSlot` 不可原地修改及 `InvWrapper` 限定见[前批记录](SISTER_120_CLIENT_TIME_SESSION_12111_20261027.md)，本批没有改变其原子替换协议。
- 注册表、可选计数与作用域使用 Java 21 的 `CopyOnWriteArrayList`、`OptionalInt`、`ThreadLocal`，没有照搬 Fabric 事件类型或改变现有网络包格式。

## 本地验证与待验收

- Java 21 JRE + ECJ：生产来源注册表、真实弹箱 accessor／组件访问器与库存桩测试选择顺序、无回退、有限箱安全、拒绝和部分退弹、无效返回值钳制、非玩家、作用域嵌套及异常清理。单独以冻结的旧两方法接口编译 fixture，再以生产接口优先加载，验证默认方法的二进制分派；不是第三方 addon 实机测试。
- 生产 `AbstractGunItem` 与两个真实配件 payload handler 配游戏／网络桩，测试新旧来源切换、普通库存到自定义来源、默认拒绝、部分退款、无限换弹、虚拟备弹、创造、燃料、背包直读、卸载失败、客户端直接调用和主线程排队。生产 `LivingEntityShoot` 与生产来源注册表配游戏桩，覆盖失败提取、实际提取、不消耗、虚拟弹、旧 void 扩展钩子、重入及异常恢复。生产客户端动作／显示类配桩验证未知数量连发、精确计数、首人称副本与等值不同枪栈的缓存。相关任务已挂入 Gradle `check`。
- 本地没有完整 JDK/Gradle/游戏依赖；完整构建以**本批提交对应 SHA** 的 CI 结果另记，不能用前批结果代替。尚未实测 NeoForge 生命周期、专服／单人／联机、真实附加组件、玩家库存同步、第三方 handler 或 addon，快捷卸弹也未完成。
