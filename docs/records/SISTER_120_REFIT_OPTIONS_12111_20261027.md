# 姊妹 1.2：变体与槽适配器（NeoForge 1.21.11）

语义参照固定供体 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9) 的 `CommonAttachmentVariantIndex` / `CommonSlotAdapterIndex` / `SlotAdapterHelper` / `VariantHelper` 与 `GunRefitScreen` 的可选按钮。本批把**数据模型、规则、索引、协商通道、界面按钮与默认包资源**一次接通；仍不含变体的渲染路径（模型替换、遮罩、`mount_offset` 应用）与实机验收。

## 数据模型与服务端规则

- `CommonAttachmentVariantIndex`：`targets`（显式 id）与 `target_tags`（经配件标签展开）共同决定 `appliesTo`；`sort` 夹到 `[0, 65536]`；引用的 `data`、`display` 缺失或 `targets`/`target_tags` 含 `null` 时整条索引被 `Preconditions` 拒绝，不会带病上线。
- `CommonSlotAdapterIndex`：`slot` 必须是真实的配件槽（`NONE` 被拒绝）；`allowed_attachments` 允许字面 id 与 `#tag`，畸形项被忽略而不是「放行一切」。索引同样要求 `data`/`display` 存在。
- `SlotAdapterHelper`：选择落在持有栈的自定义数据 `SlotAdapters.<TYPE>`；只有 gun allow 列表里 `adapter/` 前缀的标签能展开出适配器候选，普通配件标签不会被误当作适配器。**选中**的适配器**独占**决定该槽（不是与 allow 列表取并集），因此清空适配器只在当前已装件仍被直接允许时才合法；适配器被枪包移除后 `getSelectedAvailableSlotAdapter` 立即返回空并回落到枪的原始 allow 规则，不会残留扩权。
- `VariantHelper`：变体 id 存于配件栈自定义数据的 `Variant` 键；畸形存值读出「无变体」，渲染期不会抛异常。
- `AllowAttachmentTagMatcher`：重写为按根缓存的迭代展开（`Cache` + 显式栈 + visited 集合）。相互引用的标签（`a` 引用 `b`、`b` 引用 `a`）会终止而不是把栈打爆；部分子结果不缓存，因为子集取决于起点。
- `AbstractGunItem.allowAttachment` 改走 `SlotAdapterHelper.allowsAttachment`，于是所有既有的安装入口（改装、命令、脚本、addon）自动获得适配器语义，无需各自改判。

## 索引装载与同步

- 新增四类网络数据类型 `ATTACHMENT_VARIANT_DATA/INDEX`、`SLOT_ADAPTER_DATA/INDEX`，追加在 `BLOCK_INDEX` 之后；`needsExtendedSchema()` 以序数位置判定，**旧客户端解析到的序数不会变**。
- 三通道仍严格分开：`server_sync_gun_pack_part_v2`（可选、全量，含扩展类型）、`server_sync_gun_pack_part`（v1 子集且可表示）、`server_sync_gun_pack`（旧版单包，需通过 `fitsLegacyCodec`）。只为旧通道的客户端收到扩展枪包时**直接断开**并给出原因，不做静默截断。
- `GunPackSyncSchema.hasLegacyAttachmentShape` 仍是**严格**的「一个槽一个字符串 id」：本线自身的序列化器也接受 OEM 的数组/对象形态，但那些形态与协商 schema 同期引入，旧端会误解析，因此不得走 v1。这一条被 `GunPackSyncTest` 的既有断言钉住。
- `CommonNetworkCache.fromNetwork` 对扩展类型改为**整体失败**：变体/适配器解析异常向上抛出，由 `ClientPacketHandlers` 断开连接。旧类型维持逐条容错（可选的坏文件跳过）。理由是一个只装了一半的变体索引会让客户端渲染与服务端判定不一致。
- 客户端 `ClientIndexManager.loadRefitOptionIndexes()` 构建 `ClientAttachmentVariantIndex` / `ClientSlotAdapterIndex`；单个坏索引记录并跳过，v1 服务器下两张表就是空的，界面自动不出现按钮。配件背包预热也会预热选中的变体模型（变体会替换基础模型）。

## 选择请求

- `ClientMessageSelectRefitOption(gunSlot, slot, Kind{VARIANT,ADAPTER}, selection?)` 以 `registrar.optional().playToServer(...)` 注册，通道 `tacz:c2s_select_refit_option`；不支持的对方永远收不到。
- 服务端只把客户端字段当**选择依据**：当前选中槽、`gunSlot ∈ [0,9)`、单件、存活、非旁观，然后 `apply(ItemStack live)`。`apply` **先在 `live.copy()` 的分离副本上**完整走一遍读写读回，通过后才把同一确定变更提交到真栈；任一步不一致就返回 false 且真栈一个字节都不动。
- 变体：槽里必须是同类型的已装件；`selection != null` 时索引必须存在且 `appliesTo(该件 id)`；写入后读回 id 与变体值都必须与请求一致。清空变体用 `removeVariant`。
- 适配器：清空只在当前已装件仍被直接允许时被接受；设置时必须在**此刻**的候选列表里、且（若有已装件）该适配器的 `allowed_attachments` 接受它；写入后必须能经 `getSelectedAvailableSlotAdapter` 读回同一个 id，否则回滚选择并拒绝。
- 成功后 `AttachmentPropertyManager.postChangeEvent` + `broadcastChanges` + `ServerMessageRefreshRefitScreen`。

