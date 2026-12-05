# NeoForge 26.2 全量移植执行账本（2026-12-05）

**目标不变：Minecraft 26.2 / NeoForge 26.2.0.64 / Java 25，源码版本
`1.2.0+neoforge.26.2.R1`。全量生产源码、资源及正式测试已进入本工作分支并持续做目标 API / 本线特有语义适配；尚未完成全量验证，不是可发布版本。**
不升级为 26.3，不切换工作分支，不发布，不把 26.3 的测试成绩记到本线。

## 1. 固定源码参照

机器可读锁定见 [sources.json](sources.json)。本轮核对时远端各分支的 HEAD：

| 代号 | 固定来源 | 边界 |
|---|---|---|
| 接收基线 | Renovated `26.2@adced5f143bf95687c04678cc52e21a0f1097217` | 已有第一轮 1.2.0；不是空白移植起点 |
| neoforge-263 | Renovated `26.3@b0a2e0aa15669f03c4967f659421772e317bb536` | 后续功能实现与 CI／实机流程参考；不是 26.2 API 权威 |
| fabric-262 | Refabricated `26.2(main)@ea2204fae4cdbbbe4856db5858c9ea776bbaf74a` | 本目标的游戏语义；不复制 Fabric 表面 |
| official-1201 | MCModderAnchor/TACZ `1.20.1@4a038593b980b901941f54c397afc7854f8b017a` | 原始业务意图与谱系；不复制旧 API |
| refabricated-upstream | Sh1roCu/TACZ-Refabricated `1.20.1@92bfbf05c17f0af64ef3bfd5b705fb613a538685` | 直接上游谱系；不复制旧 API |

参照的 26.3 交接单：
[BACKPORT_120_FROM_263_20261203.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/b0a2e0aa15669f03c4967f659421772e317bb536/docs/handoff/BACKPORT_120_FROM_263_20261203.md)。
按其建议先增量审计，保留 26.2 的 Transfer、mask/PIP、相机、配置、可选依赖和网络通道。

### 全树盘点，而非按同名类猜完成

[inventory.tsv](inventory.tsv) 记录固定接收基线与四个来源的 **10,078 条路径差异**，包括
`src/`、`tests/`、`scripts/`、`.github/`、Gradle；二进制资源只记录 Git blob，不复制内容。
不包含历史日志和文档。来源 API 递归树均检查 `truncated=false`。

| 来源 | 同路径同 blob | 不同 blob | 仅来源有 | 仅目标有 |
|---|---:|---:|---:|---:|
| neoforge-263 | 5,123 | 409 | 700 | 817 |
| fabric-262 | 4,927 | 553 | 834 | 869 |
| official-1201 | 4,088 | 655 | 571 | 1,606 |
| refabricated-upstream | 4,168 | 568 | 883 | 1,613 |

这是**基线文件比较**，不是 10,078 个遗漏或本轮修改，也不比较运行时有效索引。
每行 `OPEN-semantic-review` 只标审计入口；同 blob 也不证明新上下文正确。重命名、加载器替代、
测试替身以及旧纪元代码会产生路径差异；`target-only` **绝不是删除指令**。已适配路径的进度看下表，
不篡改这份基线快照。2 MB TSV 是本轮全树审计证据，不是待打包资源。

重建示例（树 JSON 放忽略的 `.arena/`，先按 sources.json 的固定 commit 获取，不用可移动 HEAD）：

```bash
git fetch origin b0a2e0aa15669f03c4967f659421772e317bb536 --no-tags
# gh api 'repos/<repository>/git/trees/<fixed-commit>?recursive=1' > .arena/<source>-tree.json
python3 scripts/audit_port_sources.py \
  --base adced5f143bf95687c04678cc52e21a0f1097217 \
  --git-source neoforge-263=b0a2e0aa15669f03c4967f659421772e317bb536 \
  --api-source fabric-262=.arena/sister-tree.json \
  --api-source official-1201=.arena/upstream-tree.json \
  --api-source refabricated-upstream=.arena/refabricated-upstream-tree.json \
  --output docs/porting/262-full-port/inventory.tsv
```

## 2. 全量实现落地与目标适配（继续执行中）

`4cb9405` 起接入完整固定 26.3 供体的生产 Java、资源和正式测试，而不是继续只交付路径修复。
后续提交按 **26.2 实际编译 classpath 的 javap** 结果适配。复制、编译和实机验收是三种不同状态。`a9dc5d8` 已取得完整 build、正式 136/136、隔离 190 PASS / 5 XFAIL 及 JAR 审计回执；实机仍 OPEN，详见 [VALIDATION.md](VALIDATION.md)。

