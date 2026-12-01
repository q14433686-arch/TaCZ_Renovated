# 姊妹 1.2：虚拟配件标记与改装结算前置保护

参照固定供体 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9)，针对本线 NeoForge 组件和弹源重写结算，而不是照搬 Fabric 处理器。**此批只加入标记和可观察到的改装保护；不生产默认 OEM 物品、不提供虚拟选项请求、不支持 1.2 扩展协议、变体或槽适配器。** v1 同步收发门禁保持不变，真实联机和游戏内操作尚未验收。

## 数量和所有权

- 安装时由服务端的真实配件类型和枪的允许槽校验，不使用客户端类型决定被替换槽；同一库存槽不能同时作枪与输入，堆叠数不为 1 的枪拒绝改装和卸除，防止一件配件影响多支可拆分的枪。安装只把输入栈的**一件副本**交给 setter。其余数量留在原槽；若旧配件是实体且输入还有余量，先要求空槽再进行改装，没有空槽则原样拒绝。
- 保存旧配件副本，只有读回的槽与输入单件的物品、组件和数量完全一致，且库存输入与预留槽未变，才交换物品；完全相同的实体配件作为无操作。setter 不生效不会返还仍在枪上的旧件。异常或异常写入时尽力把枪的物品组件恢复为操作前快照。库存所有权与弹药先结算，再触发配件事件，避免事件抛异常导致新件留在枪上而输入尚未扣除。
- `VirtualOemAttachment` 使用与供体相同的 `VirtualOemAttachment` custom-data 标记：移除或替换标记件时不返还实体。界面的卸除按钮允许满背包时对标记件发送请求。服务端物理卸除需要空槽、先验证槽已空再返还；背包满时拒绝，而非像旧的服务端直接请求那样尝试不可确认的世界掉落。客户端原有界面本来也要求实体卸除有空槽。对于含多件旧配件的历史栈，原样返还完整栈；不悄悄截断。
- 旧 `IGun` 二进制签名不变，但服务端改装现在要求 setter 与 getter 对单件和组件精确往返。自动改写组件的第三方 setter 可能被拒绝。`IGun` 实现必须只修改传入的枪栈、查询不产生副作用，并在失败时保持原子性；快照只能恢复仍在原库存槽的物品组件，**无法撤回 addon 对其他槽、外部状态、事件或实体的修改**。不声称可防恶意或违反合同的 addon；其他直接调用 `installAttachment` 的代码也不自动享有网络处理器的检查。

## 扩容弹匣退弹

- 仍在改变弹匣前快照已选自定义来源，且拒收弹药留在枪内。实体弹药改用现有快捷卸弹的有界结算：实际插入才扣减，掉落实体只有 `ServerLevel#addFreshEntity` 返回成功才扣减。这样也避免旧循环在多栈边界（如栈大小 16、33 发）少退弹；极大数量遵守已有 256 栈上限，未处理部分留在枪内。
- 普通库存和虚拟备弹的无限装填不再转成实体弹药或虚拟备弹积分；创造模式在非 dummy 路径仍填充新容量。dummy 退弹按容量限制并观察实际增加量，仅扣实际接受的弹数，余弹保留；燃料、背包直读及自定义源优先级见代码。旧 addon 的 `dropAllAmmo` 完全覆盖实现不受此修正约束。
- 来源快照只固定当前线程内选择的 provider，不追溯更早的装弹来源，也不冻结 `useDummyAmmo` 等模式或 addon 外部状态；addon 必须在改装结算期间保持弹药模式/来源归属稳定，source/枪 setter 必须遵守原子且不擅自改枪/库存的合同。事件或来源发生任意外部副作用、异常、游戏崩溃/存档失败以及无法恢复外部状态的 addon 均不在原子保证内。

## API 证据

- Minecraft 1.21.11 [`ItemStack#copy()` / `copyWithCount(int)` / `matches(ItemStack, ItemStack)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/world/item/ItemStack.java) 分别复制组件、产生指定数量副本、比较数量及物品组件。
- Minecraft 1.21.11 [`Inventory#getFreeSlot()` / `getItem(int)` / `setItem(int, ItemStack)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/world/entity/player/Inventory.java) 为玩家普通库存预留空槽并设置堆栈；同文件的 `add(ItemStack)` 可部分插入且以参数表达余量，因此不能单凭布尔结果判断全部返还。
- `ItemNbtUtils` 使用本线已有 `CustomData` 和物品 codec；真实组件回写及 `ServerLevel#addFreshEntity(Entity)` 边界参照[快捷卸弹记录](SISTER_120_QUICK_UNLOAD_12111_20261027.md)。上述源码核对不是游戏运行验收。

## 验证范围

本地使用生产 `ClientMessageRefitGun`、`ClientMessageUnloadAttachment`、`AbstractGunItem`、弹源注册和卸弹 helper，配游戏/网络/组件桩运行 `sisterAmmoRefitTest`、`sisterAmmoUnloadSettlementTest`、`sisterAmmoUnloadPayloadTest`。覆盖 no-op／错误数量／抛异常 setter 的可观察回滚、活引用、实体和虚拟标记、空槽／满背包、堆叠输入／枪、相同物品、回调异常、老来源、无限弹药、33 发边界、部分收纳/掉落实体拒绝及 dummy 上限。标记的组件持久化在本地以桩模拟，GUI、真实 codec、NeoForge 事件和联机仍需后续实机验证；完整编译与 Gradle 测试以该批 CI 为准。