## 界面

- `GunRefitScreen` 在选中槽的配件列表之后追加变体按钮组与适配器按钮组；当前项以 `> ` 前缀标记（不额外占一列）。变体列表按 `sort` 排序且只列 `appliesTo` 当前件的项；「标准」项清空选择。
- 适配器列表来自 `SlotAdapterHelper.getAvailableSlotAdapters`（已按 `sort` 排序）。**不可用项不隐藏而是禁用 + tooltip**：当已装件只被当前适配器允许时，「无适配器」被禁用并提示需先卸下；不接收当前已装件的适配器同样禁用。这样玩家能看到「为什么点不了」。
- 发送前复核屏幕仍属于该玩家、仍是同一槽类型、仍协商到可选通道，并 `ensureHasSentCarriedItem()` 同步手持槽。按钮是否出现只看本地已同步索引，**不是授权**。
- 语言键 `gui.tacz.refit.variant_default`（标准）、`gui.tacz.refit.adapter_none`（无适配器）、`gui.tacz.refit.adapter_requires_unload`（先卸下当前配件）已补进全部 21 个语言文件；`zh_cn`/`zh_tw` 为中文，其余沿用供体英文兜底。

## 默认枪包资源

移植供体的完整适配器链（**新增**，此前本线为 0）：

- `data/tacz/index/slot_adapters/`：`riser_pistol_low/mid`（供体仅 low/high，mid 键保留给语言）、`riser_pistol_high`、`riser_rail_mid/high/unity`，共 5 个，`slot` 均为 `scope`。
- `data/tacz/data/slot_adapters/*_data.json` 5 个空数据件（供体同为占位），使索引的「data 必须存在」前置成立。
- `assets/tacz/display/slot_adapters/*_adapter_display.json` 5 个，含 `mount_offset`（手枪 0.375/1.25、导轨 0.75/0.825/1.825）；对应 `geo_models/attachment/riser_*_geo.json` 与 `textures/attachment/uv/riser_*.png` 一并移植。
- `tacz_tags/attachments/adapter/pistol_riser.json`、`rail_mid.json` 两个标签：`adapter/` 前缀是本线判定「哪些标签能当适配器」的唯一入口，缺了它们按钮永不出现。
- 36 个 `allow_attachments/*.json` 按供体逐个补上 `#tacz:adapter/pistol_riser` / `#tacz:adapter/rail_mid`（只补供体也有的那两个根，未引入供体其它新增条目）。
- 变体链：`index/attachment_variants/deltapoint_rifle.json`、`data/attachment_variants/deltapoint_rifle_data.json`、`display/attachment_variants/deltapoint_rifle_display.json`。供体 Default 包只声明了显示件与数据件而未声明索引，因此该变体在供体里其实**不会出现**；本线按其本意（增高型 DeltaPoint 反射镜）补了索引，`targets` 指向已有的 `tacz:sight_deltapoint_rifle`。
- 默认包语言补 6 个 `tacz.slot_adapter.riser_*.name`（`en_us` 用供体英文，`zh_cn` 为中文）。

## 验证与边界

- 新增 `tests/sister-refit-options`：编译**生产**的 `CommonAttachmentVariantIndex`、`CommonSlotAdapterIndex`、`SlotAdapterHelper`、`VariantHelper`、`AllowAttachmentTagMatcher`、`DataType`，配内存资源桩运行 63 项断言，覆盖 target/tag 匹配、`sort` 夹取、缺 data/display 拒绝、`slot=NONE` 拒绝、畸形 `allowed_attachments` 不放行、适配器独占语义、清空前提、失效选择回落、循环标签终止、变体存取与畸形值、以及 `DataType` 扩展分类必须与序数顺序一致。以 `sisterRefitOptionTest` 接入 `check`。
- 新增 `tests/test_default_pack_refit_resources.py`（6 项）检查默认包的适配器/变体链条：索引→display→data 地址、display→geo/纹理、语言键、`adapter/` 标签与索引一一对应、allow 列表引用的适配器标签必须存在、变体 `targets` 指向真实配件。`test_sync_guards.py` 增加 4 项变异测试，确认删除 display、写坏标签、改坏语言键时该检查确实失败。
- `GunPackSyncTest` 与 `GunPackWireTest` 覆盖 v1 严格形状、扩展数据只走 v2、v2 编解码往返；`sisterAmmoRefitTest` / `sisterAmmoUnloadSettlementTest` / `sisterAmmoUnloadPayloadTest` 在本批改动 `AbstractGunItem` 后仍全绿（`tests/sister-ammo-refit` 为此补了 `SlotAdapterHelper`、`CommonSlotAdapterIndex` 两个"永不选中适配器"的桩）。
- 未覆盖：变体的**渲染**（模型替换/遮罩/`mount_offset` 实际应用、`views`/`views_fov` 取用）、适配器模型在世界中的挂载位移、真实 UI 点击与 tooltip 排版、NeoForge 通道协商与真实联机、旧版本客户端互操作、`docs` 之外的全部实机行为。CI 全绿只代表静态/桩/受控组件级验证。
- 供体的 `VariantData`/`SlotAdapterData` 是空占位，本线的同名类也保持空；不得宣称与供体字段等价。