| 工作包 | 已进入目标树的实现 | 仍需验证 |
|---|---|---|
| 包与同步 | 通用转换器、分层/overlay、版本范围、扩展 OEM / variants / adapters、压缩分片、晚同步索引 | 名称编码的本线 v1/v2 原通道与供体 ordinal 通道并存；旧/新客户端、损坏分片、换服及重配置实机 |
| 弹药与动作 | 弹源、弹匣、主动卸弹、服务端 Lua/周期任务、动作确认、客户端取消/epoch | 五弹源重入反例仍 OPEN，绝不把供体 XFAIL 算作已修复 |
| 方块与 GUI | 展示柜、挂板、弹药库、目标/雕像、工作台导航、过滤器合并、进度、菜单载荷与完整资源 | 方块状态 codec 适配26.2，存储/掉落/多人交互仍需真存档 |
| 动画、模型和效果 | MAE / Molang、约束、Snowstorm、locator、粒子事件、枪口光、表面反光、枪械 LOD 与预览 | 资源加载、动画时序、光照恢复和粒子提取需 GPU 验收 |
| 瞄具 | 保留 mask/PIP；最终镜框/文字/准星覆盖、镜片热像、着色器、Iris/Voxy 兼容 | 26.2 阶段自己开 pass：热像用私有目标覆盖并 try/finally 恢复；GL/Iris/Vulkan 都未实测 |
| 平台 | PoseStack、input、配置、pack supplier、配方 codec、sound resolve、实体伤害间隔、方块 codec 等已按编译证据改造 | 当前 SHA 的完整 clean build 和正式 JUnit 必须单独取得回执 |
| 可选 Mod | Controllable 保持启用，JEI 适配旧 transfer 入口，REI/SSR/PAL/LR 等保留条件加载 | 有/无依赖启动与第三方组合仍 OPEN |
| 本线独有语义 | 恢复原通道与版本、名称编码有界 codec、listener 身份保护、提早 teardown、独立 client clock、全材料分配、旧 OEM builder ABI、OEM 正式测试 | 材料/OEM/codec/client session 正式回归已在 `4bdfdde` 执行；目标专服/重入仍 OPEN |

26.3 独有 OIT 后端不能照搬：26.2 用正常排序混合材质，保留半透明几何的提交和绘制；
不使用空实现、不排除生产源文件、不跳过测试来制造编译通过。

### 本线差异审查

[目标线保留清单](TARGET_PRESERVATION.md) 记录 target-only 文件的替代、恢复和剩余风险。
`inventory.tsv` 仍是固定基线比较，不把「已复制文件」批量涂成语义 PASS。

### 26.2 API 接合点

本轮复用本线已有调用并在 CI 采集目标字节码，不引入 26.3 的 `AbstractPackMetadataResources`、`openResources` 或
Fabric API。下表保留首批源码依据；新增 API 证据在 `build-reports/port-api-262.log`，按报告对应 SHA 阅读：

| 类 / 方法 / descriptor | 本线既有来源与适配 |
|---|---|
| `AbstractPackResources#<init>(PackLocationInfo): void` | 接收基线 `DelegatingPackResources` 相同 super 调用；替代供体 26.3 的父类 |
| `Pack.ResourcesSupplier#openFull(PackLocationInfo, Pack.Metadata): PackResources` | 接收基线 `GunPackLoader#supplier`；正式测试从 26.3 `openResources(...).findFirst()` 改为此接口 |
| `Identifier#tryParse(String): Identifier`（可 null） | 接收基线 `CommonAssetsManager`、LR 索引管理器已有调用；替代供体 `tryBuild`，只构造 ID，不捕获消费者异常 |
| `PackResources#location(): PackLocationInfo`、`PackLocationInfo#title(): Component` | 接收基线资源接口与 `tests/resource-layers` 夹具；告警携带实际 ZIP/目录名 |
| `IoSupplier#create(Path): IoSupplier<InputStream>`、`ResourceOutput#accept(Identifier, IoSupplier): void` | 接收基线 `GunPackLoader` / `DelegatingPackResources`；只对合法 ID 调消费者，不吞消费者异常 |
| JDK `Path#getFileName/getParent`、`FileSystems#newFileSystem(Path, Map)` | 供体路径保护与本线 ZIP mount 所有权；按原始片段拼 ID，避免 `ZipPath.relativize` 把字面反斜杠改成合法 `/` |

正式测试沿用 26.3 `GunPackInvalidPathTest` 的目录/ZIP、无目录条目 ZIP、overlay、多包、
namespace、旧配方映射、同名优先、文件不改、callback 异常场景，并增加直接 lookup 防遍历。
`compileResourceLayersTest` 显式加入新生产类，原有夹具继续使用；没有用新替身冒充正式 JUnit。
`verifyGunPackPathTestResults` 要求五个参数化方法各至少两次、总数至少 10 且零失败/跳过。

## 3. 风险与验证口径

- 26.3 交接单留下的热像、粒子/locator、PIP 先消费节点、世界光照条件恢复等风险不是已修复项；
  仅靠属于旧纪元的机制也不能自动恢复行为，按本线机制重新设计、另立证据。
- 26.3 的五个弹源合成 XFAIL 是设计后续目标测试的参考，已在 26.2 隔离套件复现但没有解决，不代表真实 provider 集成验证。
- 四份换弹 Lua 已随完整供体进入树；其修改/再分发权利仍 OPEN，禁止据此宣称合规或发布。完整功能目标不解除 CC BY-NC-ND / ARR 等许可审查。
- 本地没有 `java`/`javac`，网络不能访问 NeoForge Maven。Python 测试、静态扫描和正式
  Java 测试分开报告，不用“预计全绿”替代执行。首批历史提交的目标远端 clean build 与 JUnit 13/13
  不能代表现在的全量树；当前构建与正式测试以独立 SHA 回执为准。详见 [VALIDATION.md](VALIDATION.md)。
- 已运行 changelog 生成器；初次草稿 0 条（不会包含未提交工作树），提交后重新生成并按实际 diff、CI 回执人工核对条目。
