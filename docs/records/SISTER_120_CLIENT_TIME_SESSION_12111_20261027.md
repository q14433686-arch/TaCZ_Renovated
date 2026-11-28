# 姊妹 1.2：客户端时钟、任务与会话边界（NeoForge 1.21.11）

供体范围固定为 [`aac343af891858589eaea69bbefc413c0f2b1977..ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/compare/aac343af891858589eaea69bbefc413c0f2b1977...ec18ca4418a5b200502c5c2a6aa1a68988a35aa9)。这是局部移植与本线防护，不是完整 1.2 或游戏验收。

## 时钟和行为

- 新客户端枪械钟以单调计时计量运行时间，NeoForge 客户端暂停事件与 tick/render 兜底协调暂停状态；客户端射击、收枪、状态锁、动画、运动、提示和相关渲染计时不再靠墙钟推进。渲染暂停帧仍写回冻结姿态，不推进状态队列、音效或 shell；仅声音更新也会完成过渡。`BaseAnimationStateContext` 等不属于本时钟域的公共时间保持原语义。
- 射击、收枪延时的定时线程只投递唤醒；真实枪械状态、音效、动画及发包在客户端线程执行。切枪、死亡、clone 和 teardown 使已排队任务失效；Future 的正常完成、取消与异常区分处理，避免任务和旧玩家在定时器中无期限保留。
- teardown 的 Mixin 在 `disconnect(Screen,boolean,boolean)` 和 `clearClientLevel(Screen)` 头部阻断旧任务、清客户端缓存及视觉状态；play-to-configuration 也覆盖，旧 play listener 的排队 payload 不能污染复用同一连接的新 listener。clone 取消旧任务并重新锚定动画；延迟刷新再次校验当前玩家和 level。暂停不会推进延迟任务；任务新增、嵌套 tick 或 teardown 时不会继续旧快照。旧版 `Connection` 枪包 hook 与单参数时间 hook 保留为 deprecated 的同步兼容入口；它们不能凭空认证重配置前排队的调用，实际网络入口必须使用捕获的 listener。
- **服务端和网络仍使用墙钟。** 客户端射击包格式、相对基准的含义及时间窗口不变。收到客户端重新同步时，将之前两次有效射击的公开偏移随基准重算，保持旧冷却、蓄力经过时间和 Lua 前次射击绝对时间不漂移；单独跟踪已记录状态，允许有效偏移或脚本调整后为负数甚至 `-1`。未射击的 `-1` 哨兵保持原行为。既有 public 字段仍可直接赋非负偏移；外部直接写一个负数/`-1` 无法无歧义地区分有效射击与重置，调用方不应以此替代 holder 的正常射击/重置流程。
- 以上没有把服务器或单机集成服务器换成客户端时钟，也没有移植完整服务器暂停/cycle-task 语义；网络延迟、tick 边界和真正的暂停/恢复仍须联机验收。

## 备弹和兼容边界

- HUD 不再为了显示背包直读数而修改持枪组件；本地动画、视模、PAPI 使用只读计数，按玩家、持枪快照、库存变更号、模式及 50ms TTL 缓存。动作预测使用未缓存计数。没有明确持有者的第三人称/世界渲染不借用观看者库存；第一人称的配件副本以物品与组件匹配校验，**无法凭组件区分两个完全相同的独立栈**。未标记库存变化最多可能显示到下一次 TTL 刷新。
- 弹箱遵守 NeoForge [`IItemHandler#getStackInSlot`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/items/IItemHandler.java) 禁止修改返回栈的合同。有限弹箱先复制组件后进行匹配写回；普通玩家库存使用标准 `InvWrapper` + vanilla `Inventory`，显式 `setChanged()`。只读/拒绝写入 handler 不会赠送子弹；散装弹药先模拟提取；创造弹箱不写组件。
- [`IItemHandlerModifiable#setStackInSlot`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/items/IItemHandlerModifiable.java) 并非通用外部写入合同，可能拒绝调用：任意 modifiable handler、`InvWrapper` 子类或非 vanilla 玩家库存不会被盲目覆盖。自定义处理器必须实现 `AmmoSourceRegistry.AmmoBoxSlotHandler` 的无副作用查询及原子比较/替换合同，才能通过通用 helper 消耗有限弹箱；否则此类箱子被跳过。它不等于供体的完整自定义 `AmmoSource` provider 注册与返还能力，后者仍待移植。
- 收枪窗口到期后 vanilla 主手仍可能引用旧栈；会话清理只在引用仍是 TaCZ 安装的栈时清空，不覆盖 vanilla 后来安装的不同物品。真实渲染/其他模组交互仍需验证。

## 本地验证与证据界限

- Java 21 JRE + Eclipse ECJ 离线编译/运行生产代码与隔离桩：时钟、主线程任务及 Future、射击/切枪、缓存和 PAPI、重配置 payload/多分片、服务端射击与重新同步、动画/动力学、延迟任务 pause/clone/嵌套 tick，以及收枪方法；全部通过。弹箱另使用**生产** `AmmoBoxItemDataAccessor`、`ItemNbtUtils` 和 registry，搭配模拟组件、只读/拒绝写入/明确授权的库存，覆盖有限箱和两种创造箱。模拟组件不是实际游戏组件实现。
- 使用 [Sponge Mixin 0.8.7 固定源码 `4053421`](https://github.com/SpongePowered/Mixin/tree/4053421aa10aaac6127d969028a29c94fe3054f6) 编译真实 transformer，对具有目标签名的**模拟 Minecraft 类**执行 teardown Mixin 变换和 JVM 加载，两个注入点在模拟目标通过；并以 1.21.11 [Minecraft 反编译源码](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/client/Minecraft.java) 核对了描述符。收枪方法测试只把 Mixin 类当普通 Java 调用。两者均不代表 FML/NeoForge 真正应用 Mixin。
- 新测试已接入 `build.gradle` 的 `check`；本地没有完整 JDK/Gradle/游戏依赖，**尚未运行 Gradle 或客户端、专服、集成服务器及真实 addon**。脚本守卫、方块回归及版本一致性在本地通过；CI 结果单独记录，不以先前批次 CI 代替本批结果。

## 待实机矩阵

单人暂停/恢复时射击、连发、收枪、换弹、镜头与声音；局域网及专服延迟重同步、连续射击、burst 和蓄力；关闭世界时嵌套 tick、重连、同连接配置阶段、死亡复活和跨维度；原版库存、真实组件有限/创造弹箱、只读和自定义 handler；HUD 隐藏、PAPI 和第一/第三人称弹链；真实 NeoForge Mixin 及相关兼容模组。默认枪包、扩展 schema、转换器、配件、方块、HUD/粒子/热像等仍未全量完成，**不要发布或标记 1.2 等价完成**。
