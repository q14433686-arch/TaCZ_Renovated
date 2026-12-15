# 姊妹 1.2：快捷卸弹（NeoForge 1.21.11）

对照固定供体 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9) 的卸弹动作、脚本 API、按键和结算；不照搬 Fabric 网络或物品处理器。此记录是 `787f05c` 快照，不代表整个 1.2 移植完成。后续内置脚本枪 opt-in、真实 LuaJ 配桩和模拟 Mixin 检查见[脚本装填后续记录](SISTER_120_SCRIPT_RELOAD_12111_20261027.md)。

## 行为与兼容边界

- 客户端可按 **Alt + 换弹键**，或在按键设置中另行绑定默认未绑定的「卸下枪械中的弹药」键；键盘和鼠标绑定均接线。成功发出请求后，客户端短暂上锁并抑制自动换弹；主动射击/蓄力、手动换弹、切枪或重置可解除抑制。**即使服务端之后拒绝请求，当前实现也不会自动撤销该抑制**，须等待上述解除动作。默认枪包的 `default_state_machine.lua` 包含 `inspect_break_out` 转移；其他枪包是否支持该动画输入取决于其自身脚本。
- 新 C2S 请求和成功 S2C 确认注册为**可选** NeoForge 频道；客户端先检查服务端是否协商该频道，旧服务端不支持时提示且不发送；服务端只向支持确认频道的客户端发确认。旧 payload 类型、原网络版本和现有方法签名未改；新增 `IGunOperator`／`IClientPlayerGunOperator` 默认方法，旧实现的既有方法无需改变。两接口的新默认方法同名；第三方若让同一个类同时实现两者，应自行覆盖 `unloadAmmo()` 以消除调用新方法时的默认方法冲突。本线的玩家 Mixin 提供覆盖，但真实变换尚未验。新包不是供体 Fabric 的二进制协议。
- 请求只携带快捷栏槽位及枪 ID。服务端执行时重新检查选中槽、枪、弹数、能力、存活状态和动作门控；服务端主手必须是当前供给器返回的栈。**无法区分同槽、同 ID 的另一把枪**：请求前若被替换成同 ID 枪，则可能卸下替换后的枪；现有物品没有持久实例 ID，主手引用检查也不能防止执行前替换。不能将本协议称为完整的实例身份保护或任意 addon 防作弊。携带整个栈也无法区分组件完全相同的两把枪，且热量等组件可在网络往返中变化；本批不擅自改变枪栈格式。
- 仅服务端实际使枪内弹数减少时确认并播放声音；优先枪包 `unload` 声音，未指定时用内置 `tacz:attachments/attachment_general_uninstall`。若枪包显式指定了不存在的声音资源，沿用现有缺资源策略跳过，不改播后备声音。回包经 play-listener 会话检查，旧连接排队的确认不能在新会话播放。
- 非脚本枪可用；脚本枪需提供 Lua `unload_ammo` 函数，或在枪数据中显式设置 `allow_ammo_unload` 以使用默认结算。函数有优先权，不再落入默认分支；`api:unloadAmmo(barrel, amount)` 的 `barrel` 为 0/1，`amount` 非负或 `-1` 表示整个弹匣。无限、燃料及背包直读供弹不可用。服务器从实际 Lua 函数计算并同步 `has_unload_ammo_script` 提示，不信任原 JSON 声明；旧服务端缺少提示时脚本枪在新客户端保守禁用，服务端仍是授权依据。
- **此快照时内置旧枪包并非全部可卸弹**：其脚本枪当时尚无上述显式 opt-in；供体的更新包另有 opt-in 和换弹脚本修正，不能只批量打开旧脚本枪的开关，否则未核验的装填路径可能把免费子弹退为真实物品。后续处理见[脚本装填记录](SISTER_120_SCRIPT_RELOAD_12111_20261027.md)。第三方枪包声明 opt-in 亦需自行保证装填/脚本不产生免费实弹。
- 结算按实际接收量扣枪：可返还至有限同类型弹箱、普通库存、掉落实体、受上限约束的虚拟备弹或已选择的 addon 弹源；无法接收的弹药保留枪内。创造／不检查弹药的操作者不会将免费装填转换为物品。普通库存／掉落路径单次最多处理 256 个弹药栈（按定义堆叠上限计算），超出部分保留；该保护在扫描弹箱前应用。拒绝实体生成时不扣对应弹药。有限箱只支持数量为 1、已有同一弹药 ID、非创造箱；未知 handler 必须显式实现原子替换合同。
- addon `returnAmmo` 必须在服务端游戏线程原子返回实际接收量，异常时不改变来源，也不能修改枪栈或对同一枪递归结算；框架能夹住不合理返回值，但无法撤销违反合同的外部副作用。若枪自身的 setter 抛出异常，已交付来源也无法通用回滚。退款目的地不是弹药来源的持久溯源。

