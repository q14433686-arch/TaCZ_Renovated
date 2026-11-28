# 姊妹 1.2 枪包分片同步：NeoForge 适配记录（施工中）

参照 Fabric [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9) 的 64 MiB 上限、gzip、分片、连接清理和旧客户端回退；**不把 Fabric 的旧包通道或 enum ordinal 当作本线协议**。

## 本批行为

- 增加 NeoForge 可选客户端 payload `tacz:server_sync_gun_pack_part_v1`，每片最多 256 KiB；压缩前、压缩后、声明解压长度均限制在 64 MiB。快照中的类型按名称编码，严格校验数量、长度、UTF-8、ID、重复项、尾随内容和 gzip 长度/校验；单次快照最多 20 万条记录。最后一片校验完成后才安装缓存。
- 仅在协商出新通道后发送分片；否则保持原本的 `tacz:server_sync_gun_pack` 和既有 `ByteBufCodecs` / NBT 类型编码。用**实际旧 codec**试编码判断旧包是否小于约 1 MiB 且每条字符串可表示；不能表示时明确断开旧客户端，而不是发送截断的数据。旧服务端到新客户端仍走原 payload。
- 此批只支持本线已有的数据类型和旧式单字符串 `builtin_attachments`。检测到数组/对象形式的 1.2 内置配件或将来新类型的非空数据时不静默伪装成旧模式：准备快照失败并断开，同时服务端记录原因。**1.2 扩展 schema 的协商、数据模型和消费者尚未移植**，故不能宣称 1.2 联机等价。
- 组包和安装在客户端包处理主线程完成；发送的所有分片在 `OnDatapackSyncEvent` 内完成，随后仍通过本线原有的 vanilla 配方更新和 `event.sendRecipes(...)` 让 REI / JEI 得到正确的原生生命周期屏障，不引入 Fabric 侧反射刷新。接收器随退出世界清理，消息附带实际连接对象并拒绝过期连接任务；旧包也使用相同连接检查。
- 无法准备或传输完整快照时断开相关客户端并记录错误，不落入只安装部分数据的状态。新压缩协议独立于旧编码，双方必须协商相同新通道；与 Fabric 分支网络协议不互通。

## API 依据

- 目标 NeoForge 固定提交 [`PayloadRegistrar#optional()` / `playToClient(...)`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/network/registration/PayloadRegistrar.java)、公开扩展 [`ICommonPacketListener#hasChannel(CustomPacketPayload.Type)`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/common/extensions/ICommonPacketListener.java)，不直接调用标为 internal 的 NetworkRegistry。
- 同提交 [`IPayloadContext#connection()` / `enqueueWork`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/network/handling/IPayloadContext.java) 与 [`MainThreadPayloadHandler`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/network/handling/MainThreadPayloadHandler.java)：默认主线程执行，已在主线程时 `enqueueWork` 直接执行。具体客户端实机调度仍待验证。
- [`PlayerList` 的 NeoForge patch](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/patches/net/minecraft/server/players/PlayerList.java.patch) 在加入及 reload 时先 post `OnDatapackSyncEvent`，再发送 vanilla 配方更新和所请求的 NeoForge 配方；[`OnDatapackSyncEvent#sendRecipes`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/event/OnDatapackSyncEvent.java) 是请求配方内容的公开 API。
- 目标 1.21.11 公开反编译 [`FriendlyByteBuf` 的 UUID、VarInt 和有上限 byte array](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/network/FriendlyByteBuf.java)、[`ByteBufCodecs#STRING_UTF8` / `fromCodec`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/network/codec/ByteBufCodecs.java)；后者的默认字符串限制 32767 且 `fromCodec` 经 NBT。第三方反编译不等同构建或运行回执。

## 测试边界

- 临时 Java 21 运行时 + ECJ 编译生产压缩器、接收器、数据格式和 schema 守卫，在少量游戏类型桩下通过随机不可压缩数据、单/多片、顺序及连接重置模型、长度伪造、校验错误、拒绝重复/截断/尾随数据、严格 UTF-8、超长 JSON 与旧 schema 检测；静态守卫检查可选注册、旧 codec 和配方屏障接线。
- `gunPackWireTest` 另计划在本线 Gradle CI 中使用真正的 Minecraft / Netty codec 进行旧包和分片编码往返及旧包大小门槛测试；具体结果以本线 CI 为准。
- 以上均不验证实际握手、断线切服、网络拥塞、集成服/专服、JEI/REI 或游戏中配方更新。完整 1.2 schema、默认包及实机联机矩阵仍待完成。
