# 姊妹 1.2：内置配件数据模型与 v1 同步防护

语义参照固定供体 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9)。**此批仅移植数据表示和保护，不实现 OEM 物品安装、虚拟物品、防复制、变体、槽适配器、GUI 或 1.2 网络协议，也未导入完整默认枪包。**

## 数据与旧 API

- 保留旧式字符串 `builtin_attachments`：它表示空槽外观，不表示初始安装。新增供体的数组和对象形式，分开保存可选配件、默认安装、空槽显示和是否显示图标；对象可用 `default_attached` 或 `default`，默认项不在候选中时加入候选。空槽显示不会隐式变成初始安装；字符串形成的旧数据序列化回字符串。
- `GunData#getBuiltInAttachments()` 的 JVM 方法签名和可修改的旧外观映射保留。对旧映射的 put/remove/entry.setValue/clear 更新外观；对扩展项修改显示时保留其候选与初始安装。空槽无显示项不暴露给旧映射。为防止产生无效的数据对象，新映射不接受 null 键或值（旧 `HashMap` 允许），引用反射访问私有字段也不属于兼容承诺。
- `getBuiltInAttachmentOptions()` 仅提供解析后的数据，目前没有安装或界面消费者。数据接受不等于枪包支持：在后续全部消费者、库存结算与新频道就绪前，不应让用户依赖扩展 OEM 功能。

## 联机边界

- 保留并加强 `GunPackSyncSchema` 的 v1 门禁：检查解析后的 JSON 键而非仅查原字符串，防止使用 Unicode 转义的 `builtin_attachments` 绕过；无效 JSON 或非对象枪数据也拒绝。发送端仍明确拒绝数组/对象 OEM 及未来非空新数据类型，不把它们转换成不完整的旧快照。
- 接收端在安装缓存前，对旧单包和已协商的分片 v1 都执行同一门禁；活动会话收到不兼容数据时断开，清除待组包状态但不安装消息或立即修改现有枪包缓存（后续断线生命周期仍会清缓存）；过期会话仍先被会话隔离过滤。原字符串数据与旧服务端继续走原协议。此前可能发出非 JSON 枪数据的异常服务器现在会被拒绝。
- 门禁只能检查当前缓存中**实际出现**的数据类型/字段：本线尚未加载的外部变体或槽适配器资源无法仅凭此门禁被发现。v1、未来 1.2 协议及 Fabric 网络格式不等价；须在生产端和客户端全部消费者、新类型协商及真实联机验证后才放行扩展。

## 验证

- Java 21 JRE + ECJ，本地编译生产 `GunData`、OEM 数据类与序列化器，并用真实 Gson/Guava 与依赖桩检查字符串/数组/对象、默认项优先、无效 ID、数据往返、旧映射修改及 54 条旧内置枪数据中的显示项；另用冻结旧签名编译 addon 字节码，运行时优先加载生产 `GunData`，验证旧方法链接和 put/get/remove。独立 fixture 不是游戏客户端或完整运行时。Gradle `sisterBuiltInAttachmentDataTest` 与 `sisterBuiltInLegacyBinaryTest` 使用本线实际生产编译输出并挂入 `check`，以本批 CI 为准。
- 生产 `GunPackSync`/codec/schema 配游戏类型桩验证旧字符串、扩展、转义键、截断及压缩分片；生产客户端 payload/处理器与真实 Gson 配玩家、连接及资源缓存桩验证旧/分片拒绝不改旧缓存、正常旧字符串、过期会话及重连恢复。真实 Minecraft/Netty wire fixture 已更新有效 JSON 测试数据，但本地缺完整游戏依赖，其结果以本批 CI 为准。
- 固定供体覆盖目录的 70 份枪数据（其中 25 份含 OEM 字段）也在本地用相同生产 `GunData`/Gson 和依赖桩解析；不是旧 bundle 加覆盖后的完整有效资源验收，亦不验证 OEM 安装或 UI。
