# 姊妹 1.2：改装界面的可选虚拟 OEM 项（NeoForge 1.21.11）

语义参照固定供体 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9) 的 `GunRefitScreen` 虚拟选项与 `ClientMessageInstallVirtualAttachment`。本批只接通**改装界面选择与一个独立协商的可选 C2S**：不改变 v1 枪包同步门禁，不导入 1.2 扩展枪包，也不包含变体、槽适配器或新版协议。

## 客户端选项

- 新增 `RefitAttachmentOptions`，把改装列表从"遍历库存"改为"先收集可安装的实体件，再按协商结果叠加虚拟选项"。未协商到可选通道时逐项返回与旧界面相同的实体件列表和顺序，多个同 ID 堆叠仍各自出现并继续走原 `client_refit_gun` 请求。
- 只有枪栈数量为 1、未上锁、允许该槽，且枪包数据里该槽存在候选时才生成虚拟项。候选需去重、按配件 index 的 `sort` 排序，并要求 `VirtualOemAttachment.shouldShowIcon` 为真：`show_icon` 为假或仅作空槽回退显示的项**不可选择**。`getBuiltInAttachments()` 旧字符串映射不参与生成。
- 已经装在枪上的配件、其回退显示 ID，以及背包里已持有且可安装的同 ID 实体件，都不会再生成一个免费虚拟项；玩家仍可通过实体件路径安装自己的那件。
- 每个虚拟项用 `AttachmentItemBuilder` 构建预览并打标记，但没有把预览当作可安装物品：真正发送的只有槽位、枪 ID、槽类型和配件 ID。预览仅用于图标、tooltip（标注"内置选项——不消耗物品"）和安装音效。
- 所有枪械/配件查询都在 `ItemStack.copy()` 的隔离副本上进行；若第三方谓词改写了传入的枪栈，副本比对失败则本次不追加虚拟项，屏幕上不显示可能已被污染的结果。异常同样只记录并跳过虚拟项，不影响实体件列表。
- `canSend`/`blockedByFullInventory` 是发送前的**本地**检查，与服务端规则一致（选中槽、单件、枪 ID、未上锁、旧实体件需空槽），仅用于避免明显无效请求与给出满背包提示；它们不是授权，服务端仍独立复核。发送前调用 `ensureHasSentCarriedItem()`，避免快速切槽后的服务端选中槽不同步。
- 分页改为先收集再截页，列表缩短或切槽后自动把页码夹到最后一页；旧逻辑的页偏移在列表变化时可能显示空白页。

## 服务端请求

- `ClientMessageInstallVirtualAttachment(slot, gunId, attachmentType, attachmentId)` 以 `registrar.optional().playToServer(...)` 注册，通道名为 `tacz:c2s_refit_oem_option`。不支持该通道的旧客户端/服务端保持原实体改装流程，不会被发送此包；刻意不使用 v1 枪包同步的名称或版本。
- 处理器只把客户端字段当作**选择依据**：槽位必须是当前选中槽，枪必须是单件且 ID 匹配、未上锁、允许该槽；`shouldShowIcon` 必须为真；由 `AttachmentItemBuilder` 在服务端重建配件并核对类型与 ID，打标记后再校验 `allowAttachment`。客户端无法通过本包提交任意物品组件或数量。
- 旧实体件返还仍要求预留空槽；旧虚拟件不物化、不需空槽。安装前保存 `before` 快照与旧件副本，安装后读回枪 ID、单件数量、标记件与完整组件；任何不一致或异常都用 `RefitTransaction` 尽力恢复仍指向原对象的枪槽。扩容弹匣仍通过 `AmmoSourceRegistry.withRefundSourceSnapshot` 结算原弹源后退弹，事件在所有权结算后触发。

## 验证与边界

- Java 21 + ECJ 以 `tests/sister-ammo-refit` 的桩编译生产 `RefitAttachmentOptions`、两个改装/卸弹处理器、虚拟安装处理器与 `VirtualOemAttachment`，并运行 `sisterAmmoRefitTest`、`sisterAmmoUnloadSettlementTest`、`sisterAmmoUnloadPayloadTest`；新增断言覆盖旧通道下的实体列表、虚拟项排序/去重、隐藏与回退显示项、已装与已持有 ID、`show_icon=false`、复制隔离下的改写、错误 ID 替换、上锁枪、满背包与虚拟旧件、页码夹取。这些是**游戏/客户端桩**，不是真实 UI 渲染。
- `OemItemComponentTest` 增加真实 `RegistryFriendlyByteBuf` + `ClientMessageInstallVirtualAttachment.STREAM_CODEC` 的编解码往返和字节耗尽断言，并由 `check` 的 `verifyOemComponentTestResults` 强制该用例出现且未跳过；这验证真实 payload codec，但不验证 NeoForge 通道协商、连接握手或服务端处理。
- 该批完整 build、compile-check、consistency 均成功（见 [CI 回执](SISTER_120_OEM_REFIT_OPTIONS_CI_12111_20261027.md)），但 CI 仍只是静态/桩/受控组件验证。
- 未覆盖：真实客户端渲染与点击、语言文件以外的资源、NeoForge 事件、真实世界存档、第三方 addon、真实联机与旧版本客户端互操作。`RefitAttachmentOptions` 仍只读取已加载的本线缓存，不保证 v1 未同步的扩展数据存在；扩展 OEM 数据依旧无法经 v1 联机传输。完整默认枪包、变体、槽适配器与新同步协议仍未移植，不能称全量兼容或实机验收。
