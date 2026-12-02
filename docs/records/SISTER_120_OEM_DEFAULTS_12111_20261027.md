# 姊妹 1.2：创建枪械时的虚拟默认配件

语义参照固定供体 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9)。本批在已有数据模型及[改装结算保护](SISTER_120_REFIT_SETTLEMENT_12111_20261027.md)上接入**受限的创建入口**；本批本身不含虚拟选项网络请求、变体、槽适配器或新版枪包同步，v1 收发仍拒绝扩展 OEM 数据（后续可选请求见[虚拟选项记录](SISTER_120_OEM_REFIT_OPTIONS_12111_20261027.md)，它也不改变 v1 门禁）。由于同步仍受阻，不能据此宣称 1.2 枪包或联机可用。

## 选择及创建

- `DefaultGunAttachments.defaults` 只提取枪数据中明确的 `default_attached` / `default`；旧字符串空槽外观、没有默认项的数组或对象不会自动安装。`GunItemBuilder.withDefaultAttachments()` 是显式 opt-in，构建时按最终枪 ID 查询；普通旧 builder 调用的行为和已有签名保持不变。新增 `putAllVirtualAttachment` 允许调用者指定候选覆盖，并复制传入映射。
- 依供体将 opt-in 接在 `AbstractGunItem.fillItemCategory` 的创造枪械和 `RawGunTableResult` 的枪匠台枪械结果；不是对所有 `GunItemBuilder`、现有物品、命令或其它 addon 创建路径隐式应用，旧枪不会被回填。配方显式指定的实体配件优先于同槽虚拟默认项；创建后再由配方附加的原始 NBT 仍按已有规则覆盖，属于枪包内容的责任。
- 虚拟项必须出现在该枪该槽的候选中，枪允许该槽及配件、配件 index 能解析出同一真实槽类型，并且当前槽为空。缺失、错误类型、拒绝或无效数据安全跳过。`show_icon` 和空槽显示不决定是否安装已明确指定的默认项。
- 每个虚拟配件是带 `VirtualOemAttachment` 标记的单件；先在枪栈副本上校验并执行 setter，检验配件 ID、标记及枪堆叠数量，只有读回的完整物品、数量和组件与标记件一致才使用该副本。拒绝、改写数量、丢标记、修改校验用枪栈或抛出异常不会使该候选副本成为构建结果；配件允许性检查拿到的是副本。既有物品组件读写使用本线 `ItemNbtUtils`；复制和 `ItemStack.matches` API 证据见[改装结算记录](SISTER_120_REFIT_SETTLEMENT_12111_20261027.md)。
- 上述副本隔离要求 addon 仅修改传入的枪栈且不改库存或外部状态，不能回滚自定义 setter 的外部副作用或对其它槽的恶意/非原子操作。构建带多支枪的堆叠结果仍可产生每支枪的虚拟默认项；网络改装/卸除在枪栈数量不为 1 时拒绝，需先拆分。

## 验证与边界

- Java 21 JRE + ECJ 编译生产 `GunItemBuilder`、`AttachmentItemBuilder`、`RawGunTableResult`、`BuiltInAttachment`、默认选择器和虚拟标记，配隔离 registry/物品组件桩验证旧 builder opt-out、默认、配方覆盖、不同槽/ID、缺失 index、已装配件、setter no-op/异常/改写/去标记和快照不污染。`sisterOemBuilderLegacyTest` 用冻结旧签名编译 addon 字节码，运行时优先加载生产 builder，检查旧调用链接和实体配件行为。
- 生产 `AbstractGunItem.fillItemCategory` 使用 builder 桩跟踪 opt-in；生产两个改装处理器、弹源与退弹配桩回归继续通过。`sisterOemBuilderTest` / `sisterOemBuilderLegacyTest` 挂入 Gradle `check`，完整源码编译和 Gradle 测试待该批 CI。
- 用真实 Gson 宽松解析对本线旧资源树叠加固定供体目录做静态检查：有枪 index 的默认配置共 19 个槽，相关配件 index/data、槽类型、允许槽及递归允许标签均找到匹配（0 项缺失或不匹配）。这只是两棵源目录的有限叠加，不代表完整 bundle、资源过滤与实际加载顺序的验收。
- 本地 marker 的复制与往返是**组件桩**；真实 Minecraft `ItemStack` codec、NeoForge 注册物品及创造/枪匠台创建已由[真实组件测试](SISTER_120_OEM_COMPONENT_TEST_12111_20261027.md)在 CI 执行，但它仍是合成索引而非资源重载或运行中的界面；资源重载顺序、物品实际保存、联网 UI、第三方 addon、游戏内配件显示和效果仍未验收。固定供体完整默认枪包仍未导入。客户端选择虚拟候选项的 GUI 与独立可选请求后来在[虚拟选项记录](SISTER_120_OEM_REFIT_OPTIONS_12111_20261027.md)中补齐，仍待真实 UI 与联机验收。
