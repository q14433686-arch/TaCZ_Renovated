# 目标线独有实现审查

本页针对覆盖前 26.2 快照到全量供体树的差异，不把 target-only 当删除指令。
状态是源码处理结论，不是运行通过。

| 原目标线实现 | 当前处理 / 依据 |
|---|---|
| `GunPackPathResources` | 保留更严格路径枚举、直接 lookup 防遍历、目录与 ZIP 场景；overlay 使用此实现 |
| `GunPackSyncCodec` / `GunPackSyncSchema` | 恢复名称编码、严格 UTF-8、总大小和条目数界限；不把原通道偷换为供体 ordinal body |
| `ServerMessageSyncGunPackPartV2` | 恢复原 ID、codec、原 VERSION 的 optional 注册；原 v1 用 `Neo262V1` 独立入口；供体新通道并存 |
| `GunPackSyncSnapshot` | 由新 Snapshot 保留原 v1/v2 分片以及新通道；发送前按 peer 通道选择，扩展数据不得截断下发到旧 schema |
| `ClientPacketSession` / `MinecraftGunSessionMixin` | 恢复 listener identity + teardown HEAD；所有 pack 通道、卸弹确认、timestamp 捕获 listener，防同 socket 重配置旧任务 |
| `ClientGunTime` | 恢复独立客户端暂停/epoch 时钟；服务端 GunTime 不被客户端暂停与退出写入；射击线上仍为 wall elapsed |
| `SecondOrderDynamics` | 恢复 state lock、reset、确定性 advance；避免清场与后台工作线程竞态 |
| `MaterialAllocation` | 恢复整张材料表一次分配、宽匹配让位、每件物品只付一次；保留 Transfer API 单事务扣除 |
| `RefitTransaction` | 新 `GunAttachmentChange` 对 detached candidate / live snapshot 做结算；26.2 toss 捕获原版生成后仅 post 一次 cancellable event；重入与异常仍需专项实测 |
| `ItemInHandRendererMixin` | 拆为同一 26.2 宿主的 state/render 两个 mixin；非 26.3 FirstPerson renderer；清场实现 `clearKeptItem` |
| `PreparedFrameSolidMixin` | 26.2 阶段调用点由 FeatureRenderDispatcher / LevelRendererWorldPass 接管；不是26.3 RenderPass 参数；仍需 mixin 实际启动验证 |
| `ScopeFinalRingOverlay` | `ScopeFinalOverlayState` 统一冻结镜框/文字/准星，26.2 输出覆盖用 finally 恢复；不嵌套 caller-owned pass |
| `TargetOwnerSkins` / `TargetOwnerProfiles` | 目标方块/矿车渲染器直接用 context 的 PlayerSkinRenderCache 与默认皮肤，档案保存在 ResolvableProfile；异步查询与持久化待实机 |
| `RefitAttachmentOptions` | 供体新 refit UI 与 variants / adapters 选项接管；原 OEM 请求 ID/编码和 builder opt-in ABI 另保留；客户端同时识别两通道，点击时重查并按协商回退 |
| `ReticleMarkFilter` | 供体改为完整几何 + mask / 最终覆盖，不直接套旧尺寸启发式；降级、Vudu 大面板/细线和镜片边缘仍须 GPU 比较 |
| `GunPackVersionPredicate` | `GunPackVersions` 的 Version / ranges 接管；Maven unions / SemVer build metadata 由正式测试约束 |
| `LegacyGunPackPaths` / `LegacyGunPackRecipeMigrator` | 新路径资源层与 RecipeCompat / UniversalPackConverter 接管，保持旧目录映射、同名优先、无外部包改写 |
| 旧位置 `GunPackLangCompat` | `cn.sh1rocu.tacz.util.GunPackLangCompat` 接管，并由聚合层处理合法 language entries |
| 两个 meshloader mixin | 供体将加载接入 index/display 的生产路径；需与可选 mesh JAR 做资源重载和第一/第三人称验收 |
| vendored MAE `Pose` / `DummyPose` | 改为正式 MAE 依赖并 jarJar；不能同时保留旧同包替身；最终包由完整 JAR auditor 审计 |
| 原 `OemItemComponentTest` | 恢复正式 Minecraft/NeoForge codec 用例；请求入口改测保留的原 Neo262 codec，不以合成测试替代 |

保留目标版本、Transfer API、mask/PIP、Controllable 与其他可选依赖的条件加载。
仍须按 VALIDATION 的专服、多人、重入、GPU、许可门禁执行，不根据本表宣称全量语义等价。