## API 证据

- NeoForge [`ICommonPacketListener#hasChannel(CustomPacketPayload.Type<?>)`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/common/extensions/ICommonPacketListener.java) 检查协商频道；新请求和确认使用原生 `PayloadRegistrar.optional()`，未改变现有 payload 的序列化。
- 1.21.11 [`MultiPlayerGameMode#ensureHasSentCarriedItem()`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/client/multiplayer/MultiPlayerGameMode.java) 原为 private；本仓库既有 access transformer 已公开此方法。发送前先同步选中槽；[`KeyMapping#matches(KeyEvent)`／`matchesMouse(MouseButtonEvent)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/client/KeyMapping.java) 沿用本线 NeoForge 输入事件适配。
- [`Inventory#add(ItemStack)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/world/entity/player/Inventory.java) 通过修改入参表示余量；[`ServerLevel#addFreshEntity(Entity)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/server/level/ServerLevel.java) 的布尔结果用于确认掉落。不能依赖 [`Entity#spawnAtLocation(ServerLevel, ItemStack)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/world/entity/Entity.java) 或 NeoForge [`ItemHandlerHelper#giveItemToPlayer`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/items/ItemHandlerHelper.java) 的返回值证明实体已生成。
- [`ByteBufCodecs.VAR_INT`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/network/codec/ByteBufCodecs.java) 与 [`Identifier.STREAM_CODEC`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/resources/Identifier.java) 用于新 payload。两项 codec 已核源码，当前配桩测试不实际编码网络字节。

## 验证范围

Java 21 JRE + ECJ：生产卸弹结算、枪抽象类和来源注册表配游戏桩覆盖普通库存、有限箱、部分退弹、拒绝掉落、创造、虚拟备弹上限、addon 拒绝/重入/异常、无效输入及数量上限；生产服务端动作和 C2S 处理器配桩覆盖执行时槽/ID/状态复核、能力门控、背包同步及成功确认。生产客户端动作和输入路由配桩覆盖键盘/鼠标、Alt、旧服务器频道、动作门控、250ms 锁、自动换弹抑制及生产切枪路径清理；生产声音管理器配音频与资源桩覆盖自定义、缺省和缺资源。生产索引、资源管理器及客户端缓存配游戏资源桩、真实 Gson/LuaJ 覆盖脚本能力提示和单人内置服务端隔离；实际 `GunData` 使用独立 Gson 配依赖桩检查新增字段的默认值和序列化。客户端确认及旧监听器隔离、工作台配方/Carry On handler、既有动作及弹源回归也重新通过配桩测试。各新任务已挂入 Gradle `check`。

本地不是完整 JDK/Gradle 环境；本批实际构建和完整依赖测试须看**本批提交对应 SHA** 的 CI，不能用前批 CI 代替。上述测试不是真实 codec/频道协商、真实 Mixin 变换、Lua 与 `ModernKineticGunItem` 游戏级分派、玩家 GUI、声音设备、单人/专服/联机或第三方 addon 验收。真实游戏仍需逐项验证，尤其是快速换槽、相同枪替换、脚本枪、箱与掉落失败、旧对端和自动换弹。
